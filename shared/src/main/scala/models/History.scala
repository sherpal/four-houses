package models

import java.time.LocalDateTime

/** The history of the operations, filtered, and their cancellation (an operation given by mistake
  * stays, marked cancelled: it does not count anymore, and it can be restored).
  */
object History {

  /** Whose operations: a member's, or a house's (its members' and those given to it directly). */
  enum Who {
    case Member(id: String)
    case House(id: String)
  }

  final case class Filter(
      who: Option[Who],
      season: Option[String],
      kind: Option[ActionKind],
      cancelled: Boolean
  )

  object Filter {
    val all: Filter = Filter(None, None, None, cancelled = true)
  }

  /** The operations matching the filter, the most recent first. */
  def operations(family: Family, filter: Filter): List[Operation] = {
    val season = filter.season.map(id => family.seasons.find(_.id == id))
    family.operations
      .filter(operation =>
        filter.who.forall {
          case Who.Member(member) => operation.member.contains(member)
          case Who.House(house) => operation.house.contains(house)
        } &&
          season.forall(_.exists(_.contains(operation.at.toLocalDate))) &&
          filter.kind.forall(kind => kindOf(operation) == kind) &&
          (filter.cancelled || operation.cancelled.isEmpty)
      )
      .sortWith((first, second) => first.at.isAfter(second.at))
  }

  def kindOf(operation: Operation): ActionKind =
    if operation.points < 0 then ActionKind.Loss else ActionKind.Gain

  def cancel(operation: Operation, by: String, at: LocalDateTime): Operation =
    operation.copy(cancelled = Some(Cancellation(at, by)))

  def restore(operation: Operation): Operation = operation.copy(cancelled = None)
}
