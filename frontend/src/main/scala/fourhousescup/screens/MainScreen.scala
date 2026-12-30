package fourhousescup.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.laminar.api.L.*

import fourhousescup.google.{GoogleAuth, GoogleSheets}
import fourhousescup.screens.dashboard.{DashboardScreen, RewardsScreen}
import fourhousescup.screens.settings.SettingsScreen
import fourhousescup.storage.{Database, FamilyStore}
import fourhousescup.{Clock, Route, Router}
import services.i18n.I18n

/** Opens the spreadsheet (see [[Database.open]]) and reads it, then shows the page of the URL. */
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
          case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
        }
    }

    div(
      onMountCallback(_ => load()),
      auth.isSignedIn.changes.filter(identity) --> (_ => if store.now().isEmpty then load()),
      Reconnect(auth),
      child <-- store.signal.combineWith(error.signal).map {
        case (Some(store), _) =>
          div(
            child <-- Router.page.map {
              case Route.Home => DashboardScreen(store)
              case Route.Points => ParentArea(store)(PointsScreen(store))
              case Route.History => ParentArea(store)(HistoryScreen(store))
              case Route.Settings => SettingsScreen(store, changeSpreadsheet)
              case Route.Rewards(member) => RewardsScreen(store, member)
            }
          )
        case (None, Some(_)) =>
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
        case (None, None) =>
          div(className := "content", BusyIndicator(_.active := true, div(className := "loading")))
      }
    )
  }
}
