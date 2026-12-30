package fourhousescup.http

import scala.concurrent.{ExecutionContext, Future}

import io.circe.{Decoder, Encoder}
import io.circe.parser.decode
import org.scalajs.dom

/** A request that failed: `status` is 0 when there was no answer (then `message` says why),
  * otherwise it is the status of the answer (not 2xx), whose body is `body`.
  */
final class HttpError(message: String, val status: Int = 0, val body: String = "")
    extends Exception(message)

/** JSON over HTTPS, with the browser's `fetch`.
  *
  * A request goes to a [[Url]] after `baseUrl` (made with url-dsl), with its headers (e.g.
  * [[Header.bearer]]). The answers with a 2xx status are successes, the others fail with an
  * [[HttpError]].
  */
final class HttpClient(baseUrl: String)(using ExecutionContext) {
  import HttpClient.*

  /** The full URL of a request. */
  def fullUrl(url: Url): String =
    if url.encoded.isEmpty || url.encoded.startsWith("?") then baseUrl + url.encoded
    else s"$baseUrl/${url.encoded}"

  /** The body of the answer to this request. */
  def request(
      method: String,
      url: Url,
      body: Option[String] = None,
      headers: Seq[Header] = Nil
  ): Future[String] = {
    val requestHeaders = new dom.Headers()
    // (the later ones replace the earlier ones of the same name)
    headers.foreach(header => requestHeaders.set(header.name, header.value))
    val init = new dom.RequestInit {}
    init.method = method.asInstanceOf[dom.HttpMethod]
    init.headers = requestHeaders
    body.foreach(body => init.body = body)

    dom
      .fetch(fullUrl(url), init)
      .toFuture
      .recoverWith { case error =>
        Future.failed(HttpError(s"$method $url failed: ${error.getMessage}"))
      }
      .flatMap { response =>
        response.text().toFuture.flatMap { text =>
          if response.ok then Future.successful(text)
          else
            Future.failed(
              HttpError(s"$method $url: HTTP ${response.status} $text", response.status, text)
            )
        }
      }
  }

  def get[B: Decoder](url: Url, headers: Seq[Header] = Nil): Future[B] =
    request("GET", url, headers = headers).flatMap(decoded[B])

  /** A request with a JSON body (e.g. POST, PUT or PATCH), and a JSON answer. */
  def send[A: Encoder, B: Decoder](
      method: String,
      url: Url,
      data: A,
      headers: Seq[Header] = Nil
  ): Future[B] =
    request(method, url, Some(Encoder[A].apply(data).noSpaces), Header.json +: headers)
      .flatMap(decoded[B])
}

object HttpClient {

  private def decoded[B: Decoder](body: String): Future[B] =
    Future.fromTry(
      decode[B](body).left.map(e => HttpError(s"Cannot decode $body: ${e.getMessage}")).toTry
    )
}
