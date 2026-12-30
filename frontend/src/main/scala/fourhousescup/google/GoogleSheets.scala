package fourhousescup.google

import scala.concurrent.{ExecutionContext, Future}

import io.circe.{Decoder, Json}
import io.circe.syntax.*
import urldsl.errors.DummyError
import urldsl.language.PathSegment
import urldsl.language.dummyErrorImpl.*
import urldsl.vocabulary.UrlMatching

import fourhousescup.http.{Header, HttpClient, HttpError, Url}

/** The Google Sheets API (v4, https://developers.google.com/sheets/api/reference/rest), as the
  * signed in user ([[GoogleAuth]]).
  *
  * A spreadsheet is given by its id (in its URL: docs.google.com/spreadsheets/d/<id>/edit), and
  * cells by a range in A1 notation, e.g. "'Maisons'!A2:B" (columns A to B of the sheet "Maisons",
  * from its second row). The cells are read as they are shown (formatted), and written as they are
  * given ([[GoogleSheets.Input.Raw]]: Google does not turn "12" into a number, nor "=A1" into a
  * formula) or as if the user typed them ([[GoogleSheets.Input.UserEntered]]), so they are strings
  * both ways.
  */
final class GoogleSheets(auth: GoogleAuth)(using ExecutionContext) {
  import GoogleSheets.*

  private val http = HttpClient("https://sheets.googleapis.com/v4/spreadsheets")

  /** Makes the request with the access token. If Google refuses it, the user must sign in again
    * (there is no refresh token in the browser, see [[GoogleAuth]]).
    */
  private def authorized[A](request: Seq[Header] => Future[A]): Future[A] =
    auth.accessToken().flatMap(token => request(Seq(Header.bearer(token)))).recoverWith {
      case error: HttpError if error.status == 401 =>
        auth.accessTokenRefused()
        Future.failed(GoogleAuth.NotSignedIn())
    }

  /** A new spreadsheet, in the user's Drive, with these sheets (or one, "Feuille 1"). */
  def create(title: String, sheetTitles: List[String] = Nil): Future[Spreadsheet] =
    authorized(headers =>
      http.send[Json, Spreadsheet](
        "POST",
        Url.empty,
        Json
          .obj(
            "properties" -> Json.obj("title" -> title.asJson),
            "sheets" -> Option
              .when(sheetTitles.nonEmpty)(
                sheetTitles
                  .map(sheet => Json.obj("properties" -> Json.obj("title" -> sheet.asJson)))
              )
              .asJson
          )
          .dropNullValues,
        headers
      )
    )

  /** The title of the spreadsheet, and its sheets. */
  def spreadsheet(spreadsheetId: String): Future[Spreadsheet] =
    authorized(headers =>
      http.get[Spreadsheet](
        Url(
          Routes.spreadsheet,
          UrlMatching(spreadsheetId, "spreadsheetId,properties.title,sheets.properties")
        ),
        headers
      )
    )

  /** Adds sheets (tabs) to the spreadsheet. */
  def addSheets(spreadsheetId: String, titles: List[String]): Future[Unit] =
    authorized(headers =>
      http
        .send[Json, Json](
          "POST",
          Url(Routes.batchUpdate, spreadsheetId),
          Json.obj(
            "requests" -> titles
              .map(title =>
                Json.obj("addSheet" -> Json.obj("properties" -> Json.obj("title" -> title.asJson)))
              )
              .asJson
          ),
          headers
        )
        .map(_ => ())
    )

  /** The rows of the range (without the empty ones at its end, and each without its empty cells at
    * its end).
    */
  def read(spreadsheetId: String, range: String): Future[Rows] =
    authorized(headers =>
      http
        .get[ValueRange](Url(Routes.values, (spreadsheetId, range)), headers)
        .map(_.values.getOrElse(Nil))
    )

  /** The rows of several ranges (see [[read]]), in their order, at once. */
  def readAll(spreadsheetId: String, ranges: List[String]): Future[List[Rows]] =
    authorized(headers =>
      http
        .get[BatchValueRanges](
          Url(Routes.batchGet, UrlMatching(spreadsheetId, ranges)),
          headers
        )
        .map(_.valueRanges.map(_.values.getOrElse(Nil)))
    )

  /** Writes the rows from the top left corner of the range (over what is there). */
  def write(
      spreadsheetId: String,
      range: String,
      rows: Rows,
      input: Input = Input.Raw
  ): Future[Unit] =
    authorized(headers =>
      http
        .send[Json, Json](
          "PUT",
          Url(Routes.write, UrlMatching((spreadsheetId, range), input.option)),
          rowsJson(range, rows),
          headers
        )
        .map(_ => ())
    )

  /** Writes the rows of several ranges (see [[write]]), at once. */
  def writeAll(
      spreadsheetId: String,
      data: List[(String, Rows)],
      input: Input = Input.Raw
  ): Future[Unit] =
    authorized(headers =>
      http
        .send[Json, Json](
          "POST",
          Url(Routes.batchWrite, spreadsheetId),
          Json.obj(
            "valueInputOption" -> input.option.asJson,
            "data"             -> data.map((range, rows) => rowsJson(range, rows)).asJson
          ),
          headers
        )
        .map(_ => ())
    )

  /** Adds the rows after the last row of the table found in the range (e.g. "Activités!A:C"). */
  def append(
      spreadsheetId: String,
      range: String,
      rows: Rows,
      input: Input = Input.Raw
  ): Future[Unit] =
    authorized(headers =>
      http
        .send[Json, Json](
          "POST",
          Url(Routes.append, UrlMatching((spreadsheetId, range), (input.option, "INSERT_ROWS"))),
          rowsJson(range, rows),
          headers
        )
        .map(_ => ())
    )

  /** Empties the cells of the range (keeping their format). */
  def clear(spreadsheetId: String, range: String): Future[Unit] =
    authorized(headers =>
      http
        .send[Json, Json]("POST", Url(Routes.clear, (spreadsheetId, range)), Json.obj(), headers)
        .map(_ => ())
    )
}

object GoogleSheets {

  /** The API's paths and queries (with url-dsl), after .../v4/spreadsheets. */
  private object Routes {

    /** A segment followed by one of Google's custom methods, e.g. "<id>:batchUpdate". */
    private def withMethod(method: String): PathSegment[String, DummyError] =
      segment[String].as[String](_.stripSuffix(s":$method"), value => s"$value:$method")

    /** (spreadsheet id, fields) */
    val spreadsheet = (root / segment[String]) ? param[String]("fields")

    val batchUpdate = root / withMethod("batchUpdate")

    /** (spreadsheet id, range) */
    val values = root / segment[String] / "values" / segment[String]

    /** (spreadsheet id, ranges) */
    val batchGet = (root / segment[String] / "values:batchGet") ? listParam[String]("ranges")

    val batchWrite = root / segment[String] / "values:batchUpdate"

    /** ((spreadsheet id, range), valueInputOption) */
    val write = values ? param[String]("valueInputOption")

    /** ((spreadsheet id, range), (valueInputOption, insertDataOption)) */
    val append = (root / segment[String] / "values" / withMethod("append")) ?
      (param[String]("valueInputOption") & param[String]("insertDataOption"))

    val clear = root / segment[String] / "values" / withMethod("clear")
  }

  /** Rows of cells. */
  type Rows = List[List[String]]

  /** How Google takes the cells written (`valueInputOption`). */
  enum Input(val option: String) {

    /** As they are: strings. */
    case Raw extends Input("RAW")

    /** As if the user typed them: "12" is a number, "=A1" a formula. */
    case UserEntered extends Input("USER_ENTERED")
  }

  final case class Spreadsheet(
      spreadsheetId: String,
      properties: SpreadsheetProperties,
      sheets: List[Sheet]
  ) derives Decoder

  final case class SpreadsheetProperties(title: String) derives Decoder

  final case class Sheet(properties: SheetProperties) derives Decoder

  /** (Google leaves out the zeros, e.g. the id of the first sheet.) */
  final case class SheetProperties(sheetId: Option[Int], title: String) derives Decoder {
    def id: Int = sheetId.getOrElse(0)
  }

  private final case class ValueRange(values: Option[Rows]) derives Decoder

  private final case class BatchValueRanges(valueRanges: List[ValueRange]) derives Decoder

  private def rowsJson(range: String, rows: Rows): Json =
    Json.obj("range" -> range.asJson, "majorDimension" -> "ROWS".asJson, "values" -> rows.asJson)
}
