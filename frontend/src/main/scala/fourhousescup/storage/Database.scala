package fourhousescup.storage

import java.time.LocalDate

import scala.concurrent.{ExecutionContext, Future}

import org.scalajs.dom

import fourhousescup.google.GoogleSheets
import fourhousescup.google.GoogleSheets.Rows
import models.sheets.{Migration, Migrations, Table, Tables}
import models.{Defaults, Family, Settings}
import services.i18n.I18n

/** The family's spreadsheet (a sheet per table, see [[Tables]]), read all at once, and written an
  * element (a row) at a time. Each read and write first checks that the spreadsheet is not of a
  * newer version (see [[Database.OutdatedApp]]).
  */
final class Database(sheets: GoogleSheets, val spreadsheetId: String)(using ExecutionContext) {

  /** Reads this range, once the version of the spreadsheet is checked (in the same request). */
  private def checked(range: String): Future[Rows] =
    sheets
      .readAll(spreadsheetId, List(Table.range(Tables.settings.sheet, "A2:B"), range))
      .map { all =>
        Database.check(Tables.settings.version(all.head))
        all(1)
      }

  def load(): Future[Family] =
    sheets
      .readAll(
        spreadsheetId,
        Table.range(Tables.settings.sheet, "A2:B") ::
          Tables.all.map(table => Table.range(table.sheet, s"A2:${table.lastColumn}"))
      )
      .map {
        case settings :: houses :: members :: actions :: rewards :: seasons :: operations ::
            unlocks :: Nil =>
          Database.check(Tables.settings.version(settings))
          Family(
            Tables.settings.fromRows(settings),
            Tables.houses.read(houses),
            Tables.members.read(members),
            Tables.actions.read(actions),
            Tables.rewards.read(rewards),
            Tables.seasons.read(seasons),
            Tables.operations.read(operations),
            Tables.unlocks.read(unlocks)
          )
        case ranges => throw IllegalStateException(s"${ranges.size} ranges read")
      }

  /** Writes the element over the row with its id (looked for now: the parents may have moved the
    * rows), or after the last row.
    */
  def save[A](table: Table[A], element: A): Future[Unit] = saveAll(table, List(element))

  /** Writes the elements over the rows with their ids, or after the last row (see [[save]]). */
  def saveAll[A](table: Table[A], elements: List[A]): Future[Unit] =
    checked(Table.range(table.sheet, "A:A")).flatMap { rows =>
      val ids = rows.map(_.headOption.map(_.trim))
      val (found, missing) = elements.partitionMap(element =>
        ids.indexOf(Some(table.id(element))) match {
          case -1 => Right(element)
          case index => Left(index -> element)
        }
      )
      for {
        _ <-
          if found.isEmpty then Future.unit
          else
            sheets.writeAll(
              spreadsheetId,
              found.map((index, element) =>
                Table.range(table.sheet, s"A${index + 1}") -> List(table.toRow(element))
              )
            )
        _ <- if missing.isEmpty then Future.unit else append(table, missing)
      } yield ()
    }

  /** Writes new elements after the last row (e.g. the operations, whose ids are new). */
  def append[A](table: Table[A], elements: List[A]): Future[Unit] =
    sheets
      .read(spreadsheetId, Table.range(Tables.settings.sheet, "A2:B"))
      .flatMap { settings =>
        Database.check(Tables.settings.version(settings))
        sheets.append(
          spreadsheetId,
          Table.range(table.sheet, s"A:${table.lastColumn}"),
          elements.map(table.toRow)
        )
      }

  /** Writes each setting over the row with its name (the parents may have moved the rows, and the
    * version has a row too), or after the last row.
    */
  def saveSettings(settings: Settings): Future[Unit] =
    checked(Table.range(Tables.settings.sheet, "A:A")).flatMap { rows =>
      val names = rows.map(_.headOption.map(_.trim))
      val (found, missing) = Tables.settings
        .toRows(settings)
        .partitionMap(row =>
          names.indexOf(row.headOption) match {
            case -1 => Right(row)
            case index => Left(index -> row)
          }
        )
      sheets.writeAll(
        spreadsheetId,
        found.map((index, row) =>
          Table.range(Tables.settings.sheet, s"A${index + 1}") -> List(row)
        ) ++
          Option
            .when(missing.nonEmpty)(
              Table.range(Tables.settings.sheet, s"A${rows.size + 1}") -> missing
            )
            .toList
      )
    }
}

object Database {

  /** The spreadsheet id kept in the local storage, once chosen. */
  val spreadsheetKey = "spreadsheet-id"

  /** A sheet of the spreadsheet has the name of one of the app, but other headers. */
  final class NotOurSpreadsheet(sheet: String)
      extends Exception(I18n.current.notOurSpreadsheet(sheet))

  /** The spreadsheet was migrated by a newer version of the app: this one must not read or write it
    * anymore (the page must be loaded again).
    */
  final class OutdatedApp extends Exception(I18n.current.outdatedApp)

  private def check(version: Int): Unit =
    if version > Migrations.current then throw OutdatedApp()

  /** The headers of each sheet. */
  private val headers: List[(String, List[String])] =
    (Tables.settings.sheet -> Tables.settings.headers) ::
      Tables.all.map(table => table.sheet -> table.headers)

  /** A new spreadsheet, with the defaults (see [[Defaults]]). Gives its id. */
  def create(sheets: GoogleSheets, today: LocalDate)(using ExecutionContext): Future[String] =
    sheets.create(I18n.current.spreadsheetTitle, Tables.sheets).flatMap { spreadsheet =>
      withDefaults(sheets, spreadsheet.spreadsheetId, today).map(_ => spreadsheet.spreadsheetId)
    }

  /** The spreadsheet with this id, made ready: a spreadsheet without the app's sheets gets them
    * with the defaults; one made by an older version of the app gets the sheets it misses, then the
    * migrations it misses (see [[Migrations]]), then the columns it misses. Fails with
    * [[OutdatedApp]] for a spreadsheet of a newer version.
    */
  def open(sheets: GoogleSheets, spreadsheetId: String, today: LocalDate)(using
      ExecutionContext
  ): Future[Database] =
    sheets.spreadsheet(spreadsheetId).flatMap { spreadsheet =>
      val existing = spreadsheet.sheets.map(_.properties.title).toSet
      val present  = headers.filter((sheet, _) => existing(sheet))
      val missing  = headers.filterNot((sheet, _) => existing(sheet))
      val ready =
        if present.isEmpty then
          sheets
            .addSheets(spreadsheetId, Tables.sheets)
            .flatMap(_ => withDefaults(sheets, spreadsheetId, today))
        else
          for {
            version <-
              if existing(Tables.settings.sheet) then
                sheets
                  .read(spreadsheetId, Table.range(Tables.settings.sheet, "A2:B"))
                  .map(Tables.settings.version)
              else Future.successful(0)
            _ = check(version)
            _ <-
              if missing.isEmpty then Future.unit
              else
                sheets
                  .addSheets(spreadsheetId, missing.map(_._1))
                  .flatMap(_ =>
                    sheets.writeAll(
                      spreadsheetId,
                      missing.map((sheet, sheetHeaders) =>
                        Table.range(sheet, "A1") -> List(sheetHeaders)
                      )
                    )
                  )
            _ <- Migrations
              .after(version)
              .foldLeft(Future.unit)((previous, migration) =>
                previous.flatMap(_ => migrate(sheets, spreadsheetId, migration))
              )
            _ <- withHeaders(sheets, spreadsheetId, present)
          } yield ()
      ready.map(_ => Database(sheets, spreadsheetId))
    }

  /** Rewrites the sheets of the migration, and the spreadsheet's version, in one request. */
  private def migrate(sheets: GoogleSheets, spreadsheetId: String, migration: Migration)(using
      ExecutionContext
  ): Future[Unit] = {
    dom.console.info(s"Migration ${migration.version}: ${migration.description}")
    sheets
      .readAll(
        spreadsheetId,
        Table.range(Tables.settings.sheet, "A:A") ::
          migration.sheets.map(sheet => Table.range(sheet, "A:Z"))
      )
      .flatMap { all =>
        val names  = all.head.map(_.headOption.map(_.trim))
        val before = migration.sheets.zip(all.tail).toMap
        val after  = migration.migrate(before)
        val versionRow = names.indexOf(Some(Tables.settings.versionName)) match {
          case -1 => names.size
          case index => index
        }
        sheets.writeAll(
          spreadsheetId,
          migration.sheets.map(sheet =>
            Table.range(sheet, "A1") -> covering(before(sheet), after.getOrElse(sheet, Nil))
          ) :+ (Table.range(Tables.settings.sheet, s"A${versionRow + 1}") ->
            List(Tables.settings.versionRow(migration.version)))
        )
      }
  }

  /** The rows `after`, with empty cells over what is left of the rows `before`. */
  private def covering(before: Rows, after: Rows): Rows = {
    val width = (before ++ after).map(_.size).maxOption.getOrElse(0)
    after.padTo(before.size, Nil).map(_.padTo(width, ""))
  }

  /** Checks that the sheets have the app's headers, and adds the columns they miss. */
  private def withHeaders(
      sheets: GoogleSheets,
      spreadsheetId: String,
      present: List[(String, List[String])]
  )(using ExecutionContext): Future[Unit] =
    sheets
      .readAll(spreadsheetId, present.map((sheet, _) => Table.range(sheet, "1:1")))
      .flatMap { firstRows =>
        val current = present.zip(firstRows.map(_.headOption.getOrElse(Nil).map(_.trim)))
        current.find((sheetHeaders, found) => !sheetHeaders._2.startsWith(found)) match {
          case Some(((sheet, _), _)) => Future.failed(NotOurSpreadsheet(sheet))
          case None =>
            val outdated = current.collect {
              case (sheetHeaders, found) if found.size < sheetHeaders._2.size => sheetHeaders
            }
            if outdated.isEmpty then Future.unit
            else
              sheets.writeAll(
                spreadsheetId,
                outdated
                  .map((sheet, sheetHeaders) => Table.range(sheet, "A1") -> List(sheetHeaders))
              )
        }
      }

  private def withDefaults(
      sheets: GoogleSheets,
      spreadsheetId: String,
      today: LocalDate
  ): Future[Unit] = {
    val family = Defaults.family(today)

    def rows[A](table: Table[A]): List[List[String]] = table.in(family).map(table.toRow)

    sheets.writeAll(
      spreadsheetId,
      (Table.range(Tables.settings.sheet, "A1") ->
        (Tables.settings.headers :: (Tables.settings.toRows(family.settings) :+
          Tables.settings.versionRow(Migrations.current)))) ::
        Tables.all.map(table => Table.range(table.sheet, "A1") -> (table.headers :: rows(table)))
    )
  }
}
