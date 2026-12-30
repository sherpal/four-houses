package models.sheets

import models.Family

/** A sheet of the spreadsheet holding elements of type A: a header row, then a row per element, its
  * id in the first column. The elements are never deleted (they are deactivated instead), so that
  * the operations can still refer to them.
  */
trait Table[A] {

  /** The name of the sheet (its tab). */
  def sheet: String

  def headers: List[String]

  def id(element: A): String

  def toRow(element: A): List[String]

  /** None for a row that is not an element (empty, or without what is needed). */
  def fromRow(cells: Cells): Option[A]

  /** The elements of the table, in the family. */
  def in(family: Family): List[A]

  def replace(family: Family, elements: List[A]): Family

  final def read(rows: List[List[String]]): List[A] = rows.flatMap(row => fromRow(Cells(row)))

  /** The family with this element instead of the one with its id (or added at the end). */
  final def upsert(family: Family, element: A): Family = {
    val elements = in(family)
    replace(
      family,
      if elements.exists(id(_) == id(element)) then
        elements.map(other => if id(other) == id(element) then element else other)
      else elements :+ element
    )
  }

  /** The letter of the last column (there are less than 26). */
  final def lastColumn: Char = ('A' + headers.size - 1).toChar
}

object Table {

  /** A range of cells of a sheet in A1 notation, e.g. `'Maisons'!A2:H`. */
  def range(sheet: String, cells: String): String = s"'$sheet'!$cells"
}
