package models

import java.time.LocalDate

class SeasonsSuite extends munit.FunSuite {

  private def day(month: Int, day: Int, year: Int = 2027) = LocalDate.of(year, month, day)

  private def house(id: String) = House(id, id.capitalize, "", "", "", "", "", active = true)

  private def operation(id: String, at: LocalDate, house: String, points: Int) =
    Operation(
      id,
      at.atTime(12, 0),
      None,
      Some(house),
      points,
      countsForHouse = true,
      None,
      "",
      "",
      "maman",
      None
    )

  private val december =
    Season(
      "decembre",
      "Saison de décembre 2026",
      day(12, 1, 2026),
      day(12, 31, 2026),
      Nil,
      "",
      SeasonLength.Month
    )

  private val family = Family.empty.copy(
    houses = List(house("lexir"), house("coqus"), house("gris")),
    seasons = List(december)
  )

  test("the end of a season of a given length") {
    assertEquals(Seasons.end(day(1, 4), SeasonLength.Week, day(1, 4)), day(1, 10))
    assertEquals(Seasons.end(day(1, 15), SeasonLength.Month, day(1, 15)), day(2, 14))
    assertEquals(Seasons.end(day(1, 1), SeasonLength.Quarter, day(1, 1)), day(3, 31))
    assertEquals(Seasons.end(day(1, 1), SeasonLength.Custom, day(1, 20)), day(1, 20))
  }

  test("the names of the seasons") {
    def name(start: LocalDate, length: SeasonLength, end: LocalDate = day(1, 1)) =
      Seasons.season(start, length, end, Nil, Set.empty).name
    assertEquals(name(day(1, 1), SeasonLength.Month), "Saison de janvier 2027")
    assertEquals(name(day(1, 4), SeasonLength.Week), "Semaine du 4 janvier 2027")
    assertEquals(name(day(2, 1), SeasonLength.Week), "Semaine du 1er février 2027")
    assertEquals(
      name(day(11, 1, 2026), SeasonLength.Quarter),
      "Trimestre de novembre 2026 à janvier 2027"
    )
    assertEquals(name(day(1, 1), SeasonLength.Quarter), "Trimestre de janvier à mars 2027")
    assertEquals(name(day(1, 4), SeasonLength.Custom, day(1, 17)), "Saison du 4 au 17 janvier 2027")
    assertEquals(name(day(1, 15), SeasonLength.Month), "Saison du 15 janvier au 14 février 2027")
    assertEquals(
      Seasons
        .season(day(1, 1), SeasonLength.Month, day(1, 1), Nil, Set("saison-de-janvier-2027"))
        .id,
      "saison-de-janvier-2027-2"
    )
  }

  test("closing a season: the house with the most points wins") {
    val result = Seasons
      .close(
        family.copy(operations =
          List(
            operation("1", day(12, 5, 2026), "lexir", 30),
            operation("2", day(12, 6, 2026), "coqus", 20),
            operation("3", day(1, 2), "coqus", 50)
          )
        ),
        december,
        day(1, 1)
      )
      .result
    assertEquals(
      result,
      Some(SeasonResult(day(1, 1), List("lexir"), List("lexir" -> 30, "coqus" -> 20, "gris" -> 0)))
    )
  }

  test("closing a season: houses with as many points win together, and nobody without points") {
    def winners(operations: List[Operation]) =
      Seasons.close(family.copy(operations = operations), december, day(1, 1)).result.map(_.winners)
    assertEquals(
      winners(
        List(
          operation("1", day(12, 5, 2026), "lexir", 30),
          operation("2", day(12, 6, 2026), "coqus", 30)
        )
      ),
      Some(List("coqus", "lexir"))
    )
    assertEquals(winners(Nil), Some(Nil))
  }

  test("the seasons to close are the ended ones, not closed yet") {
    assertEquals(Seasons.toClose(family, day(12, 31, 2026)), Nil)
    assertEquals(Seasons.toClose(family, day(1, 1)).map(_.id), List("decembre"))
    val closed = family.copy(seasons = List(Seasons.close(family, december, day(1, 1))))
    assertEquals(Seasons.toClose(closed, day(1, 2)), Nil)
  }

  test("the next season follows the last one, as long as it") {
    assertEquals(Seasons.next(family, day(12, 31, 2026)), None)
    val january = Seasons.next(family, day(1, 1)).get
    assertEquals(
      (january.id, january.start, january.end, january.length),
      ("saison-de-janvier-2027", day(1, 1), day(1, 31), SeasonLength.Month)
    )
    // (the app was not opened for a while: the season of today)
    assertEquals(Seasons.next(family, day(3, 10)).map(_.name), Some("Saison de mars 2027"))
    val fortnight = december.copy(end = day(12, 14, 2026), length = SeasonLength.Custom)
    assertEquals(
      Seasons
        .next(family.copy(seasons = List(fortnight)), day(12, 20, 2026))
        .map(season => (season.start, season.end)),
      Some((day(12, 15, 2026), day(12, 28, 2026)))
    )
  }

  test("no next season when the family does not chain them, or when one is running") {
    val unchained = family.copy(settings = family.settings.copy(chainSeasons = false))
    assertEquals(Seasons.next(unchained, day(1, 1)), None)
    val later = Season("fevrier", "", day(2, 1), day(2, 28), Nil, "")
    assertEquals(Seasons.next(family.copy(seasons = List(december, later)), day(1, 15)), None)
    assertEquals(Seasons.next(Family.empty, day(1, 15)), None)
  }

  test("the cups won by the houses") {
    def closed(id: String, winners: List[String]) =
      december.copy(id = id, result = Some(SeasonResult(day(1, 1), winners, Nil)))
    val seasons = List(closed("a", List("lexir")), closed("b", List("lexir", "coqus")), december)
    assertEquals(Seasons.cups(family.copy(seasons = seasons)), Map("lexir" -> 2, "coqus" -> 1))
  }
}
