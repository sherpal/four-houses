package models.sheets

class MigrationsSuite extends munit.FunSuite {

  private val oldHouses = List(
    List(
      "Id",
      "Nom",
      "Couleur principale",
      "Couleur secondaire",
      "Blason",
      "Mascotte",
      "Devise",
      "Active"
    ),
    List("coqus", "Coqûs", "#c62828", "#ffb300", "🐓", "Le coq", "", "oui"),
    // (the trailing empty cells are not read)
    List("lexir", "Lexir", "#6a1b9a", "#ffd54f", "🦎")
  )

  private def migrated(version: Int, sheets: Map[String, List[List[String]]]) =
    Migrations.after(version).foldLeft(sheets)((sheets, migration) => migration.migrate(sheets))

  test("the migrations are in order, and the current version is the last one") {
    val versions = Migrations.all.map(_.version)
    assertEquals(versions, versions.sorted)
    assertEquals(versions.distinct, versions)
    assertEquals(Migrations.current, versions.last)
    assertEquals(Migrations.after(0).map(_.version), versions)
    assertEquals(Migrations.after(Migrations.current), Nil)
  }

  test("the houses of the first version lose their secondary colour and mascot") {
    val houses = migrated(0, Map(Tables.houses.sheet -> oldHouses))(Tables.houses.sheet)
    assertEquals(houses.head, Tables.houses.headers)
    assertEquals(
      Tables.houses.read(houses.tail).map(house => (house.id, house.colour, house.crest)),
      List(("coqus", "#c62828", "🐓"), ("lexir", "#6a1b9a", "🦎"))
    )
  }

  test("a sheet already in the new format is left as it is") {
    val houses = Tables.houses.headers :: List(List("coqus", "Coqûs", "#c62828", "🐓", "", "oui"))
    assertEquals(migrated(0, Map(Tables.houses.sheet -> houses))(Tables.houses.sheet), houses)
  }

  test("the version of the spreadsheet is a row of the settings") {
    val rows = List(List("Scores négatifs permis", "non"), Tables.settings.versionRow(3))
    assertEquals(Tables.settings.version(rows), 3)
    assertEquals(Tables.settings.version(rows.take(1)), 0)
  }
}
