package models

class SpreadsheetIdSuite extends munit.FunSuite {

  private val id = "1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms"

  test("the id in a spreadsheet's URL") {
    assertEquals(
      SpreadsheetId.parse(s"https://docs.google.com/spreadsheets/d/$id/edit#gid=0"),
      Some(id)
    )
    assertEquals(SpreadsheetId.parse(s"  docs.google.com/spreadsheets/d/$id  "), Some(id))
  }

  test("an id alone") {
    assertEquals(SpreadsheetId.parse(id), Some(id))
  }

  test("neither") {
    assertEquals(SpreadsheetId.parse("https://www.google.com"), None)
    assertEquals(SpreadsheetId.parse(""), None)
  }
}
