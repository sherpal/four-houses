package fourhousescup.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.laminar.api.L.*

import fourhousescup.Clock
import fourhousescup.google.GoogleAuth
import fourhousescup.storage.FamilyStore
import models.sheets.Tables
import models.{History, Operation}
import services.i18n.I18n

/** At the bottom of the screen (over the tiles, that must not move), the points just given, with a
  * button to cancel them (when given by mistake). It goes away by itself after a while.
  */
object UndoBar {

  /** The operations just made, described by `text`. */
  final case class Given(text: String, operations: List[Operation], undone: Boolean = false)

  private val shownFor = 15000

  def apply(store: FamilyStore, lastGiven: Var[Option[Given]])(using
      ExecutionContext
  ): HtmlElement = {
    val i18n  = I18n.current
    val busy  = Var(false)
    val error = Var(Option.empty[String])

    def undo(done: Given): Unit = store.parentNow().filter(_ => !busy.now()).foreach { parent =>
      busy.set(true)
      error.set(None)
      val at = Clock.now()
      store
        .saveAll(Tables.operations, done.operations.map(History.cancel(_, parent.id, at)))
        .onComplete { result =>
          busy.set(false)
          result match {
            case Success(_) => lastGiven.update(_.map(_.copy(undone = true)))
            case Failure(_: GoogleAuth.NotSignedIn) => lastGiven.set(None)
            case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
          }
        }
    }

    div(
      className := "undo-bar",
      lastGiven.signal.changes.collect { case Some(done) => done }.delay(shownFor) --> (done =>
        lastGiven.update(current => if current.contains(done) then None else current)
      ),
      lastGiven.signal.changes --> (_ => error.set(None)),
      child.maybe <-- lastGiven.signal.map(_.map { done =>
        div(
          className := "undo-content",
          span(
            className := "grow",
            if done.undone then i18n.undone(done.text) else done.text,
            child.maybe <-- error.signal.map(_.map(error => div(className := "loss", error)))
          ),
          Option.unless(done.undone)(
            Button(
              _.design := ButtonDesign.Transparent,
              _.icon := IconName.undo,
              _.disabled <-- busy.signal,
              i18n.cancel,
              _.events.onClick --> (_ => undo(done))
            )
          ),
          Button(
            _.design := ButtonDesign.Transparent,
            _.icon := IconName.decline,
            _.tooltip := i18n.close,
            _.events.onClick --> (_ => lastGiven.set(None))
          )
        )
      })
    )
  }
}
