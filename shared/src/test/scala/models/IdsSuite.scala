package models

import java.time.LocalDate

class IdsSuite extends munit.FunSuite {

  test("slugs are readable") {
    assertEquals(Ids.slug("Ézéchiel"), "ezechiel")
    assertEquals(Ids.slug("  Singe   gris! "), "singe-gris")
    assertEquals(Ids.slug("Cœur 2"), "coeur-2")
    assertEquals(Ids.slug("🦁"), "x")
  }

  test("readable ids avoid the ones taken") {
    assertEquals(Ids.readable("Lexir", Set.empty), "lexir")
    assertEquals(Ids.readable("Lexir", Set("lexir", "lexir-2")), "lexir-3")
  }

  test("the defaults have distinct ids") {
    val family = Defaults.family(LocalDate.of(2027, 1, 15))
    List(family.houses.map(_.id), family.actions.map(_.id), family.rewards.map(_.id)).foreach(ids =>
      assertEquals(ids.distinct, ids)
    )
  }

  test("the season of the month goes from its first day to its last one") {
    val season = Defaults.monthSeason(LocalDate.of(2028, 2, 10))
    assertEquals(season.name, "Saison de février 2028")
    assertEquals((season.start, season.end), (LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)))
  }
}
