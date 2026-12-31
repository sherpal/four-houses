package models.sheets

import java.time.{LocalDate, LocalDateTime}

import models.*

class TablesSuite extends munit.FunSuite {

  private def roundTrip[A](table: Table[A], elements: List[A])(using munit.Location): Unit = {
    elements.foreach(element => assertEquals(table.toRow(element).size, table.headers.size))
    assertEquals(table.read(elements.map(table.toRow)), elements)
  }

  test("the defaults are written and read back as they are") {
    val family = Defaults.family(LocalDate.of(2027, 1, 15))
    roundTrip(Tables.houses, family.houses)
    roundTrip(Tables.actions, family.actions)
    roundTrip(Tables.rewards, family.rewards)
    roundTrip(Tables.seasons, family.seasons)
  }

  test("members and operations are written and read back as they are") {
    roundTrip(
      Tables.members,
      List(
        Member(
          "jonas",
          "Jonas",
          "🦁",
          Some("coqus"),
          Some(LocalDate.of(2020, 3, 1)),
          Profile.Child,
          rewards = true,
          active = true
        ),
        Member("maman", "Maman", "🌸", None, None, Profile.Parent, rewards = false, active = false),
        Member(
          "papy",
          "Papy",
          "",
          Some("lexir"),
          None,
          Profile.Other,
          rewards = false,
          active = true
        )
      )
    )
    roundTrip(
      Tables.operations,
      List(
        Operation(
          "a1",
          LocalDateTime.of(2027, 1, 5, 18, 32),
          Some("jonas"),
          Some("coqus"),
          10,
          countsForHouse = true,
          Some("faire-son-lit"),
          "Faire son lit",
          "",
          "maman",
          None
        ),
        Operation(
          "a2",
          LocalDateTime.of(2027, 1, 5, 18, 32, 7),
          None,
          Some("lexir"),
          -5,
          countsForHouse = false,
          None,
          "Bruit",
          "=1+1",
          "papa",
          Some(Cancellation(LocalDateTime.of(2027, 1, 6, 8, 0), "maman"))
        )
      )
    )
  }

  test("seasons are written and read back as they are") {
    roundTrip(
      Tables.seasons,
      List(
        Season(
          "semaine",
          "Semaine du 4 janvier 2027",
          LocalDate.of(2027, 1, 4),
          LocalDate.of(2027, 1, 10),
          List("ezechiel", "jonas"),
          "Une sortie au parc",
          SeasonLength.Week,
          Some(
            SeasonResult(
              LocalDate.of(2027, 1, 11),
              List("lexir", "coqus"),
              List("lexir" -> 40, "coqus" -> 40, "singe-gris" -> 0)
            )
          )
        )
      )
    )
  }

  test("unlocked rewards are written and read back as they are") {
    roundTrip(
      Tables.unlocks,
      List(
        Unlock("e-jeu-dec", "ezechiel", "jeu", "dec", LocalDate.of(2026, 12, 5), None),
        Unlock(
          "e-film-dec",
          "ezechiel",
          "film",
          "dec",
          LocalDate.of(2026, 12, 6),
          Some(Use(LocalDate.of(2026, 12, 8), "maman"))
        )
      )
    )
  }

  test("a season written before its length was kept is a month when it is a calendar month") {
    val rows = List(
      List("decembre", "Décembre", "2026-12-01", "2026-12-31"),
      List("noel", "Noël", "2026-12-20", "2027-01-03")
    )
    assertEquals(
      Tables.seasons.read(rows).map(_.length),
      List(SeasonLength.Month, SeasonLength.Custom)
    )
  }

  test("the settings are written and read back as they are") {
    val settings = Settings(
      Some("abc"),
      removalsCountForHouse = true,
      negativeScores = false,
      chainSeasons = false
    )
    assertEquals(Tables.settings.fromRows(Tables.settings.toRows(settings)), settings)
    assertEquals(Tables.settings.fromRows(Nil), Settings.default)
  }

  test("rows edited by hand are read as best as possible") {
    assertEquals(
      Tables.actions.read(
        List(
          Nil,
          List("", "Sans id", "", "", "", "5"),
          List("sans-points", "Sans points"),
          List(" x ", " Ranger ", "🧸", "", "Tâches", "-5", "", " a ,b,, ", "2 / Semaine", "FAUX")
        )
      ),
      List(
        Action(
          "x",
          "Ranger",
          "🧸",
          "",
          "Tâches",
          5,
          ActionKind.Loss,
          List("a", "b"),
          Some(Frequency(2, Period.Week)),
          active = false
        )
      )
    )
  }

  test("the upsert replaces the element with the same id, or adds it at the end") {
    val family = Defaults.family(LocalDate.of(2027, 1, 15))
    val lexir  = family.houses.head
    assertEquals(
      Tables.houses.upsert(family, lexir.copy(name = "Lexir !")).houses.map(_.name),
      List("Lexir !", "Coqûs", "Singe gris", "Maison 4")
    )
    assertEquals(
      Tables.houses.upsert(family, lexir.copy(id = "new")).houses.map(_.id),
      List("lexir", "coqus", "singe-gris", "maison-4", "new")
    )
  }

  test("the last column is the letter of the last header") {
    assertEquals(Tables.houses.lastColumn, 'F')
    assertEquals(Tables.operations.lastColumn, 'L')
  }
}
