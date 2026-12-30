package fourhousescup.storage

import scala.concurrent.duration.*
import scala.concurrent.{ExecutionContext, Future}
import scala.scalajs.js
import scala.scalajs.js.JSConverters.*
import scala.scalajs.js.typedarray.{ArrayBuffer, Int8Array, Uint8Array}

import com.raquo.laminar.api.L.*
import org.scalajs.dom

import models.Settings

/** The lock of the parents' screens, on this device. They are open while the family has no parental
  * PIN, or for a while after it was typed, or always on the devices of the parents (the ones they
  * trusted when typing it, until the PIN changes).
  *
  * It keeps the children away, but it is not a security: the spreadsheet is protected by the Google
  * account.
  */
final class ParentLock(spreadsheetId: String)(using ExecutionContext) {
  import ParentLock.*

  /** The hash of the PIN typed on this device, when it was trusted. */
  private val trusted = Var(LocalStorage.read[String](trustedKey))

  private val unlocked = Var(false)

  private var relock = Option.empty[js.timers.SetTimeoutHandle]

  def isLocked(settings: Signal[Settings]): Signal[Boolean] =
    settings
      .combineWith(trusted.signal, unlocked.signal)
      .map((settings, trusted, unlocked) =>
        settings.pinHash.exists(pin => !unlocked && !trusted.contains(pin))
      )
      .distinct

  /** The hash of the PIN, as kept in [[Settings.pinHash]]. */
  def hash(pin: String): Future[String] = ParentLock.hash(s"$spreadsheetId:$pin")

  /** Opens the lock if `pin` is the right one (for good on this device if it is `trusted`). */
  def unlock(pin: String, settings: Settings, trustDevice: Boolean): Future[Boolean] =
    hash(pin).map { hash =>
      val right = settings.pinHash.contains(hash)
      if right then {
        opened()
        if trustDevice then {
          LocalStorage.write(trustedKey, hash)
          trusted.set(Some(hash))
        }
      }
      right
    }

  /** Opens the lock for a while (e.g. after the PIN was set on this device). */
  def opened(): Unit = {
    relock.foreach(js.timers.clearTimeout)
    relock = Some(js.timers.setTimeout(openFor)(unlocked.set(false)))
    unlocked.set(true)
  }

  def lock(): Unit = {
    relock.foreach(js.timers.clearTimeout)
    relock = None
    LocalStorage.remove(trustedKey)
    trusted.set(None)
    unlocked.set(false)
  }
}

object ParentLock {

  private val trustedKey = "trusted-pin"

  private val openFor = 15.minutes

  /** SHA-256, in hexadecimal. */
  private def hash(text: String)(using ExecutionContext): Future[String] = {
    val bytes = new Int8Array(text.getBytes("UTF-8").toJSArray)
    dom.crypto.subtle
      .digest(dom.HashAlgorithm.`SHA-256`, bytes)
      .toFuture
      .map(digest =>
        new Uint8Array(digest.asInstanceOf[ArrayBuffer]).toList.map(byte => f"$byte%02x").mkString
      )
  }
}
