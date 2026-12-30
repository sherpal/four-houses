package models

import java.time.LocalDate

/** What a new spreadsheet starts with: the houses, the catalogue and the rewards of the
  * specification ("Coupe des 4 maisons"), and a season for the current month. The parents change
  * them in the settings.
  */
object Defaults {

  private val crest = "🛡️"

  val houses: List[House] = withIds(
    List(
      House("", "Lexir", "#6a1b9a", "#ffd54f", crest, "", "", active = true),
      House("", "Coqûs", "#c62828", "#ffb300", crest, "🐓", "", active = true),
      House("", "Singe gris", "#546e7a", "#cfd8dc", crest, "🐒", "", active = true),
      House("", "Maison 4", "#2e7d32", "#a5d6a7", crest, "", "", active = true)
    )
  )(_.name, (house, id) => house.copy(id = id))

  private val chores    = "Tâches ménagères"
  private val autonomy  = "Autonomie et routines"
  private val behaviour = "Comportements positifs et vie en famille"
  private val removals  = "Retraits"

  private val daily = Some(Frequency(1, Period.Day))

  private def gain(
      pictogram: String,
      label: String,
      category: String,
      points: Int,
      maxFrequency: Option[Frequency] = None
  ): Action =
    Action(
      "",
      label,
      pictogram,
      "",
      category,
      points,
      ActionKind.Gain,
      Nil,
      maxFrequency,
      active = true
    )

  private def loss(pictogram: String, label: String, points: Int): Action =
    Action("", label, pictogram, "", removals, points, ActionKind.Loss, Nil, None, active = true)

  val actions: List[Action] = withIds(
    List(
      gain("🧽", "Nettoyer la table", chores, 10),
      gain("🧹", "Passer l'aspirateur", chores, 20),
      gain("🧸", "Ranger les jouets", chores, 10),
      gain("📚", "Ranger les livres", chores, 5),
      gain("🧦", "Trier ou ranger le linge", chores, 10),
      gain("🗑️", "Vider une petite poubelle", chores, 10),
      gain("🍽️", "Mettre la table", chores, 10),
      gain("🍴", "Débarrasser la table", chores, 10),
      gain("🛏️", "Faire son lit", chores, 5, daily),
      gain("👕", "Mettre son linge sale dans le panier", chores, 5),
      gain("🧺", "Ranger complètement sa chambre", chores, 25),
      gain("👟", "S'habiller seul selon ses capacités", autonomy, 5),
      gain("🎒", "Préparer ses affaires pour le lendemain", autonomy, 10),
      gain("☀️", "Effectuer sa routine du matin", autonomy, 10, daily),
      gain("🌙", "Effectuer sa routine du soir", autonomy, 10, daily),
      gain("🚀", "Commencer une tâche convenue sans rappels répétés", autonomy, 5),
      gain("🚪", "Se préparer calmement pour partir", autonomy, 10),
      gain("💡", "Prendre une initiative utile", autonomy, 10),
      gain("🤝", "Aider spontanément quelqu'un", behaviour, 15),
      gain("🤗", "Consoler son frère", behaviour, 10),
      gain("🕊️", "Résoudre un désaccord calmement", behaviour, 15),
      gain("💪", "Faire un effort particulier", behaviour, 10),
      gain("🔧", "Réparer une erreur", behaviour, 10),
      gain("🙋", "Reconnaître spontanément une erreur", behaviour, 5),
      gain("⏳", "Faire preuve de patience", behaviour, 5),
      gain("✅", "Respecter un engagement", behaviour, 10),
      gain("🧑‍🤝‍🧑", "Participer à une activité de rangement collective", behaviour, 15),
      loss("💔", "Abîmer volontairement les affaires d'autrui", 5),
      loss("🗯️", "Insulter quelqu'un", 5),
      loss("✋", "Frapper volontairement quelqu'un", 5)
    )
  )(_.label, (action, id) => action.copy(id = id))

  private def reward(illustration: String, name: String, threshold: Int): Reward =
    Reward("", name, illustration, threshold, Nil, renewable = true, available = true)

  val rewards: List[Reward] = withIds(
    List(
      reward("🎲", "Choisir le jeu de société familial", 50),
      reward("🍝", "Choisir le menu du souper", 100),
      reward("🎬", "Choisir le film familial", 150),
      reward("🏞️", "Choisir une activité du week-end", 200),
      reward("🍰", "Choisir un dessert spécial", 300),
      reward("🎡", "Choisir une sortie parmi plusieurs propositions", 500)
    )
  )(_.name, (reward, id) => reward.copy(id = id))

  private val months = List(
    "janvier",
    "février",
    "mars",
    "avril",
    "mai",
    "juin",
    "juillet",
    "août",
    "septembre",
    "octobre",
    "novembre",
    "décembre"
  )

  /** The season of the month of `day` ("Saison de janvier 2027"). */
  def monthSeason(day: LocalDate): Season = {
    val start = day.withDayOfMonth(1)
    val name  = s"Saison de ${months(day.getMonthValue - 1)} ${day.getYear}"
    Season(Ids.slug(name), name, start, start.plusMonths(1).minusDays(1), Nil, "")
  }

  def family(today: LocalDate): Family =
    Family(Settings.default, houses, Nil, actions, rewards, List(monthSeason(today)), Nil)

  /** The elements with readable ids, made from their names. */
  private def withIds[A](elements: List[A])(name: A => String, withId: (A, String) => A): List[A] =
    elements
      .foldLeft((List.empty[A], Set.empty[String])) { case ((done, taken), element) =>
        val id = Ids.readable(name(element), taken)
        (done :+ withId(element, id), taken + id)
      }
      ._1
}
