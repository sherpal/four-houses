package models

/** The id of a Google spreadsheet, as in its URL: docs.google.com/spreadsheets/d/<id>/edit. */
object SpreadsheetId {

  private val inUrl = """.*/spreadsheets/d/([a-zA-Z0-9_-]+).*""".r
  private val alone = """([a-zA-Z0-9_-]{20,})""".r

  /** The id in the URL of a spreadsheet, or the id itself (pasted by the user). */
  def parse(text: String): Option[String] = text.trim match {
    case inUrl(id) => Some(id)
    case alone(id) => Some(id)
    case _ => None
  }

  def url(id: String): String = s"https://docs.google.com/spreadsheets/d/$id/edit"
}
