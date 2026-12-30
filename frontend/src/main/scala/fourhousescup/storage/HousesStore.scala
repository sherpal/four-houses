package fourhousescup.storage

import scala.concurrent.{ExecutionContext, Future}

import fourhousescup.google.GoogleSheets
import models.HousePoints
import services.i18n.I18n

/** The houses and their points, in the sheet of the houses of the spreadsheet (a header row, then a
  * house per row, see [[HousePoints]]).
  */
final class HousesStore(sheets: GoogleSheets, val spreadsheetId: String)(using ExecutionContext) {
  import HousesStore.*

  def read(): Future[List[HousePoints]] =
    sheets.read(spreadsheetId, s"$sheet!A2:B").map(HousePoints.fromRows)

  /** Writes the points of the house (as a number, for the formulas of the spreadsheet). */
  def setPoints(house: HousePoints, points: Int): Future[Unit] =
    sheets.write(
      spreadsheetId,
      s"$sheet!B${house.row + 2}",
      List(List(points.toString)),
      GoogleSheets.Input.UserEntered
    )
}

object HousesStore {

  private def i18n: I18n = I18n.current

  private def sheet: String = i18n.housesSheet

  /** The spreadsheet id kept in the local storage, once chosen. */
  val spreadsheetKey = "spreadsheet-id"

  /** A new spreadsheet, with the default houses. */
  def create(sheets: GoogleSheets)(using ExecutionContext): Future[HousesStore] =
    sheets
      .create(i18n.spreadsheetTitle, List(sheet))
      .flatMap(spreadsheet => withDefaultHouses(sheets, spreadsheet.spreadsheetId))

  /** A spreadsheet of the user: checks that we can read it, and adds the sheet of the houses (with
    * the default houses) if it misses.
    */
  def existing(sheets: GoogleSheets, spreadsheetId: String)(using
      ExecutionContext
  ): Future[HousesStore] =
    sheets.spreadsheet(spreadsheetId).flatMap { spreadsheet =>
      if spreadsheet.sheets.exists(_.properties.title == sheet) then
        Future.successful(HousesStore(sheets, spreadsheetId))
      else
        sheets
          .addSheet(spreadsheetId, sheet)
          .flatMap(_ => withDefaultHouses(sheets, spreadsheetId))
    }

  private def withDefaultHouses(sheets: GoogleSheets, spreadsheetId: String)(using
      ExecutionContext
  ): Future[HousesStore] =
    sheets
      .write(
        spreadsheetId,
        s"$sheet!A1",
        List(i18n.houseHeader, i18n.pointsHeader) :: HousePoints.initialRows(i18n.defaultHouses),
        GoogleSheets.Input.UserEntered
      )
      .map(_ => HousesStore(sheets, spreadsheetId))
}
