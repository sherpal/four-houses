package models

/** The points of a house: a row of the sheet of the houses (`Maison`, `Points`, after a header),
  * `row` being its index among the rows after the header (rows can be added by hand, also empty
  * ones).
  */
final case class HousePoints(row: Int, house: String, points: Int)

object HousePoints {

  /** The houses of the rows of the sheet, without its header (rows without a house name are
    * skipped; points that are not a whole number count as 0).
    */
  def fromRows(rows: List[List[String]]): List[HousePoints] =
    rows.zipWithIndex.collect {
      case (house :: rest, row) if house.trim.nonEmpty =>
        HousePoints(row, house.trim, rest.headOption.flatMap(_.trim.toIntOption).getOrElse(0))
    }

  /** The rows of houses without points yet. */
  def initialRows(houses: List[String]): List[List[String]] = houses.map(List(_, "0"))
}
