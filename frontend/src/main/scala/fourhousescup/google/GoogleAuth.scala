package fourhousescup.google

import scala.concurrent.{Future, Promise}
import scala.scalajs.js
import scala.util.Try

import com.raquo.laminar.api.L.{Signal, Var}
import io.circe.Codec
import org.scalajs.dom

import fourhousescup.storage.LocalStorage
import services.i18n.I18n

/** Signing in with Google, to use the Google Sheets API as the user, in the browser: Google
  * Identity Services' token model ([[GoogleIdentity]]), with the "Web application" OAuth client
  * `clientId` (see the README).
  *
  * [[signIn]] opens Google's page in a popup, which gives an access token, valid an hour. There is
  * no refresh token in the browser: once the token expired, the user signs in again (Google then
  * only asks to choose the account, the consent is remembered). The token is kept in the local
  * storage until then, for the reloads of the page.
  */
final class GoogleAuth(clientId: String) {
  import GoogleAuth.*

  private val token: Var[Option[AccessToken]] =
    Var(LocalStorage.read[AccessToken](tokenKey).filter(_.isValid))

  /** Whether we have an access token (Google may still refuse it, see [[accessTokenRefused]]). */
  val isSignedIn: Signal[Boolean] = token.signal.map(_.isDefined).distinct

  /** The sign-in waiting for Google's popup, if any. */
  private var pending: Option[Promise[Unit]] = None

  /** (Once Google's script is loaded.) */
  private lazy val tokenClient: TokenClient =
    GoogleOAuth2.initTokenClient(new TokenClientConfig {
      val client_id      = clientId
      val scope          = GoogleAuth.scope
      val callback       = (response: TokenResponse) => received(response)
      val error_callback = (error: TokenClientError) => failPending(error.`type`)
    })

  /** A valid access token (for the `authorization: Bearer` header). Fails with [[NotSignedIn]]
    * without one (then [[isSignedIn]] is false).
    */
  def accessToken(): Future[String] =
    token.now().filter(_.isValid) match {
      case Some(valid) => Future.successful(valid.token)
      case None =>
        signOut()
        Future.failed(NotSignedIn())
    }

  /** Google refused the access token (revoked, or expired earlier than said): the user signs in
    * again.
    */
  def accessTokenRefused(): Unit = signOut()

  /** Forgets the access token (Google still knows that the user consented). */
  def signOut(): Unit = {
    LocalStorage.remove(tokenKey)
    token.set(None)
  }

  /** Opens Google's page in a popup, and waits for the user to sign in there: to call from a
    * click's handler, once [[GoogleIdentity.loaded]]. A sign-in that still waits is cancelled (it
    * fails with [[SignInCancelled]]), and so is this one if the user closes the popup.
    */
  def signIn(): Future[Unit] = {
    pending.foreach(_.tryFailure(SignInCancelled()))
    val promise = Promise[Unit]()
    pending = Some(promise)
    Try(tokenClient.requestAccessToken(new RequestAccessTokenOptions {
      override val prompt = ""
    })).failed.foreach(error => failPending(error.getMessage))
    promise.future
  }

  private def received(response: TokenResponse): Unit =
    (response.error.toOption, response.access_token.toOption) match {
      case (None, Some(accessToken)) if GoogleOAuth2.hasGrantedAllScopes(response, scope) =>
        val expiresIn = response.expires_in.toOption.flatMap(_.toString.toDoubleOption)
        // a minute early, not to send a token that expires on its way
        val valid = AccessToken(
          accessToken,
          js.Date.now() + (expiresIn.getOrElse(3600.0) - 60) * 1000
        )
        LocalStorage.write(tokenKey, valid)
        token.set(Some(valid))
        pending.foreach(_.trySuccess(()))
        pending = None
      case (None, Some(_)) =>
        pending.foreach(_.tryFailure(SignInFailed(I18n.current.spreadsheetsAccessRefused)))
        pending = None
      case (error, _) =>
        failPending(
          error.getOrElse("no token") + response.error_description.toOption.fold("")(d => s" ($d)")
        )
    }

  private def failPending(reason: String): Unit = {
    pending.foreach(
      _.tryFailure(if reason == "popup_closed" then SignInCancelled() else SignInFailed(reason))
    )
    pending = None
  }
}

object GoogleAuth {

  /** Reading and writing the spreadsheets of the user. */
  val scope = "https://www.googleapis.com/auth/spreadsheets"

  private val tokenKey = "google-token"

  /** The OAuth client's id, in the page (from VITE_GOOGLE_CLIENT_ID, see frontend/.env). */
  def clientIdOfPage: Option[String] =
    Option(dom.document.querySelector("meta[name=google-client-id]"))
      .map(_.getAttribute("content").trim)
      // (Vite leaves `%VITE_GOOGLE_CLIENT_ID%` when it is not defined)
      .filter(id => id.nonEmpty && !id.startsWith("%"))

  /** No access token, or Google refused it: the user must [[GoogleAuth.signIn]]. */
  final class NotSignedIn extends Exception(I18n.current.notSignedInWithGoogle)

  final class SignInFailed(reason: String)
      extends Exception(I18n.current.googleSignInFailed(reason))

  /** Another sign-in started, or the user closed Google's popup. */
  final class SignInCancelled extends Exception("Sign-in cancelled")

  /** An access token, and until when (`js.Date.now()`) to use it. */
  private final case class AccessToken(token: String, validUntil: Double) derives Codec {
    def isValid: Boolean = validUntil > js.Date.now()
  }
}
