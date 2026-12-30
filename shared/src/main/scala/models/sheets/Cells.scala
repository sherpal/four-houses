package models.sheets

import java.time.{LocalDate, LocalDateTime}

import scala.util.Try

/** The cells of a row of the spreadsheet, as Google gives them (strings, the empty ones at the end
  * left out), read leniently: a row edited by hand by the parents is read as best as possible.
  */
final case class Cells(values: List[String]) {
  private val cells = values.toVector

  def string(index: Int): String = cells.lift(index).fold("")(_.trim)

  def optional(index: Int): Option[String] = Some(string(index)).filter(_.nonEmpty)

  def int(index: Int): Option[Int] = string(index).toIntOption

  /** "oui" or "non" (or what Google shows for a boolean), else `default`. */
  def boolean(index: Int, default: Boolean): Boolean = string(index).toLowerCase match {
    case "oui" | "vrai" | "true" => true
    case "non" | "faux" | "false" => false
    case _ => default
  }

  def date(index: Int): Option[LocalDate] = Try(LocalDate.parse(string(index))).toOption

  def dateTime(index: Int): Option[LocalDateTime] =
    Try(LocalDateTime.parse(string(index))).toOption

  /** Ids separated by commas. */
  def ids(index: Int): List[String] = string(index).split(",").map(_.trim).filter(_.nonEmpty).toList
}

/** How the values are written in the cells (read back by [[Cells]]). */
object Cells {

  def boolean(value: Boolean): String = if value then "oui" else "non"

  def date(value: LocalDate): String = value.toString

  /** To the second (`LocalDateTime.toString` leaves out zero seconds). */
  def dateTime(value: LocalDateTime): String = value.withNano(0).toString match {
    case withoutSeconds if withoutSeconds.length == 16 => s"$withoutSeconds:00"
    case full => full
  }

  def ids(values: List[String]): String = values.mkString(", ")
}
