package models

import java.time.{LocalDate, LocalDateTime}

/** Giving (or taking) points: the operations it makes, and what the parent sees before validating.
  */
object Giving {

  /** Who gets the points: members (an operation each), or a house directly (exceptionally). */
  enum Target {
    case Members(ids: List[String])
    case House(id: String)
  }

  /** The members who can get points: the active ones, except the parents without a house. */
  def beneficiaries(family: Family): List[Member] =
    family.members.filter(member =>
      member.active && (member.profile != Profile.Parent || member.house.isDefined)
    )

  /** The operations giving `points` (taken when negative) to the target, by the parent `by`. A
    * member's operation keeps their house of the moment, and a removal counts for it only when the
    * family wants it ([[Settings.removalsCountForHouse]]).
    */
  def operations(
      family: Family,
      target: Target,
      points: Int,
      action: Option[Action],
      reason: String,
      comment: String,
      by: String,
      at: LocalDateTime,
      newId: () => String
  ): List[Operation] = {
    def operation(member: Option[String], house: Option[String], countsForHouse: Boolean) =
      Operation(
        newId(),
        at,
        member,
        house,
        points,
        countsForHouse,
        action.map(_.id),
        reason,
        comment,
        by,
        None
      )

    target match {
      case Target.House(house) => List(operation(None, Some(house), countsForHouse = true))
      case Target.Members(members) =>
        members.map(member =>
          operation(
            Some(member),
            family.member(member).flatMap(_.house),
            points >= 0 || family.settings.removalsCountForHouse
          )
        )
    }
  }

  /** How many times the member got the action (not cancelled) in the period of its maximal
    * frequency (the day, or the week from Monday) containing `day`.
    */
  def timesDone(family: Family, member: String, action: Action, day: LocalDate): Int = {
    val first = action.maxFrequency.map(_.per) match {
      case Some(Period.Week) => day.minusDays(day.getDayOfWeek.getValue - 1L)
      case _ => day
    }
    family.operations.count(operation =>
      operation.cancelled.isEmpty && operation.member.contains(member) &&
        operation.action.contains(action.id) && {
          val done = operation.at.toLocalDate
          !done.isBefore(first) && !done.isAfter(day)
        }
    )
  }

  /** The members who already got the action as often as its maximal frequency allows (it is only a
    * warning: the parent can give it anyway).
    */
  def tooOften(
      family: Family,
      members: List[String],
      action: Action,
      day: LocalDate
  ): List[String] =
    action.maxFrequency.fold(Nil)(frequency =>
      members.filter(timesDone(family, _, action, day) >= frequency.times)
    )

  /** The active actions of this kind given the most often (at least once), the most first. */
  def favourites(family: Family, kind: ActionKind, count: Int): List[Action] = {
    val uses = family.operations
      .filter(_.cancelled.isEmpty)
      .flatMap(_.action)
      .groupMapReduce(identity)(_ => 1)(_ + _)
    family.actions
      .filter(action => action.active && action.kind == kind && uses.contains(action.id))
      .sortBy(action => -uses(action.id))
      .take(count)
  }
}
