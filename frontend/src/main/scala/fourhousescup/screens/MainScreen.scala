package fourhousescup.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName, MessageStripDesign}
import com.raquo.laminar.api.L.*
import org.scalajs.dom

import fourhousescup.google.{GoogleAuth, GoogleSheets}
import fourhousescup.screens.dashboard.{DashboardScreen, RewardsScreen}
import fourhousescup.screens.settings.SettingsScreen
import fourhousescup.storage.{Database, FamilyStore}
import fourhousescup.{Clock, Route, Router}
import services.i18n.I18n

/** Opens the spreadsheet (see [[Database.open]]) and reads it, then shows the page of the URL; or
  * asks to load the page again, when the spreadsheet was migrated by a newer version of the app.
  */
object MainScreen {

  def apply(
      auth: GoogleAuth,
      sheets: GoogleSheets,
      spreadsheetId: String,
      changeSpreadsheet: Observer[Unit]
  )(using ExecutionContext): HtmlElement = {
    val i18n  = I18n.current
    val store = Var(Option.empty[FamilyStore])
    val error = Var(Option.empty[String])
    // (found when opening the spreadsheet, or later by the store)
    val outdated = Var(false)

    def load(): Unit = {
      error.set(None)
      Database
        .open(sheets, spreadsheetId, Clock.today())
        .flatMap(database => database.load().map(FamilyStore(database, _)))
        .onComplete {
          case Success(loaded) =>
            store.set(Some(loaded))
            // (a failure is shown by the next read, if it lasts)
            loaded.keepUp(Clock.today()): Unit
          // (loaded again once signed in, see Reconnect)
          case Failure(_: GoogleAuth.NotSignedIn) => ()
          case Failure(_: Database.OutdatedApp) => outdated.set(true)
          case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
        }
    }

    div(
      onMountCallback(_ => load()),
      auth.isSignedIn.changes.filter(identity) --> (_ => if store.now().isEmpty then load()),
      Reconnect(auth),
      child <-- store.signal.combineWith(error.signal, outdated.signal).map {
        case (_, _, true) => outdatedApp
        case (Some(store), _, _) =>
          div(
            store.outdated.changes.filter(identity) --> outdated.writer,
            child <-- Router.page.map {
              case Route.Home => DashboardScreen(store)
              case Route.Points => ParentArea(store)(PointsScreen(store))
              case Route.History => ParentArea(store)(HistoryScreen(store))
              case Route.Settings => SettingsScreen(store, changeSpreadsheet)
              case Route.Rewards(member) => RewardsScreen(store, member)
            }
          )
        case (None, Some(_), _) =>
          div(
            className := "content",
            ErrorStrip(error.signal),
            div(
              className := "row",
              Button(_.icon := IconName.refresh, i18n.retry, _.events.onClick --> (_ => load())),
              Button(
                _.design := ButtonDesign.Transparent,
                i18n.changeSpreadsheet,
                _.events.onClick.mapTo(()) --> changeSpreadsheet
              )
            )
          )
        case (None, None, _) =>
          div(className := "content", BusyIndicator(_.active := true, div(className := "loading")))
      }
    )
  }

  private def outdatedApp: HtmlElement = {
    val i18n = I18n.current
    div(
      className := "content",
      MessageStrip(
        _.design := MessageStripDesign.Critical,
        _.hideCloseButton := true,
        i18n.outdatedApp
      ),
      div(
        className := "row",
        Button(
          _.design := ButtonDesign.Emphasized,
          _.icon := IconName.refresh,
          i18n.reloadPage,
          _.events.onClick --> (_ => dom.window.location.reload())
        )
      )
    )
  }
}
