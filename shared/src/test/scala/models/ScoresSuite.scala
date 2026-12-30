package models

import java.time.{LocalDate, LocalDateTime}

class ScoresSuite extends munit.FunSuite {

  private def house(id: String) = House(id, id.capitalize, "", "", "", "", "", active = true)

  private def member(id: String, house: String) =
    Member(id, id.capitalize, "", Some(house), None, Profile.Child, rewards = true, active = true)

  private def operation(
      day: Int,
      member: Option[String],
      house: String,
      points: Int,
      countsForHouse: Boolean = true,
      cancelled: Boolean = false
  ) = {
    val at = LocalDateTime.of(2027, 1, 1, 12, 0).plusDays(day - 1)
    Operation(
      s"op$day",
      at,
      member,
      Some(house),
      points,
      countsForHouse,
      None,
      "",
      "",
      "maman",
      Option.when(cancelled)(Cancellation(at.plusHours(1), "maman"))
    )
  }

  private val season =
    Season(
      "janvier",
      "Janvier",
      LocalDate.of(2027, 1, 1),
      LocalDate.of(2027, 1, 31),
      List("ezechiel", "jonas"),
      ""
    )

  private val family = Family.empty.copy(
    houses = List(house("lexir"), house("coqus"), house("gris").copy(active = false)),
    members = List(member("ezechiel", "lexir"), member("jonas", "coqus"), member("papy", "lexir")),
    seasons = List(season),
    operations = List(
      operation(4, Some("jonas"), "coqus", 10),
      operation(2, Some("ezechiel"), "lexir", 10),
      operation(3, Some("jonas"), "coqus", -5, countsForHouse = false),
      operation(5, Some("papy"), "lexir", 20),
      operation(6, None, "coqus", 5),
      operation(0, Some("ezechiel"), "lexir", 100),
      operation(7, Some("ezechiel"), "lexir", 50, cancelled = true)
    )
  )

  private val negativeScores = family.copy(settings = family.settings.copy(negativeScores = true))

  test("the season of a day") {
    val february =
      Season("fevrier", "", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 28), Nil, "")
    val special =
      Season("special", "", LocalDate.of(2027, 1, 20), LocalDate.of(2027, 2, 5), Nil, "")
    val seasons = List(season, february, special)
    assertEquals(Scores.seasonOf(seasons, LocalDate.of(2027, 1, 31)).map(_.id), Some("special"))
    assertEquals(Scores.seasonOf(seasons, LocalDate.of(2027, 1, 1)).map(_.id), Some("janvier"))
    assertEquals(Scores.seasonOf(seasons, LocalDate.of(2027, 3, 1)), None)
  }

  test("a member's points: those of the season, without the cancelled ones") {
    assertEquals(Scores.memberPoints(family, season, "ezechiel"), 10)
    assertEquals(Scores.memberPoints(family, season, "papy"), 20)
  }

  test("a score does not go under 0, unless negative scores are permitted") {
    // -5 on day 3 (from 0), then +10 on day 4
    assertEquals(Scores.memberPoints(family, season, "jonas"), 10)
    assertEquals(Scores.memberPoints(negativeScores, season, "jonas"), 5)
  }

  test("a house's points: its participants', the ones that count for it, and its own") {
    assertEquals(Scores.housePoints(family, season, "lexir"), 10)
    assertEquals(Scores.housePoints(family, season, "coqus"), 15)
  }

  test("the standings of the active houses, the ties at the same rank") {
    assertEquals(
      Scores
        .standings(family, season)
        .map(standing => (standing.house.id, standing.points, standing.rank)),
      List(("coqus", 15, 1), ("lexir", 10, 2))
    )
    val tied = family.copy(operations = family.operations :+ operation(8, None, "lexir", 5))
    assertEquals(
      Scores
        .standings(tied, season)
        .map(standing => (standing.house.id, standing.points, standing.rank)),
      List(("coqus", 15, 1), ("lexir", 15, 1))
    )
  }

  test("the rewards count only the points earned, and those for the member") {
    def reward(id: String, threshold: Int, members: List[String] = Nil, available: Boolean = true) =
      Reward(id, id, "", threshold, members, renewable = true, available)
    val withRewards = family.copy(
      rewards = List(
        reward("c", 20),
        reward("a", 5),
        reward("b", 10),
        reward("hidden", 1, available = false),
        reward("other", 2, members = List("ezechiel"))
      )
    )
    val jonas    = withRewards.members(1)
    val progress = Scores.rewardProgress(withRewards, season, jonas)
    assertEquals(progress.map(_.points), Some(10))
    assertEquals(progress.map(_.reached.map(_.id)), Some(List("a", "b")))
    assertEquals(progress.flatMap(_.next).map(_.id), Some("c"))
    assertEquals(progress.flatMap(_.missing), Some(10))
    assertEquals(Scores.rewardProgress(withRewards, season, jonas.copy(rewards = false)), None)
  }
}
