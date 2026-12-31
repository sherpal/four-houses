package models.sheets

import models.*

/** The sheets of the spreadsheet. Their names, headers and values are in French (for the parents
  * who look at the spreadsheet), and are its format. Columns can be added at the end (the rows
  * written before just miss them); any other change needs a [[Migration]], that updates the
  * existing spreadsheets.
  */
object Tables {

  val houses: Table[House] = new Table[House] {
    val sheet = "Maisons"
    val headers = List(
      "Id",
      "Nom",
      "Couleur",
      "Blason",
      "Devise",
      "Active"
    )

    def id(house: House): String = house.id

    def toRow(house: House): List[String] = List(
      house.id,
      house.name,
      house.colour,
      house.crest,
      house.motto,
      Cells.boolean(house.active)
    )

    def fromRow(cells: Cells): Option[House] =
      for {
        id   <- cells.optional(0)
        name <- cells.optional(1)
      } yield House(
        id,
        name,
        cells.string(2),
        cells.string(3),
        cells.string(4),
        cells.boolean(5, default = true)
      )

    def in(family: Family): List[House] = family.houses

    def replace(family: Family, houses: List[House]): Family = family.copy(houses = houses)
  }

  private val profiles =
    Map(Profile.Child -> "Enfant", Profile.Parent -> "Parent", Profile.Other -> "Autre")

  val members: Table[Member] = new Table[Member] {
    val sheet = "Membres"
    val headers = List(
      "Id",
      "Prénom",
      "Avatar",
      "Maison",
      "Date de naissance",
      "Profil",
      "Récompenses",
      "Actif"
    )

    def id(member: Member): String = member.id

    def toRow(member: Member): List[String] = List(
      member.id,
      member.firstName,
      member.avatar,
      member.house.getOrElse(""),
      member.birthDate.fold("")(Cells.date),
      profiles(member.profile),
      Cells.boolean(member.rewards),
      Cells.boolean(member.active)
    )

    def fromRow(cells: Cells): Option[Member] =
      for {
        id        <- cells.optional(0)
        firstName <- cells.optional(1)
      } yield Member(
        id,
        firstName,
        cells.string(2),
        cells.optional(3),
        cells.date(4),
        profiles.find(_._2.equalsIgnoreCase(cells.string(5))).fold(Profile.Child)(_._1),
        cells.boolean(6, default = true),
        cells.boolean(7, default = true)
      )

    def in(family: Family): List[Member] = family.members

    def replace(family: Family, members: List[Member]): Family = family.copy(members = members)
  }

  private val kinds = Map(ActionKind.Gain -> "Attribution", ActionKind.Loss -> "Retrait")

  private val periods = Map(Period.Day -> "jour", Period.Week -> "semaine")

  /** "1/jour", "2/semaine" */
  private def frequencyCell(frequency: Frequency): String =
    s"${frequency.times}/${periods(frequency.per)}"

  private def frequencyOf(cell: String): Option[Frequency] = cell.split("/").map(_.trim) match {
    case Array(times, per) =>
      for {
        times  <- times.toIntOption.filter(_ > 0)
        period <- periods.find(_._2.equalsIgnoreCase(per)).map(_._1)
      } yield Frequency(times, period)
    case _ => None
  }

  val actions: Table[Action] = new Table[Action] {
    val sheet = "Actions"
    val headers = List(
      "Id",
      "Intitulé",
      "Pictogramme",
      "Description",
      "Catégorie",
      "Points",
      "Type",
      "Membres",
      "Fréquence maximale",
      "Active"
    )

    def id(action: Action): String = action.id

    def toRow(action: Action): List[String] = List(
      action.id,
      action.label,
      action.pictogram,
      action.description,
      action.category,
      action.points.toString,
      kinds(action.kind),
      Cells.ids(action.members),
      action.maxFrequency.fold("")(frequencyCell),
      Cells.boolean(action.active)
    )

    def fromRow(cells: Cells): Option[Action] =
      for {
        id     <- cells.optional(0)
        label  <- cells.optional(1)
        points <- cells.int(5)
      } yield Action(
        id,
        label,
        cells.string(2),
        cells.string(3),
        cells.string(4),
        points.abs,
        kinds
          .find(_._2.equalsIgnoreCase(cells.string(6)))
          .fold(if points < 0 then ActionKind.Loss else ActionKind.Gain)(_._1),
        cells.ids(7),
        frequencyOf(cells.string(8)),
        cells.boolean(9, default = true)
      )

    def in(family: Family): List[Action] = family.actions

    def replace(family: Family, actions: List[Action]): Family = family.copy(actions = actions)
  }

  val rewards: Table[Reward] = new Table[Reward] {
    val sheet = "Récompenses"
    val headers =
      List("Id", "Nom", "Illustration", "Palier", "Membres", "Renouvelable", "Disponible")

    def id(reward: Reward): String = reward.id

    def toRow(reward: Reward): List[String] = List(
      reward.id,
      reward.name,
      reward.illustration,
      reward.threshold.toString,
      Cells.ids(reward.members),
      Cells.boolean(reward.renewable),
      Cells.boolean(reward.available)
    )

    def fromRow(cells: Cells): Option[Reward] =
      for {
        id        <- cells.optional(0)
        name      <- cells.optional(1)
        threshold <- cells.int(3)
      } yield Reward(
        id,
        name,
        cells.string(2),
        threshold,
        cells.ids(4),
        cells.boolean(5, default = true),
        cells.boolean(6, default = true)
      )

    def in(family: Family): List[Reward] = family.rewards

    def replace(family: Family, rewards: List[Reward]): Family = family.copy(rewards = rewards)
  }

  private val lengths = Map(
    SeasonLength.Week    -> "Semaine",
    SeasonLength.Month   -> "Mois",
    SeasonLength.Quarter -> "Trimestre",
    SeasonLength.Custom  -> "Personnalisée"
  )

  /** "lexir: 120, coqus: 80" */
  private def pointsCell(points: List[(String, Int)]): String =
    points.map((house, points) => s"$house: $points").mkString(", ")

  private def pointsOf(cell: String): List[(String, Int)] =
    cell
      .split(",")
      .toList
      .flatMap(_.split(":").map(_.trim) match {
        case Array(house, points) if house.nonEmpty => points.toIntOption.map(house -> _)
        case _ => None
      })

  val seasons: Table[Season] = new Table[Season] {
    val sheet = "Saisons"
    val headers = List(
      "Id",
      "Nom",
      "Début",
      "Fin",
      "Participants",
      "Récompense",
      "Durée",
      "Clôturée le",
      "Gagnante(s)",
      "Scores"
    )

    def id(season: Season): String = season.id

    def toRow(season: Season): List[String] = List(
      season.id,
      season.name,
      Cells.date(season.start),
      Cells.date(season.end),
      Cells.ids(season.participants),
      season.prize,
      lengths(season.length),
      season.result.fold("")(result => Cells.date(result.closedOn)),
      season.result.fold("")(result => Cells.ids(result.winners)),
      season.result.fold("")(result => pointsCell(result.points))
    )

    def fromRow(cells: Cells): Option[Season] =
      for {
        id    <- cells.optional(0)
        start <- cells.date(2)
        end   <- cells.date(3)
      } yield Season(
        id,
        cells.string(1),
        start,
        end,
        cells.ids(4),
        cells.string(5),
        lengths
          .find(_._2.equalsIgnoreCase(cells.string(6)))
          .fold(Seasons.lengthOf(start, end))(_._1),
        cells.date(7).map(SeasonResult(_, cells.ids(8), pointsOf(cells.string(9))))
      )

    def in(family: Family): List[Season] = family.seasons

    def replace(family: Family, seasons: List[Season]): Family = family.copy(seasons = seasons)
  }

  val operations: Table[Operation] = new Table[Operation] {
    val sheet = "Opérations"
    val headers = List(
      "Id",
      "Date",
      "Membre",
      "Maison",
      "Points",
      "Compte pour la maison",
      "Action",
      "Motif",
      "Commentaire",
      "Par",
      "Annulée le",
      "Annulée par"
    )

    def id(operation: Operation): String = operation.id

    def toRow(operation: Operation): List[String] = List(
      operation.id,
      Cells.dateTime(operation.at),
      operation.member.getOrElse(""),
      operation.house.getOrElse(""),
      operation.points.toString,
      Cells.boolean(operation.countsForHouse),
      operation.action.getOrElse(""),
      operation.reason,
      operation.comment,
      operation.by,
      operation.cancelled.fold("")(cancellation => Cells.dateTime(cancellation.at)),
      operation.cancelled.fold("")(_.by)
    )

    def fromRow(cells: Cells): Option[Operation] =
      for {
        id     <- cells.optional(0)
        at     <- cells.dateTime(1)
        points <- cells.int(4)
      } yield Operation(
        id,
        at,
        cells.optional(2),
        cells.optional(3),
        points,
        cells.boolean(5, default = true),
        cells.optional(6),
        cells.string(7),
        cells.string(8),
        cells.string(9),
        cells.dateTime(10).map(Cancellation(_, cells.string(11)))
      )

    def in(family: Family): List[Operation] = family.operations

    def replace(family: Family, operations: List[Operation]): Family =
      family.copy(operations = operations)
  }

  val unlocks: Table[Unlock] = new Table[Unlock] {
    val sheet = "Récompenses débloquées"
    val headers =
      List("Id", "Membre", "Récompense", "Saison", "Débloquée le", "Utilisée le", "Utilisée par")

    def id(unlock: Unlock): String = unlock.id

    def toRow(unlock: Unlock): List[String] = List(
      unlock.id,
      unlock.member,
      unlock.reward,
      unlock.season,
      Cells.date(unlock.unlockedOn),
      unlock.used.fold("")(use => Cells.date(use.on)),
      unlock.used.fold("")(_.by)
    )

    def fromRow(cells: Cells): Option[Unlock] =
      for {
        id         <- cells.optional(0)
        member     <- cells.optional(1)
        reward     <- cells.optional(2)
        unlockedOn <- cells.date(4)
      } yield Unlock(
        id,
        member,
        reward,
        cells.string(3),
        unlockedOn,
        cells.date(5).map(Use(_, cells.string(6)))
      )

    def in(family: Family): List[Unlock] = family.unlocks

    def replace(family: Family, unlocks: List[Unlock]): Family = family.copy(unlocks = unlocks)
  }

  /** The tables, in the order of the sheets. */
  val all: List[Table[?]] = List(houses, members, actions, rewards, seasons, operations, unlocks)

  /** The settings: a row per setting (its name, its value), and the version of the spreadsheet's
    * format (see [[Migrations]]), written by the app only.
    */
  object settings {
    val sheet                = "Paramètres"
    val headers              = List("Paramètre", "Valeur")
    private val pin          = "Code PIN (chiffré)"
    private val removals     = "Les retraits comptent pour la maison"
    private val negativeOnes = "Scores négatifs permis"
    private val chain        = "Enchaîner les saisons"
    val versionName          = "Version du tableur"

    def toRows(settings: Settings): List[List[String]] = List(
      List(pin, settings.pinHash.getOrElse("")),
      List(removals, Cells.boolean(settings.removalsCountForHouse)),
      List(negativeOnes, Cells.boolean(settings.negativeScores)),
      List(chain, Cells.boolean(settings.chainSeasons))
    )

    def fromRows(rows: List[List[String]]): Settings = {
      val values = rows.map(Cells(_)).map(cells => cells.string(0) -> cells).toMap
      Settings(
        values.get(pin).flatMap(_.optional(1)),
        values
          .get(removals)
          .fold(Settings.default.removalsCountForHouse)(_.boolean(1, default = false)),
        values
          .get(negativeOnes)
          .fold(Settings.default.negativeScores)(_.boolean(1, default = false)),
        values.get(chain).fold(Settings.default.chainSeasons)(_.boolean(1, default = true))
      )
    }

    /** The version of the spreadsheet's format: 0 for one made before the versions. */
    def version(rows: List[List[String]]): Int =
      rows.map(Cells(_)).find(_.string(0) == versionName).flatMap(_.int(1)).getOrElse(0)

    def versionRow(version: Int): List[String] = List(versionName, version.toString)
  }

  /** The sheets of a spreadsheet of the app. */
  val sheets: List[String] = settings.sheet :: all.map(_.sheet)
}
