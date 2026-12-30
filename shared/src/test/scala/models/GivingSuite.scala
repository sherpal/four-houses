package models

import java.time.{LocalDate, LocalDateTime}

import models.Giving.Target

class GivingSuite extends munit.FunSuite {

  private def member(id: String, house: Option[String], profile: Profile = Profile.Child) =
    Member(id, id.capitalize, "", house, None, profile, rewards = true, active = true)

  private def action(id: String, kind: ActionKind, frequency: Option[Frequency] = None) =
    Action(id, id, "", "", "", 5, kind, Nil, frequency, active = true)

  private val bed      = action("lit", ActionKind.Gain, Some(Frequency(1, Period.Day)))
  private val table    = action("table", ActionKind.Gain, Some(Frequency(2, Period.Week)))
  private val dishes   = action("vaisselle", ActionKind.Gain)
  private val insult   = action("insulte", ActionKind.Loss)
  private val inactive = action("ancienne", ActionKind.Gain).copy(active = false)

  /** Wednesday 6 January 2027. */
  private val wednesday = LocalDate.of(2027, 1, 6)

  private def done(id: String, action: Action, day: LocalDate, cancelled: Boolean = false) =
    Operation(
      id,
      day.atTime(18, 0),
      Some("jonas"),
      Some("coqus"),
      5,
      countsForHouse = true,
      Some(action.id),
      action.label,
      "",
      "maman",
      Option.when(cancelled)(Cancellation(day.atTime(19, 0), "maman"))
    )

  private val family = Family.empty.copy(
    members = List(
      member("ezechiel", Some("lexir")),
      member("jonas", Some("coqus")),
      member("maman", None, Profile.Parent),
      member("papa", Some("lexir"), Profile.Parent),
      member("ancien", Some("lexir")).copy(active = false)
    ),
    actions = List(bed, table, dishes, insult, inactive),
    operations = List(
      done("1", bed, wednesday),
      done("2", bed, wednesday.minusDays(1)),
      done("3", table, wednesday.minusDays(2)),
      done("4", table, wednesday.minusDays(3)),
      done("5", dishes, wednesday, cancelled = true),
      done("6", dishes, wednesday),
      done("7", insult, wednesday),
      done("8", inactive, wednesday),
      done("9", inactive, wednesday)
    )
  )

  private val at = LocalDateTime.of(2027, 1, 6, 20, 0)

  private def ids(): () => String = {
    val next = Iterator.from(1).map(n => s"id$n")
    () => next.next()
  }

  test("the beneficiaries are the active members, but the parents without a house") {
    assertEquals(Giving.beneficiaries(family).map(_.id), List("ezechiel", "jonas", "papa"))
  }

  test("points to members: an operation each, with their house") {
    val operations = Giving.operations(
      family,
      Target.Members(List("ezechiel", "maman")),
      5,
      Some(bed),
      "Faire son lit",
      "Bravo",
      "papa",
      at,
      ids()
    )
    assertEquals(operations.map(_.id), List("id1", "id2"))
    assertEquals(operations.map(_.member), List(Some("ezechiel"), Some("maman")))
    assertEquals(operations.map(_.house), List(Some("lexir"), None))
    assert(
      operations.forall(operation =>
        operation.points == 5 && operation.countsForHouse && operation.action.contains("lit") &&
          operation.comment == "Bravo" && operation.by == "papa" && operation.at == at &&
          operation.cancelled.isEmpty
      )
    )
  }

  test("a removal counts for the house only when the family wants it") {
    def counts(family: Family) =
      Giving
        .operations(family, Target.Members(List("jonas")), -5, None, "", "", "papa", at, ids())
        .map(_.countsForHouse)

    assertEquals(counts(family), List(false))
    assertEquals(
      counts(family.copy(settings = family.settings.copy(removalsCountForHouse = true))),
      List(true)
    )
  }

  test("points to a house directly") {
    val operations =
      Giving.operations(family, Target.House("coqus"), -10, None, "", "", "papa", at, ids())
    assertEquals(
      operations.map(operation => (operation.member, operation.house, operation.countsForHouse)),
      List((None, Some("coqus"), true))
    )
  }

  test("the times an action was done in its period") {
    assertEquals(Giving.timesDone(family, "jonas", bed, wednesday), 1)
    assertEquals(Giving.timesDone(family, "ezechiel", bed, wednesday), 0)
    // (from Monday: Sunday's one is in the week before)
    assertEquals(Giving.timesDone(family, "jonas", table, wednesday), 1)
    assertEquals(Giving.timesDone(family, "jonas", table, wednesday.plusDays(4)), 1)
    // (the cancelled ones do not count)
    assertEquals(Giving.timesDone(family, "jonas", dishes, wednesday), 1)
  }

  test("the members who got an action too often") {
    val both = List("ezechiel", "jonas")
    assertEquals(Giving.tooOften(family, both, bed, wednesday), List("jonas"))
    assertEquals(Giving.tooOften(family, both, bed, wednesday.plusDays(1)), Nil)
    assertEquals(Giving.tooOften(family, both, table, wednesday), Nil)
    assertEquals(Giving.tooOften(family, both, dishes, wednesday), Nil)
  }

  test("the favourite actions") {
    assertEquals(
      Giving.favourites(family, ActionKind.Gain, 3).map(_.id),
      List("lit", "table", "vaisselle")
    )
    assertEquals(Giving.favourites(family, ActionKind.Gain, 1).map(_.id), List("lit"))
    assertEquals(Giving.favourites(family, ActionKind.Loss, 3).map(_.id), List("insulte"))
  }
}
