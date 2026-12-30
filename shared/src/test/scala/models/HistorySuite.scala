package models

import java.time.{LocalDate, LocalDateTime}

import models.History.{Filter, Who}

class HistorySuite extends munit.FunSuite {

  private def operation(
      id: String,
      day: LocalDate,
      member: Option[String],
      house: String,
      points: Int,
      cancelled: Boolean = false
  ) =
    Operation(
      id,
      day.atTime(18, 0),
      member,
      Some(house),
      points,
      countsForHouse = true,
      None,
      "",
      "",
      "maman",
      Option.when(cancelled)(Cancellation(day.atTime(19, 0), "papa"))
    )

  private val december = LocalDate.of(2026, 12, 30)
  private val january  = LocalDate.of(2027, 1, 2)

  private val family = Family.empty.copy(
    seasons = List(
      Season("decembre", "", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), Nil, ""),
      Season("janvier", "", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), Nil, "")
    ),
    operations = List(
      operation("1", december, Some("ezechiel"), "lexir", 5),
      operation("2", january, Some("jonas"), "coqus", -3),
      operation("3", january.plusDays(1), None, "lexir", 10),
      operation("4", december.minusDays(1), Some("ezechiel"), "lexir", 5, cancelled = true)
    )
  )

  private def ids(filter: Filter) = History.operations(family, filter).map(_.id)

  test("all the operations, the most recent first") {
    assertEquals(ids(Filter.all), List("3", "2", "1", "4"))
  }

  test("the operations of a member, or of a house") {
    assertEquals(ids(Filter.all.copy(who = Some(Who.Member("ezechiel")))), List("1", "4"))
    assertEquals(ids(Filter.all.copy(who = Some(Who.House("lexir")))), List("3", "1", "4"))
  }

  test("the operations of a season") {
    assertEquals(ids(Filter.all.copy(season = Some("janvier"))), List("3", "2"))
    assertEquals(ids(Filter.all.copy(season = Some("unknown"))), Nil)
  }

  test("the gains or the losses") {
    assertEquals(ids(Filter.all.copy(kind = Some(ActionKind.Loss))), List("2"))
    assertEquals(ids(Filter.all.copy(kind = Some(ActionKind.Gain))), List("3", "1", "4"))
  }

  test("without the cancelled operations") {
    assertEquals(ids(Filter.all.copy(cancelled = false)), List("3", "2", "1"))
  }

  test("cancelling and restoring an operation") {
    val at        = LocalDateTime.of(2027, 1, 4, 8, 30)
    val cancelled = History.cancel(family.operations.head, "papa", at)
    assertEquals(cancelled.cancelled, Some(Cancellation(at, "papa")))
    assertEquals(History.restore(cancelled), family.operations.head)
  }
}
