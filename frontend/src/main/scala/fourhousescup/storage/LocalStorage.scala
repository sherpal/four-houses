package fourhousescup.storage

import scala.util.Try

import io.circe.{Decoder, Encoder}
import io.circe.parser.decode
import io.circe.syntax.*
import org.scalajs.dom

/** JSON values in the browser's local storage (of this origin), under keys prefixed with the app's
  * name. The browser may refuse it (e.g. in a private window): then nothing is kept.
  */
object LocalStorage {

  private def storageKey(key: String): String = s"four-houses-cup/$key"

  /** None when there is nothing (or something unreadable) under this key. */
  def read[A: Decoder](key: String): Option[A] =
    Try(Option(dom.window.localStorage.getItem(storageKey(key)))).toOption.flatten
      .flatMap(decode[A](_).toOption)

  def write[A: Encoder](key: String, value: A): Unit =
    Try(dom.window.localStorage.setItem(storageKey(key), value.asJson.noSpaces)): Unit

  def remove(key: String): Unit = Try(dom.window.localStorage.removeItem(storageKey(key))): Unit
}
