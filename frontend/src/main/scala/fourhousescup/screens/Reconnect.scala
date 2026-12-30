package fourhousescup.screens

import scala.concurrent.ExecutionContext

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName, MessageStripDesign}
import com.raquo.laminar.api.L.*

import fourhousescup.google.GoogleAuth
import services.i18n.I18n

/** Once the access token expired (after an hour), the pages stay with what they read: this says so,
  * with a button to sign in again (in a tap: Google remembers the consent).
  */
object Reconnect {

  def apply(auth: GoogleAuth)(using ExecutionContext): HtmlElement = {
    val i18n  = I18n.current
    val error = Var(Option.empty[String])

    div(
      child.maybe <-- auth.isSignedIn.map(
        Option.unless(_)(
          div(
            className := "reconnect",
            MessageStrip(
              _.design := MessageStripDesign.Critical,
              _.hideCloseButton := true,
              i18n.signInExpired
            ),
            Button(
              _.design := ButtonDesign.Emphasized,
              _.icon := IconName.log,
              i18n.reconnect,
              // (in the click's handler: the browsers block the popups opened later)
              _.events.onClick --> { _ =>
                error.set(None)
                auth.signIn().failed.foreach {
                  case _: GoogleAuth.SignInCancelled => ()
                  case failure => error.set(Some(failure.getMessage))
                }
              }
            ),
            ErrorStrip(error.signal)
          )
        )
      )
    )
  }
}
