package models

import java.time.LocalDate

/** The scores, computed from the operations of a season (the cancelled ones left out).
  *
  * When negative scores are not permitted ([[Settings.negativeScores]]), a score never goes under
  * 0: the operations are added in the order they were made, and a removal takes at most what is
  * left.
  */
object Scores {

  /** The season of the day (the one that started last, if several contain it). */
  def seasonOf(seasons: List[Season], day: LocalDate): Option[Season] =
    seasons.filter(_.contains(day)).sortBy(_.start.toEpochDay).lastOption

  /** The operations of the season that count, in the order they were made. */
  def operations(family: Family, season: Season): List[Operation] =
    family.operations
      .filter(operation => operation.cancelled.isEmpty && season.contains(operation.at.toLocalDate))
      .sortWith((first, second) => first.at.isBefore(second.at))

  private def total(points: List[Int], settings: Settings): Int =
    if settings.negativeScores then points.sum
    else points.foldLeft(0)((total, points) => (total + points).max(0))

  /** The points of the member in the season (whatever their house). */
  def memberPoints(family: Family, season: Season, member: String): Int =
    total(
      operations(family, season).filter(_.member.contains(member)).map(_.points),
      family.settings
    )

  /** The points of the house in the season: those of its participants (at the moment of the
    * operations) that count for it, and those given to the house directly.
    */
  def housePoints(family: Family, season: Season, house: String): Int =
    total(
      operations(family, season)
        .filter(operation =>
          operation.house.contains(house) && operation.countsForHouse &&
            operation.member.forall(season.participates)
        )
        .map(_.points),
      family.settings
    )

  /** A house's place in the ranking: houses with as many points have the same rank (1, 1, 3...).
    */
  final case class Standing(house: House, points: Int, rank: Int)

  /** The active houses, the first one first (and by name when they have as many points). */
  def standings(family: Family, season: Season): List[Standing] = {
    val points = family.houses
      .filter(_.active)
      .map(house => house -> housePoints(family, season, house.id))
    points
      .sortBy((house, points) => (-points, house.name))
      .map((house, housePoints) =>
        Standing(house, housePoints, 1 + points.count(_._2 > housePoints))
      )
  }

  /** The progress of a member towards the rewards of the season: `points` are only those they
    * earned (a removal does not take back a reward), `reached` the rewards they unlocked (the
    * lowest first) and `next` the next one.
    */
  final case class RewardProgress(points: Int, reached: List[Reward], next: Option[Reward]) {
    def missing: Option[Int] = next.map(_.threshold - points)
  }

  /** None when the rewards are off for the member. */
  def rewardProgress(family: Family, season: Season, member: Member): Option[RewardProgress] =
    Option.when(member.rewards) {
      val points = operations(family, season)
        .filter(operation => operation.member.contains(member.id) && operation.points > 0)
        .map(_.points)
        .sum
      val (reached, ahead) = family.rewards
        .filter(reward => reward.available && reward.isFor(member.id))
        .sortBy(_.threshold)
        .partition(_.threshold <= points)
      RewardProgress(points, reached, ahead.headOption)
    }
}
