package models.sheets

/** A change of the spreadsheet's format, bringing it to `version`: it rewrites the rows of its
  * `sheets` (headers included). It leaves a sheet already in the new format as it is: two devices
  * may run it at once, and a sheet added since (by the app) has the new format.
  */
final case class Migration(
    version: Int,
    description: String,
    sheets: List[String],
    migrate: Map[String, List[List[String]]] => Map[String, List[List[String]]]
)

/** The changes of the spreadsheet's format, in order. The spreadsheet keeps its version (see
  * [[Tables.settings]]): when the app opens one of an older version, it runs the migrations it
  * misses first; one of a newer version was migrated by a newer app (this one is outdated: it must
  * not write there).
  */
object Migrations {

  val all: List[Migration] = List(
    Migration(
      1,
      "Houses: no secondary colour nor mascot anymore",
      List(Tables.houses.sheet),
      sheets =>
        sheets.updatedWith(Tables.houses.sheet)(
          _.map(rows =>
            renameColumn(
              dropColumns(rows, Set("Couleur secondaire", "Mascotte")),
              "Couleur principale",
              "Couleur"
            )
          )
        )
    )
  )

  /** The version of the format the app writes. */
  val current: Int = all.map(_.version).maxOption.getOrElse(0)

  /** The migrations a spreadsheet of this version misses, in order. */
  def after(version: Int): List[Migration] = all.filter(_.version > version).sortBy(_.version)

  /** The rows without the columns of these headers. */
  def dropColumns(rows: List[List[String]], headers: Set[String]): List[List[String]] = {
    val dropped = rows.headOption.toList
      .flatMap(_.zipWithIndex)
      .collect { case (header, index) if headers(header.trim) => index }
      .toSet
    rows.map(_.zipWithIndex.collect { case (cell, index) if !dropped(index) => cell })
  }

  /** The rows with this header renamed. */
  def renameColumn(rows: List[List[String]], from: String, to: String): List[List[String]] =
    rows match {
      case headers :: others =>
        headers.map(header => if header.trim == from then to else header) :: others
      case Nil => Nil
    }
}
