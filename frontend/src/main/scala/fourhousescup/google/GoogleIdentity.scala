package fourhousescup.google

import scala.concurrent.{Future, Promise}
import scala.scalajs.js
import scala.scalajs.js.annotation.JSGlobal

import org.scalajs.dom

/** Google Identity Services, for the token model of OAuth 2.0 in the browser
  * (https://developers.google.com/identity/oauth2/web/guides/use-token-model): its script, loaded
  * by [[GoogleIdentity.loaded]], defines `google.accounts.oauth2` ([[GoogleOAuth2]]).
  */
object GoogleIdentity {

  private val scriptUrl = "https://accounts.google.com/gsi/client"

  /** Adds Google's script to the page (once), and completes once it ran. */
  lazy val loaded: Future[Unit] = {
    val promise = Promise[Unit]()
    val script  = dom.document.createElement("script").asInstanceOf[dom.HTMLScriptElement]
    script.src = scriptUrl
    script.async = true
    script.onload = _ => promise.trySuccess(()): Unit
    script.addEventListener(
      "error",
      (_: dom.Event) => promise.tryFailure(Exception(s"cannot load $scriptUrl")): Unit
    )
    dom.document.head.appendChild(script)
    promise.future
  }
}

/** `google.accounts.oauth2`, once [[GoogleIdentity.loaded]]. */
@js.native
@JSGlobal("google.accounts.oauth2")
object GoogleOAuth2 extends js.Object {
  def initTokenClient(config: TokenClientConfig): TokenClient = js.native

  /** Whether the user granted this scope (they can uncheck it on the consent page). */
  def hasGrantedAllScopes(response: TokenResponse, scope: String): Boolean = js.native
}

trait TokenClientConfig extends js.Object {
  val client_id: String

  /** Separated by spaces. */
  val scope: String

  /** With the token, or with the error that Google's page ended with (e.g. access_denied). */
  val callback: js.Function1[TokenResponse, Unit]

  /** When Google's page did not end: it could not open (a popup blocker), or the user closed it. */
  val error_callback: js.Function1[TokenClientError, Unit]
}

@js.native
trait TokenClient extends js.Object {

  /** Opens Google's page in a popup: to call from a click's handler (the browsers block the
    * others).
    */
  def requestAccessToken(overrides: RequestAccessTokenOptions): Unit = js.native
}

trait RequestAccessTokenOptions extends js.Object {

  /** "" asks for the consent only the first time (the default asks to choose the account). */
  val prompt: js.UndefOr[String] = js.undefined
}

@js.native
trait TokenResponse extends js.Object {
  val access_token: js.UndefOr[String] = js.native

  /** In seconds (a number, or a string of it). */
  val expires_in: js.UndefOr[js.Any] = js.native

  val error: js.UndefOr[String]             = js.native
  val error_description: js.UndefOr[String] = js.native
}

@js.native
trait TokenClientError extends js.Object {

  /** "popup_failed_to_open", "popup_closed" or "unknown" */
  val `type`: String = js.native
}
