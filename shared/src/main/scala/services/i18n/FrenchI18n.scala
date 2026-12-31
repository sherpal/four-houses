package services.i18n

import java.time.{LocalDate, LocalDateTime}

import models.{ActionKind, Frequency, Period, Profile, SeasonLength}

object FrenchI18n extends I18n {

  override def appTitle: String = "La Coupe des Quatre Maisons"

  // --- Google ---

  override def googleClientMissing: String =
    "L'identifiant du client OAuth de Google manque : renseignez VITE_GOOGLE_CLIENT_ID dans frontend/.env (voir le README), puis relancez Vite."
  override def signInExplanation: String =
    "Les points des maisons sont gardés dans un tableur Google Sheets : connectez-vous à Google pour y accéder."
  override def signInWithGoogle: String      = "Se connecter à Google"
  override def signOut: String               = "Se déconnecter"
  override def notSignedInWithGoogle: String = "Vous n'êtes pas (ou plus) connecté à Google."
  override def signInExpired: String =
    "La connexion à Google a expiré : les points affichés ne sont plus mis à jour."
  override def reconnect: String = "Se reconnecter"
  override def googleSignInFailed(reason: String): String =
    s"La connexion à Google a échoué : $reason"
  override def spreadsheetsAccessRefused: String =
    "Sans l'accès à vos feuilles de calcul (à cocher sur la page de Google), l'application ne peut pas garder les points."

  // --- Common ---

  override def retry: String                           = "Réessayer"
  override def reload: String                          = "Recharger"
  override def somethingFailed(reason: String): String = s"Une erreur s'est produite : $reason"
  override def cancel: String                          = "Annuler"
  override def save: String                            = "Enregistrer"
  override def edit: String                            = "Modifier"
  override def active(feminine: Boolean): String       = if feminine then "Active" else "Actif"
  override def inactive(feminine: Boolean): String     = if feminine then "Inactive" else "Inactif"
  override def everyone: String                        = "Tout le monde"
  override def nameRequired: String                    = "Le nom est obligatoire."
  override def positivePoints: String                  = "Les points doivent être positifs."
  override def home: String                            = "Accueil"
  override def settings: String                        = "Réglages"

  override def pointsCount(count: Int): String =
    if count.abs <= 1 then s"$count point" else s"$count points"

  override def signedPoints(points: Int): String =
    if points < 0 then s"−${points.abs}" else s"+$points"

  // --- The spreadsheet ---

  override def spreadsheetTitle: String = "La Coupe des Quatre Maisons"
  override def spreadsheetExplanation: String =
    "L'application garde les points dans un tableur de votre Google Drive : créez-en un, ou utilisez un tableur existant (collez son adresse)."
  override def createSpreadsheet: String         = "Créer un tableur"
  override def orUseExistingSpreadsheet: String  = "ou utiliser un tableur existant :"
  override def spreadsheetUrlPlaceholder: String = "https://docs.google.com/spreadsheets/d/…"
  override def useSpreadsheet: String            = "Utiliser"
  override def notASpreadsheetUrl: String = "Ce n'est pas l'adresse d'un tableur Google Sheets."
  override def openSpreadsheet: String    = "Ouvrir le tableur"
  override def changeSpreadsheet: String  = "Changer de tableur"

  override def outdatedApp: String =
    "Une nouvelle version de l'application a mis à jour le tableur : rechargez la page pour l'utiliser (si ce message revient, réessayez dans quelques minutes)."
  override def reloadPage: String = "Recharger la page"

  override def notOurSpreadsheet(sheet: String): String =
    s"La feuille « $sheet » de ce tableur ne vient pas de l'application (ses colonnes sont différentes) : choisissez un autre tableur, ou renommez cette feuille."

  // --- The home page ---

  override def noSeason: String = "Aucune saison n'est en cours."
  override def daysLeft(days: Int): String = days match {
    case 0 => "Dernier jour de la saison !"
    case 1 => "Encore 1 jour avant la remise de la coupe"
    case _ => s"Encore $days jours avant la remise de la coupe"
  }

  // --- Giving points ---

  override def givePoints: String = "Donner des points"
  override def whoGives: String   = "Qui donne les points sur cet appareil ?"
  override def whoGivesExplanation: String =
    "Choisi une seule fois sur cet appareil : chaque attribution garde le nom du parent qui l'a faite."
  override def noParents: String =
    "Ajoutez d'abord les parents dans les réglages (onglet Membres, profil Parent)."
  override def noBeneficiaries: String =
    "Ajoutez d'abord les enfants dans les réglages (onglet Membres)."
  override def givenBy(parent: String): String = s"Points donnés par $parent"
  override def change: String                  = "Changer"
  override def forWhom: String                 = "Pour qui ?"
  override def orAHouse: String                = "Ou directement à une maison (exceptionnel) :"
  override def giveMode: String                = "Attribuer"
  override def removeMode: String              = "Retirer"
  override def chooseFirst: String             = "Choisissez d'abord pour qui."
  override def mostUsed: String                = "Les plus utilisées"
  override def freePoints: String              = "Points libres"
  override def otherPoints: String             = "Autre"
  override def noActions: String =
    "Aucune action du catalogue n'est permise pour tous les membres choisis."
  override def reason: String   = "Motif"
  override def comment: String  = "Commentaire (facultatif)"
  override def validate: String = "Valider"

  override def freeReason(kind: ActionKind): String = kind match {
    case ActionKind.Gain => "Points libres"
    case ActionKind.Loss => "Retrait libre"
  }

  override def tooOften(members: List[String], frequency: Frequency): String =
    s"Limite atteinte pour ${and(members)} (${this.frequency(Some(frequency)).toLowerCase}) : vous pouvez valider quand même."

  override def pointsGiven(points: Int, to: List[String]): String =
    s"${signedPoints(points)} pour ${and(to)}"

  override def and(names: List[String]): String = names match {
    case Nil => ""
    case List(name) => name
    case _ => s"${names.init.mkString(", ")} et ${names.last}"
  }

  // --- The history ---

  override def history: String                  = "Historique"
  override def whose: String                    = "Pour"
  override def season: String                   = "Saison"
  override def allSeasons: String               = "Toutes les saisons"
  override def allKinds: String                 = "Attributions et retraits"
  override def gains: String                    = "Attributions"
  override def losses: String                   = "Retraits"
  override def showCancelled: String            = "Afficher les opérations annulées"
  override def restore: String                  = "Rétablir"
  override def close: String                    = "Fermer"
  override def noOperations: String             = "Aucune opération."
  override def showMore: String                 = "Afficher plus"
  override def directlyToHouse: String          = "directement à la maison"
  override def notForHouse: String              = "sans compter pour la maison"
  override def byParent(parent: String): String = s"par $parent"
  override def undone(points: String): String   = s"Annulé : $points"

  override def cancelledOn(at: LocalDateTime, by: String): String =
    f"Annulée le ${at.getDayOfMonth}%02d/${at.getMonthValue}%02d à ${time(at)} par $by"

  private val days =
    Vector("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")

  private val months = Vector(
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

  override def month(month: Int): String = months(month - 1)

  override def day(date: LocalDate): String =
    s"${days(date.getDayOfWeek.getValue - 1)} ${this.date(date)}"

  override def time(at: LocalDateTime): String = f"${at.getHour}%02d:${at.getMinute}%02d"

  // --- The dashboard ---

  override def cupTitle: String           = "La Coupe des Maisons"
  override def individualProgress: String = "Progression individuelle"
  override def lastGoodActions: String    = "Dernières bonnes actions"
  override def noGoodActionsYet: String   = "Pas encore de points dans cette saison."
  override def fullScreen: String         = "Plein écran"
  override def exitFullScreen: String     = "Quitter le plein écran"
  override def allRewardsReached: String  = "Tous les paliers sont atteints !"

  // (with non-breaking spaces before "!" and ":", not to start a line with them)
  override def cheer(points: Int, house: Option[String], member: Option[String]): String =
    s"${pointsCount(points)}${house
      .fold("")(house => s" pour $house")}\u00a0!${member.fold("")(member => s" Bravo $member\u00a0!")}"

  override def rewardReached(member: String, reward: String): String =
    s"$member a débloqué une récompense\u00a0: $reward\u00a0!"

  override def rank(rank: Int): String = if rank == 1 then "1er" else s"${rank}e"

  override def when(at: LocalDateTime, today: LocalDate): String = at.toLocalDate match {
    case `today` => s"Aujourd'hui à ${time(at)}"
    case day if day == today.minusDays(1) => s"Hier à ${time(at)}"
    case day => this.day(day)
  }

  // --- The seasons ---

  private def date(day: LocalDate): String =
    s"${dayOfMonth(day)} ${month(day.getMonthValue)} ${day.getYear}"

  /** "1er", "2"... */
  private def dayOfMonth(day: LocalDate): String =
    if day.getDayOfMonth == 1 then "1er" else day.getDayOfMonth.toString

  override def seasonName(start: LocalDate, end: LocalDate, length: SeasonLength): String = {
    def monthYear(day: LocalDate) = s"${month(day.getMonthValue)} ${day.getYear}"
    val sameYear                  = start.getYear == end.getYear
    val sameMonth                 = sameYear && start.getMonthValue == end.getMonthValue
    length match {
      case SeasonLength.Week => s"Semaine du ${date(start)}"
      case SeasonLength.Month if start.getDayOfMonth == 1 => s"Saison de ${monthYear(start)}"
      case SeasonLength.Quarter if start.getDayOfMonth == 1 =>
        if sameYear then
          s"Trimestre de ${month(start.getMonthValue)} à ${month(end.getMonthValue)} ${end.getYear}"
        else s"Trimestre de ${monthYear(start)} à ${monthYear(end)}"
      case _ if sameMonth => s"Saison du ${dayOfMonth(start)} au ${date(end)}"
      case _ if sameYear =>
        s"Saison du ${dayOfMonth(start)} ${month(start.getMonthValue)} au ${date(end)}"
      case _ => s"Saison du ${date(start)} au ${date(end)}"
    }
  }

  override def seasonLength(length: SeasonLength): String = length match {
    case SeasonLength.Week => "Une semaine"
    case SeasonLength.Month => "Un mois"
    case SeasonLength.Quarter => "Un trimestre"
    case SeasonLength.Custom => "Personnalisée"
  }

  override def fromTo(start: LocalDate, end: LocalDate): String =
    s"Du ${date(start)} au ${date(end)}"

  override def seasonsTab: String      = "Saisons"
  override def addSeason: String       = "Ajouter une saison"
  override def seasonNameLabel: String = "Nom"
  override def start: String           = "Début"
  override def end: String             = "Fin"
  override def length: String          = "Durée"
  override def participants: String    = "Participants"
  override def seasonPrize: String     = "Récompense de la maison gagnante"
  override def result: String          = "Résultat"
  override def computeAgain: String    = "Recalculer le résultat"
  override def noWinner: String        = "Sans gagnant"
  override def running: String         = "En cours"
  override def upcoming: String        = "À venir"
  override def ended: String           = "Terminée"
  override def endBeforeStart: String  = "La fin est avant le début."
  override def chainSeasons: String =
    "Enchaîner les saisons : la suivante commence d'elle-même à la fin d'une saison (aussi longue)"

  override def cupWon(houses: List[String], season: String, prize: String): String = {
    val won = houses match {
      case List(house) => s"$house remporte"
      case _ => s"${and(houses)} remportent ensemble"
    }
    s"$won la coupe\u00a0: $season\u00a0!${Option(prize.trim).filter(_.nonEmpty).fold("")(prize => s" Récompense\u00a0: $prize")}"
  }

  override def lastCup(houses: List[String], season: String): String =
    s"Dernière coupe\u00a0: ${and(houses)} ($season)"

  // --- The rewards' path ---

  override def rewardPathTitle: String = "Mon parcours de récompenses"
  override def castle: String          = "Château"
  override def whoAreYou: String       = "Qui es-tu ? Touche ton avatar."
  override def noRewardsFor: String =
    "Les récompenses individuelles ne sont pas activées pour ce membre."
  override def pathStart: String    = "Départ"
  override def toUnlock: String     = "À débloquer"
  override def waitingToUse: String = "Débloquée, à utiliser"
  override def stillToUse: String   = "À utiliser, des saisons précédentes"
  override def markUsed: String     = "Marquer comme utilisée"
  override def unmarkUsed: String   = "Annuler l'utilisation"

  override def pointsEarned(points: Int): String = s"${pointsCount(points)} gagnés cette saison"

  override def rewardsUnlocked(count: Int): String = count match {
    case 0 => "Aucune récompense débloquée"
    case 1 => "1 récompense débloquée"
    case _ => s"$count récompenses débloquées"
  }

  override def pointsBefore(missing: Int, reward: String): String =
    s"${morePoints(missing)} avant\u00a0: $reward"

  override def morePoints(missing: Int): String = s"Encore ${pointsCount(missing)}"

  override def usedOn(day: LocalDate): String =
    f"Utilisée le ${day.getDayOfMonth}%02d/${day.getMonthValue}%02d"

  override def wonIn(season: String): String = s"Gagnée\u00a0: $season"

  override def markUsedQuestion(member: String, reward: String): String =
    s"Marquer «\u00a0$reward\u00a0» comme utilisée par $member\u00a0?"

  override def unmarkUsedQuestion(member: String, reward: String): String =
    s"Remettre «\u00a0$reward\u00a0» à utiliser pour $member\u00a0?"

  // --- The parents' area ---

  override def parentArea: String = "Espace des parents"
  override def typePin: String    = "Tapez le code PIN des parents."
  override def trustDevice: String =
    "C'est mon appareil : ne plus demander le code ici"
  override def unlock: String   = "Ouvrir"
  override def wrongPin: String = "Ce n'est pas le bon code."

  // --- The settings ---

  override def housesTab: String  = "Maisons"
  override def membersTab: String = "Membres"
  override def actionsTab: String = "Actions"
  override def rewardsTab: String = "Récompenses"
  override def rulesTab: String   = "Paramètres"

  override def addHouse: String  = "Ajouter une maison"
  override def houseName: String = "Nom"
  override def crest: String     = "Blason"
  override def colour: String    = "Couleur"
  override def motto: String     = "Devise"

  override def addMember: String    = "Ajouter un membre"
  override def firstName: String    = "Prénom"
  override def avatar: String       = "Avatar"
  override def house: String        = "Maison"
  override def noHouse: String      = "Aucune maison"
  override def profileLabel: String = "Profil"
  override def profile(profile: Profile): String = profile match {
    case Profile.Child => "Enfant"
    case Profile.Parent => "Parent"
    case Profile.Other => "Autre membre"
  }
  override def birthDate: String         = "Date de naissance"
  override def individualRewards: String = "Récompenses individuelles"

  override def addAction: String       = "Ajouter une action"
  override def actionLabel: String     = "Intitulé"
  override def pictogram: String       = "Pictogramme"
  override def category: String        = "Catégorie"
  override def actionKindLabel: String = "Type"
  override def actionKind(kind: ActionKind): String = kind match {
    case ActionKind.Gain => "Attribution"
    case ActionKind.Loss => "Retrait"
  }
  override def points: String        = "Points"
  override def description: String   = "Description"
  override def membersWhoCan: String = "Membres pouvant la réaliser"
  override def maxFrequency: String  = "Fréquence maximale"
  override def frequency(frequency: Option[Frequency]): String = frequency match {
    case None => "Sans limite"
    case Some(Frequency(times, period)) =>
      val per = period match {
        case Period.Day => "jour"
        case Period.Week => "semaine"
      }
      if times == 1 then s"Une fois par $per" else s"$times fois par $per"
  }

  override def addReward: String           = "Ajouter une récompense"
  override def rewardName: String          = "Nom"
  override def illustration: String        = "Illustration"
  override def threshold: String           = "Palier (points gagnés dans la saison)"
  override def rewardFor: String           = "Pour"
  override def renewable: String           = "Renouvelable (à chaque saison)"
  override def available: String           = "Disponible"
  override def unavailable: String         = "Indisponible"
  override def renewableEachSeason: String = "Renouvelable à chaque saison"
  override def onlyOnce: String            = "Une seule fois"

  override def rules: String       = "Règles"
  override def spreadsheet: String = "Tableur"
  override def removalsCountForHouse: String =
    "Les retraits de points d'un membre comptent aussi pour sa maison"
  override def negativeScores: String = "Les scores peuvent être négatifs"
  override def parentalPin: String    = "Code PIN des parents"
  override def pinSet: String =
    "Un code PIN protège l'espace des parents (l'attribution des points et les réglages)."
  override def noPin: String =
    "Aucun code PIN : tout le monde peut ouvrir l'espace des parents."
  override def setPin: String    = "Choisir un code PIN"
  override def changePin: String = "Changer le code PIN"
  override def removePin: String = "Supprimer le code PIN"
  override def lockNow: String   = "Verrouiller"
  override def pinExplanation: String =
    "De 4 à 8 chiffres. Il est le même sur tous les appareils, et il est gardé chiffré dans le tableur."
  override def newPin: String     = "Nouveau code"
  override def confirmPin: String = "Encore une fois"
  override def pinFormat: String  = "Le code doit avoir de 4 à 8 chiffres."
  override def pinsDiffer: String = "Les deux codes sont différents."

}
