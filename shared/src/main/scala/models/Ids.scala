package models

import scala.util.Random

/** The ids of the rows of the spreadsheet. */
object Ids {

  private val accents = Map(
    'à' -> "a",
    'â' -> "a",
    'ä' -> "a",
    'é' -> "e",
    'è' -> "e",
    'ê' -> "e",
    'ë' -> "e",
    'î' -> "i",
    'ï' -> "i",
    'ô' -> "o",
    'ö' -> "o",
    'ù' -> "u",
    'û' -> "u",
    'ü' -> "u",
    'ÿ' -> "y",
    'ç' -> "c",
    'œ' -> "oe",
    'æ' -> "ae"
  )

  /** "Ézéchiel" -> "ezechiel", "Singe gris" -> "singe-gris" (or "x" when nothing is left). */
  def slug(name: String): String =
    name.toLowerCase
      .flatMap(char => accents.getOrElse(char, char.toString))
      .map(char =>
        if (char >= 'a' && char <= 'z') || (char >= '0' && char <= '9') then char else '-'
      )
      .split("-")
      .filter(_.nonEmpty)
      .mkString("-")
      .take(30)
      .stripSuffix("-") match {
      case "" => "x"
      case slug => slug
    }

  /** A readable id for something named `name`, that is not `taken` ("lexir", or "lexir-2"...). */
  def readable(name: String, taken: Set[String]): String = {
    val base = slug(name)
    Iterator.from(1).map(n => if n == 1 then base else s"$base-$n").find(!taken(_)).get
  }

  /** A random id, for the operations (made on several devices, without reading the others'). */
  def random(): String = Random.alphanumeric.take(12).mkString
}
