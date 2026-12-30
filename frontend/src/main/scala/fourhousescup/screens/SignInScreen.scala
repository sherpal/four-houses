package fourhousescup.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.laminar.api.L.*

import fourhousescup.google.{GoogleAuth, GoogleIdentity}
import services.i18n.I18n

/** A button to sign in with Google, once Google's script is loaded. Once signed in, the [[App]]
  * goes on by itself (with [[GoogleAuth.isSignedIn]]).
  */
object SignInScreen {

  def apply(auth: GoogleAuth)(using ExecutionContext): HtmlElement = {
    val i18n  = I18n.current
    val error = Var(Option.empty[String])

    val loaded = Signal.fromFuture(GoogleIdentity.loaded.transform(Success(_)))

    Card(
      _.slots.header := Card.header(_.titleText := i18n.appTitle),
      div(
        className := "card-content",
        Text(i18n.signInExplanation),
        ErrorStrip(
          error.signal.combineWith(loaded).map {
            case (_, Some(Failure(failure))) => Some(i18n.googleSignInFailed(failure.getMessage))
            case (message, _) => message
          }
        ),
        div(
          className := "row",
          Button(
            _.design := ButtonDesign.Emphasized,
            _.icon := IconName.log,
            _.disabled <-- loaded.map(!_.exists(_.isSuccess)),
            i18n.signInWithGoogle,
            // (in the click's handler: the browsers block the popups opened later)
            _.events.onClick --> { _ =>
              error.set(None)
              auth.signIn().failed.foreach {
                case _: GoogleAuth.SignInCancelled => ()
                case failure => error.set(Some(failure.getMessage))
              }
            }
          )
        )
      )
    )
  }
}
