package fourhousescup

import scala.concurrent.ExecutionContext

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{IconName, MessageStripDesign}
import com.raquo.laminar.api.L.*

import fourhousescup.google.{GoogleAuth, GoogleSheets}
import fourhousescup.screens.{MainScreen, SignInScreen, SpreadsheetScreen}
import fourhousescup.storage.{Database, LocalStorage}
import services.i18n.I18n

/** The app: the sign-in with Google, then the choice of the spreadsheet (kept in the local
  * storage), then the family's pages (see [[MainScreen]]).
  */
object App {

  private def i18n: I18n = I18n.current

  def apply()(using ExecutionContext): HtmlElement =
    GoogleAuth.clientIdOfPage match {
      case None =>
        page()(
          div(
            className := "content",
            MessageStrip(
              _.design := MessageStripDesign.Negative,
              _.hideCloseButton := true,
              i18n.googleClientMissing
            )
          )
        )
      case Some(clientId) => signedIn(GoogleAuth(clientId))
    }

  private def signedIn(auth: GoogleAuth)(using ExecutionContext): HtmlElement = {
    val sheets        = GoogleSheets(auth)
    val spreadsheetId = Var(LocalStorage.read[String](Database.spreadsheetKey))

    /** Whether the family's pages were shown, and the user did not sign out: they stay when the
      * access token expires (e.g. the dashboard, on the tablet of the family), with a button to
      * sign in again (see [[MainScreen]]).
      */
    val started = Var(false)

    val screen: Signal[Screen] =
      auth.isSignedIn
        .combineWith(spreadsheetId.signal, started.signal)
        .map {
          case (_, Some(id), true) => Screen.Main(id)
          case (false, _, _) => Screen.SignIn
          case (true, None, _) => Screen.Spreadsheet
          case (true, Some(id), _) => Screen.Main(id)
        }
        .distinct

    page(
      children <-- screen.map {
        case Screen.SignIn => Nil
        case screen =>
          Option
            .when(screen.isInstanceOf[Screen.Main])(
              List(
                ShellBar.item(
                  _.icon := IconName.home,
                  _.text := i18n.home,
                  _.events.onClick --> (_ => Router.go(Route.Home))
                ),
                ShellBar.item(
                  _.icon := IconName.present,
                  _.text := i18n.rewardsTab,
                  _.events.onClick --> (_ => Router.go(Route.Rewards(None)))
                ),
                ShellBar.item(
                  _.icon := IconName.`add-favorite`,
                  _.text := i18n.givePoints,
                  _.events.onClick --> (_ => Router.go(Route.Points))
                ),
                ShellBar.item(
                  _.icon := IconName.history,
                  _.text := i18n.history,
                  _.events.onClick --> (_ => Router.go(Route.History))
                ),
                ShellBar.item(
                  _.icon := IconName.settings,
                  _.text := i18n.settings,
                  _.events.onClick --> (_ => Router.go(Route.Settings))
                )
              )
            )
            .toList
            .flatten :+
            ShellBar.item(
              _.icon := IconName.log,
              _.text := i18n.signOut,
              _.events.onClick --> { _ =>
                started.set(false)
                auth.signOut()
              }
            )
      },
      screen.changes --> {
        case Screen.Main(_) => started.set(true)
        case _ => ()
      },
      spreadsheetId.signal.changes --> {
        case Some(id) => LocalStorage.write(Database.spreadsheetKey, id)
        case None => LocalStorage.remove(Database.spreadsheetKey)
      }
    )(
      child <-- screen.map {
        case Screen.SignIn => div(className := "content", SignInScreen(auth))
        case Screen.Spreadsheet =>
          div(
            className := "content",
            SpreadsheetScreen(sheets, spreadsheetId.writer.contramap(Some(_)))
          )
        case Screen.Main(id) =>
          MainScreen(auth, sheets, id, spreadsheetId.writer.contramap(_ => None))
      }
    )
  }

  private enum Screen {
    case SignIn, Spreadsheet
    case Main(spreadsheetId: String)
  }

  /** Under the bar of the app (with the `barItems`). */
  private def page(barItems: Modifier[HtmlElement]*)(content: Modifier[HtmlElement]*): HtmlElement =
    div(ShellBar(_.primaryTitle := i18n.appTitle, _ => barItems), content)
}
