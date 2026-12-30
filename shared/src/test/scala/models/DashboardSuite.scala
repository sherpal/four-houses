package models

import java.time.{LocalDate, LocalDateTime}

class DashboardSuite extends munit.FunSuite {

  private def member(id: String, rewards: Boolean = true) =
    Member(id, id.capitalize, "", Some("lexir"), None, Profile.Child, rewards, active = true)

  private def operation(id: String, day: Int, member: String, points: Int, cancelled: Boolean) =
    Operation(
      id,
      LocalDateTime.of(2027, 1, day, 12, 0),
      Some(member),
      Some("lexir"),
      points,
      countsForHouse = true,
      None,
      "",
      "",
      "maman",
      Option.when(cancelled)(Cancellation(LocalDateTime.of(2027, 1, day, 13, 0), "maman"))
    )

  private val season =
    Season("janvier", "", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), Nil, "")

  private def reward(id: String, threshold: Int) =
    Reward(id, id, "", threshold, Nil, renewable = true, available = true)

  private val family = Family.empty.copy(
    members = List(member("ezechiel"), member("jonas"), member("papa", rewards = false)),
    rewards = List(reward("jeu", 50), reward("repas", 100)),
    seasons = List(season),
    operations = List(
      operation("1", 2, "ezechiel", 30, cancelled = false),
      operation("2", 3, "jonas", -5, cancelled = false),
      operation("3", 4, "jonas", 20, cancelled = true),
      operation("4", 5, "jonas", 10, cancelled = false),
      operation("5", 6, "ezechiel", 30, cancelled = false)
    )
  )

  test("the last good actions") {
    assertEquals(Dashboard.lastGoodActions(family, season, 2).map(_.id), List("5", "4"))
    assertEquals(Dashboard.lastGoodActions(family, season, 9).map(_.id), List("5", "4", "1"))
  }

  test("the scale of the hourglasses") {
    assertEquals(Dashboard.hourglassScale(Nil), 100)
    assertEquals(Dashboard.hourglassScale(List(20, 80)), 100)
    assertEquals(Dashboard.hourglassScale(List(101, 0)), 150)
    assertEquals(Dashboard.hourglassScale(List(150)), 150)
  }

  test("the rewards newly reached") {
    val before = family.copy(operations = family.operations.filterNot(_.id == "5"))
    assertEquals(
      Dashboard
        .newlyReached(before, family, season)
        .map((member, reward) => (member.id, reward.id)),
      List("ezechiel" -> "jeu")
    )
    assertEquals(Dashboard.newlyReached(family, family, season), Nil)
  }

  test("the members whose progress is shown") {
    assertEquals(Dashboard.progressing(family).map(_.id), List("ezechiel", "jonas"))
  }
}
