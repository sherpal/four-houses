package services.i18n

/** The texts of the UI, in one language (one implementation per language: only French, for now).
  */
trait I18n {

  def appTitle: String

  // --- Google ---

  def googleClientMissing: String
  def signInExplanation: String
  def signInWithGoogle: String
  def signOut: String
  def notSignedInWithGoogle: String
  def googleSignInFailed(reason: String): String

  /** The user unchecked the access to the spreadsheets on Google's consent page. */
  def spreadsheetsAccessRefused: String

  // --- Common ---

  def retry: String
  def reload: String
  def somethingFailed(reason: String): String

  // --- The spreadsheet ---

  def spreadsheetTitle: String
  def spreadsheetExplanation: String
  def createSpreadsheet: String
  def orUseExistingSpreadsheet: String
  def spreadsheetUrlPlaceholder: String
  def useSpreadsheet: String
  def notASpreadsheetUrl: String
  def openSpreadsheet: String
  def changeSpreadsheet: String

  // --- The houses ---

  def housesSheet: String
  def houseHeader: String
  def pointsHeader: String
  def defaultHouses: List[String]
  def noHouses(sheet: String): String

  /** "12 points" */
  def points(count: Int): String
}

object I18n {

  /** The language of the app. */
  val current: I18n = FrenchI18n
}
