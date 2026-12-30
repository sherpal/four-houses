package fourhousescup.storage

import scala.concurrent.{ExecutionContext, Future}

import com.raquo.laminar.api.L.*

import models.sheets.Table
import models.{Family, Settings}

/** The family, as read from the spreadsheet, and kept up to date with what the app writes there. */
final class FamilyStore(val database: Database, initial: Family)(using ExecutionContext) {

  private val current = Var(initial)

  val family: Signal[Family] = current.signal

  val lock: ParentLock = ParentLock(database.spreadsheetId)

  def now(): Family = current.now()

  /** Writes the element (see [[Database.save]]), then shows it. */
  def save[A](table: Table[A], element: A): Future[Unit] =
    database.save(table, element).map(_ => current.update(table.upsert(_, element)))

  def saveSettings(settings: Settings): Future[Unit] =
    database.saveSettings(settings).map(_ => current.update(_.copy(settings = settings)))

  /** Reads the spreadsheet again (e.g. after the parents edited it, or another device wrote). */
  def reload(): Future[Unit] = database.load().map(current.set)
}
