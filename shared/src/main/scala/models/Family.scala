package models

import java.time.{LocalDate, LocalDateTime}

/** Everything the spreadsheet holds (a sheet each, see [[models.sheets.Tables]]). The scores are
  * not kept: they are computed from the operations (see [[Scores]]). The rewards unlocked are (see
  * [[RewardPaths]]): they stay won.
  */
final case class Family(
    settings: Settings,
    houses: List[House],
    members: List[Member],
    actions: List[Action],
    rewards: List[Reward],
    seasons: List[Season],
    operations: List[Operation],
    unlocks: List[Unlock] = Nil
) {
  def house(id: String): Option[House]   = houses.find(_.id == id)
  def member(id: String): Option[Member] = members.find(_.id == id)
  def reward(id: String): Option[Reward] = rewards.find(_.id == id)
  def season(id: String): Option[Season] = seasons.find(_.id == id)
}

object Family {
  val empty: Family = Family(Settings.default, Nil, Nil, Nil, Nil, Nil, Nil)
}

/** The rules of the family, and the parental PIN (as [[Settings.pinHash]]: the PIN hashed with the
  * spreadsheet's id, so that the spreadsheet does not show it). With `chainSeasons`, a new season
  * starts once the last one ended (see [[Seasons.next]]).
  */
final case class Settings(
    pinHash: Option[String],
    removalsCountForHouse: Boolean,
    negativeScores: Boolean,
    chainSeasons: Boolean = true
)

object Settings {
  val default: Settings =
    Settings(pinHash = None, removalsCountForHouse = false, negativeScores = false)
}

/** A house of the cup. Its colours are CSS colours ("#b22222"), its crest an emoji. */
final case class House(
    id: String,
    name: String,
    mainColour: String,
    secondColour: String,
    crest: String,
    mascot: String,
    motto: String,
    active: Boolean
)

enum Profile {
  case Child, Parent, Other
}

/** A member of the family, in a house (or not, e.g. a parent who only gives points). Its avatar is
  * an emoji. An inactive member keeps their history.
  */
final case class Member(
    id: String,
    firstName: String,
    avatar: String,
    house: Option[String],
    birthDate: Option[LocalDate],
    profile: Profile,
    rewards: Boolean,
    active: Boolean
)

/** Whether an action gives points (attribution) or takes them (retrait). */
enum ActionKind {
  case Gain, Loss
}

enum Period {
  case Day, Week
}

/** At most `times` per `per` (e.g. once a day). */
final case class Frequency(times: Int, per: Period)

/** An action of the catalogue: its points are positive, its kind says whether they are given or
  * taken. `members` are those who can do it (all when empty).
  */
final case class Action(
    id: String,
    label: String,
    pictogram: String,
    description: String,
    category: String,
    points: Int,
    kind: ActionKind,
    members: List[String],
    maxFrequency: Option[Frequency],
    active: Boolean
) {
  def signedPoints: Int = kind match {
    case ActionKind.Gain => points
    case ActionKind.Loss => -points
  }

  def allowedFor(member: String): Boolean = members.isEmpty || members.contains(member)
}

/** A reward a member unlocks once they earned `threshold` points in the season (see
  * [[Scores.rewardProgress]]). `members` are those it is for (all when empty).
  */
final case class Reward(
    id: String,
    name: String,
    illustration: String,
    threshold: Int,
    members: List[String],
    renewable: Boolean,
    available: Boolean
) {
  def isFor(member: String): Boolean = members.isEmpty || members.contains(member)
}

/** A season of the cup, from its first day to its last one (included). Only its `participants` (all
  * the members when empty) count in the houses' scores. Its `length` gives the next one's (see
  * [[Seasons.next]]). Once it ended, it is closed: its `result` keeps the ranking of then.
  */
final case class Season(
    id: String,
    name: String,
    start: LocalDate,
    end: LocalDate,
    participants: List[String],
    prize: String,
    length: SeasonLength = SeasonLength.Custom,
    result: Option[SeasonResult] = None
) {
  def contains(day: LocalDate): Boolean = !day.isBefore(start) && !day.isAfter(end)

  def participates(member: String): Boolean = participants.isEmpty || participants.contains(member)
}

enum SeasonLength {
  case Week, Month, Quarter, Custom
}

/** The ranking of a closed season (on `closedOn`): the houses' points, and the winners (several
  * when they have as many points; none when nobody got points).
  */
final case class SeasonResult(
    closedOn: LocalDate,
    winners: List[String],
    points: List[(String, Int)]
)

/** Points given to (or taken from) a member, or a house directly (without `member`), by the parent
  * `by` (a member's id). The house and the reason are those of the moment: changing a member's
  * house or an action's points later does not change it. A cancelled operation stays, but does not
  * count anymore.
  */
final case class Operation(
    id: String,
    at: LocalDateTime,
    member: Option[String],
    house: Option[String],
    points: Int,
    countsForHouse: Boolean,
    action: Option[String],
    reason: String,
    comment: String,
    by: String,
    cancelled: Option[Cancellation]
)

final case class Cancellation(at: LocalDateTime, by: String)

/** A reward that a member unlocked in a season (once its points reached its threshold): it stays,
  * waiting to be used, until a parent marks it `used`.
  */
final case class Unlock(
    id: String,
    member: String,
    reward: String,
    season: String,
    unlockedOn: LocalDate,
    used: Option[Use]
)

/** A reward used on that day, as marked by the parent `by`. */
final case class Use(on: LocalDate, by: String)
