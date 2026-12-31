package fourhousescup.storage

import java.time.LocalDate

import scala.concurrent.{ExecutionContext, Future}
import scala.util.Failure

import com.raquo.laminar.api.L.*

import fourhousescup.Clock
import models.sheets.{Table, Tables}
import models.{Family, Member, Profile, RewardPaths, Seasons, Settings}

/** The family, as read from the spreadsheet, and kept up to date with what the app writes there. */
final class FamilyStore(val database: Database, initial: Family)(using ExecutionContext) {

  private val current = Var(initial)

  val family: Signal[Family] = current.signal

  private val outdatedVar = Var(false)

  /** The spreadsheet was migrated by a newer version of the app (see [[Database.OutdatedApp]]): no
    * more reads or writes, the page must be loaded again.
    */
  val outdated: Signal[Boolean] = outdatedVar.signal

  private def guarded[A](task: Future[A]): Future[A] =
    task.andThen { case Failure(_: Database.OutdatedApp) => outdatedVar.set(true) }

  val lock: ParentLock = ParentLock(database.spreadsheetId)

  /** The id of the parent using this device (asked once, see [[parent]]). */
  private val parentId = Var(LocalStorage.read[String](FamilyStore.parentKey))

  def now(): Family = current.now()

  /** The parent using this device, who gives the points: an active member with the parent profile.
    */
  val parent: Signal[Option[Member]] =
    family
      .combineWith(parentId.signal)
      .map((family, id) => id.flatMap(FamilyStore.parent(family, _)))

  def parentNow(): Option[Member] = parentId.now().flatMap(FamilyStore.parent(now(), _))

  /** Remembers (or forgets, with None) the parent using this device. */
  def chooseParent(member: Option[String]): Unit = {
    member match {
      case Some(id) => LocalStorage.write(FamilyStore.parentKey, id)
      case None => LocalStorage.remove(FamilyStore.parentKey)
    }
    parentId.set(member)
  }

  /** Writes the element (see [[Database.save]]), then shows it. */
  def save[A](table: Table[A], element: A): Future[Unit] =
    guarded(database.save(table, element)).map(_ => current.update(table.upsert(_, element)))

  /** Writes the elements (see [[Database.saveAll]]), then shows them. */
  def saveAll[A](table: Table[A], elements: List[A]): Future[Unit] =
    guarded(database.saveAll(table, elements))
      .map(_ => current.update(family => elements.foldLeft(family)(table.upsert)))

  /** Writes new elements (see [[Database.append]]), then shows them. */
  def add[A](table: Table[A], elements: List[A]): Future[Unit] =
    guarded(database.append(table, elements))
      .map(_ => current.update(family => elements.foldLeft(family)(table.upsert)))

  def saveSettings(settings: Settings): Future[Unit] =
    guarded(database.saveSettings(settings)).map(_ => current.update(_.copy(settings = settings)))

  /** Reads the spreadsheet again (e.g. after the parents edited it, or another device wrote), then
    * keeps it up to date (see [[keepUp]]).
    */
  def reload(): Future[Unit] =
    guarded(database.load()).map(current.set).flatMap(_ => keepUp(Clock.today()))

  /** Closes the seasons that ended and starts the next one (see [[Seasons]]), then records the
    * rewards reached (see [[RewardPaths]]): any device does it, the first one to read the
    * spreadsheet once it is needed.
    */
  def keepUp(today: LocalDate): Future[Unit] = {
    val family = now()
    val changed = Seasons.toClose(family, today).map(Seasons.close(family, _, today)) ++
      Seasons.next(family, today)
    for {
      _ <- if changed.isEmpty then Future.unit else saveAll(Tables.seasons, changed)
      unlocks = RewardPaths.toRecord(now(), today)
      _ <- if unlocks.isEmpty then Future.unit else saveAll(Tables.unlocks, unlocks)
    } yield ()
  }
}

object FamilyStore {

  private val parentKey = "parent"

  /** The parents of the family (who can give points). */
  def parents(family: Family): List[Member] =
    family.members.filter(member => member.active && member.profile == Profile.Parent)

  private def parent(family: Family, id: String): Option[Member] = parents(family).find(_.id == id)
}
