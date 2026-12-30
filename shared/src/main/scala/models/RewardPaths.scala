package models

import java.time.LocalDate

/** The rewards of the members: those unlocked are recorded ([[Unlock]]: they stay won, even when
  * the season ends), once per season for a renewable one, once ever for the others. A member's path
  * shows the rewards of the season, each to unlock, waiting to be used, or used.
  */
object RewardPaths {

  /** How long after its end the rewards reached in a season are still recorded (when no device read
    * the spreadsheet in time).
    */
  private val lateDays = 7L

  def id(member: String, reward: String, season: String): String = s"$member-$reward-$season"

  /** The rewards reached that are not recorded yet: in the current season, or one that ended
    * lately.
    */
  def toRecord(family: Family, today: LocalDate): List[Unlock] = {
    val seasons = family.seasons
      .filter(season =>
        season.contains(today) ||
          (season.end.isBefore(today) && !season.end.isBefore(today.minusDays(lateDays)))
      )
      .sortBy(_.start.toEpochDay)
    val reached = for {
      season <- seasons
      member <- family.members.filter(_.active)
      reward <- Scores.rewardProgress(family, season, member).toList.flatMap(_.reached)
    } yield (season, member, reward)

    reached
      .foldLeft(family.unlocks) { case (unlocks, (season, member, reward)) =>
        val recorded = unlocks.exists(unlock =>
          unlock.member == member.id && unlock.reward == reward.id &&
            (!reward.renewable || unlock.season == season.id)
        )
        if recorded then unlocks
        else
          unlocks :+ Unlock(
            id(member.id, reward.id, season.id),
            member.id,
            reward.id,
            season.id,
            today,
            None
          )
      }
      .drop(family.unlocks.size)
  }

  enum Status {
    case Locked
    case Waiting(unlock: Unlock)
    case Used(unlock: Unlock)
  }

  /** A reward of the path: `wonIn` is the season it was won in, when another one (a reward that is
    * won once only).
    */
  final case class Step(reward: Reward, status: Status, wonIn: Option[Season])

  /** A member's path in the season: the `points` they earned in it (the removals do not count), the
    * rewards of the season (by threshold), the next one to unlock, and the rewards of former
    * seasons still waiting to be used.
    */
  final case class Path(
      points: Int,
      steps: List[Step],
      next: Option[Reward],
      waiting: List[(Unlock, Reward)]
  ) {
    def missing: Option[Int] = next.map(_.threshold - points)

    def unlocked: Int = steps.count(_.status != Status.Locked)
  }

  def path(family: Family, member: Member, season: Option[Season]): Path = {
    val points  = season.flatMap(Scores.rewardProgress(family, _, member)).fold(0)(_.points)
    val unlocks = family.unlocks.filter(_.member == member.id)

    def unlockOf(reward: Reward): Option[Unlock] =
      unlocks.find(unlock =>
        unlock.reward == reward.id && (!reward.renewable || season.exists(_.id == unlock.season))
      )

    def status(unlock: Option[Unlock]): Status = unlock match {
      case None => Status.Locked
      case Some(unlock) if unlock.used.isDefined => Status.Used(unlock)
      case Some(unlock) => Status.Waiting(unlock)
    }

    val steps = family.rewards
      .filter(reward => reward.isFor(member.id) && (reward.available || unlockOf(reward).isDefined))
      .sortBy(_.threshold)
      .map { reward =>
        val unlock = unlockOf(reward)
        Step(
          reward,
          status(unlock),
          unlock
            .filterNot(unlock => season.exists(_.id == unlock.season))
            .flatMap(unlock => family.season(unlock.season))
        )
      }
    val shown = steps.flatMap(_.status match {
      case Status.Waiting(unlock) => Some(unlock.id)
      case Status.Used(unlock) => Some(unlock.id)
      case Status.Locked => None
    })

    Path(
      points,
      steps,
      steps.find(_.status == Status.Locked).map(_.reward),
      unlocks
        .filter(unlock => unlock.used.isEmpty && !shown.contains(unlock.id))
        .flatMap(unlock => family.reward(unlock.reward).map(unlock -> _))
    )
  }

  def use(unlock: Unlock, by: String, on: LocalDate): Unlock = unlock.copy(used = Some(Use(on, by)))

  def unuse(unlock: Unlock): Unlock = unlock.copy(used = None)
}
