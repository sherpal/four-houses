package fourhousescup.http

/** A header of an HTTP request. Its name is in lower case (HTTP's names are case-insensitive), so
  * that a request has one header of each name.
  */
final case class Header private (name: String, value: String)

object Header {
  def apply(name: String, value: String): Header = new Header(name.toLowerCase, value)

  def authorization(value: String): Header = Header("authorization", value)

  /** `authorization: Bearer <token>`, e.g. with an OAuth access token. */
  def bearer(token: String): Header = authorization(s"Bearer $token")

  def contentType(mediaType: String): Header = Header("content-type", mediaType)

  val json: Header = contentType("application/json")
}
