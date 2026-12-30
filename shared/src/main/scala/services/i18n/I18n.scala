package services.i18n

import java.time.{LocalDate, LocalDateTime}

import models.{ActionKind, Frequency, Profile, SeasonLength}

/** The texts of the UI, in one language (one implementation per language: only French, for now).
  */
trait I18n {

  def appTitle: String

  // --- Google ---

  def googleClientMissing: String
  def signInExplanation: String
  def signInWithGoogle: String
  def signOut: String
  def notSignedInWithGoogle: String
  def signInExpired: String
  def reconnect: String
  def googleSignInFailed(reason: String): String

  /** The user unchecked the access to the spreadsheets on Google's consent page. */
  def spreadsheetsAccessRefused: String

  // --- Common ---

  def retry: String
  def reload: String
  def somethingFailed(reason: String): String
  def cancel: String
  def save: String
  def edit: String

  /** (In French, "actif" or "active", agreeing with a `feminine` noun.) */
  def active(feminine: Boolean): String
  def inactive(feminine: Boolean): String
  def everyone: String
  def nameRequired: String
  def positivePoints: String
  def home: String
  def settings: String

  /** "12 points" */
  def pointsCount(count: Int): String

  /** "+10" or "−5" */
  def signedPoints(points: Int): String

  // --- The spreadsheet ---

  def spreadsheetTitle: String
  def spreadsheetExplanation: String
  def createSpreadsheet: String
  def orUseExistingSpreadsheet: String
  def spreadsheetUrlPlaceholder: String
  def useSpreadsheet: String
  def notASpreadsheetUrl: String
  def openSpreadsheet: String
  def changeSpreadsheet: String

  /** A sheet of the spreadsheet has the name of one of the app, but other headers. */
  def notOurSpreadsheet(sheet: String): String

  // --- The home page ---

  def noSeason: String
  def daysLeft(days: Int): String

  // --- Giving points ---

  def givePoints: String
  def whoGives: String
  def whoGivesExplanation: String
  def noParents: String
  def noBeneficiaries: String
  def givenBy(parent: String): String
  def change: String
  def forWhom: String
  def orAHouse: String
  def giveMode: String
  def removeMode: String
  def chooseFirst: String
  def mostUsed: String
  def freePoints: String
  def otherPoints: String
  def noActions: String
  def reason: String
  def comment: String
  def validate: String

  /** The reason of free points (when the parent typed none). */
  def freeReason(kind: ActionKind): String

  /** The members already got the action as often as its maximal frequency allows. */
  def tooOften(members: List[String], frequency: Frequency): String

  /** "+5 pour Ézéchiel et Jonas" */
  def pointsGiven(points: Int, to: List[String]): String

  /** "Ézéchiel, Jonas et Timothée" */
  def and(names: List[String]): String

  // --- The history ---

  def history: String
  def whose: String
  def season: String
  def allSeasons: String
  def allKinds: String
  def gains: String
  def losses: String
  def showCancelled: String
  def restore: String
  def close: String
  def noOperations: String
  def showMore: String
  def directlyToHouse: String
  def notForHouse: String
  def byParent(parent: String): String

  /** The points just given (see [[pointsGiven]]) were cancelled. */
  def undone(points: String): String
  def cancelledOn(at: LocalDateTime, by: String): String

  /** "janvier" for 1 */
  def month(month: Int): String

  /** "Mercredi 30 décembre 2026" */
  def day(date: LocalDate): String

  /** "19:03" */
  def time(at: LocalDateTime): String

  // --- The dashboard ---

  def cupTitle: String
  def individualProgress: String
  def lastGoodActions: String
  def noGoodActionsYet: String
  def fullScreen: String
  def exitFullScreen: String
  def allRewardsReached: String

  /** "10 points pour Lexir ! Bravo Ézéchiel !" */
  def cheer(points: Int, house: Option[String], member: Option[String]): String
  def rewardReached(member: String, reward: String): String

  /** "4e" */
  def rank(rank: Int): String

  /** "Aujourd'hui à 19:03", "Hier à 8:10", "Lundi 28 décembre 2026" */
  def when(at: LocalDateTime, today: LocalDate): String

  // --- The seasons ---

  /** "Saison de janvier 2027", "Semaine du 4 janvier 2027"... */
  def seasonName(start: LocalDate, end: LocalDate, length: SeasonLength): String
  def seasonLength(length: SeasonLength): String

  /** "Du 1 décembre 2026 au 31 décembre 2026" */
  def fromTo(start: LocalDate, end: LocalDate): String

  def seasonsTab: String
  def addSeason: String
  def seasonNameLabel: String
  def start: String
  def end: String
  def length: String
  def participants: String
  def seasonPrize: String
  def result: String
  def computeAgain: String
  def noWinner: String
  def running: String
  def upcoming: String
  def ended: String
  def endBeforeStart: String
  def chainSeasons: String

  /** The houses won the cup of the season (and its prize). */
  def cupWon(houses: List[String], season: String, prize: String): String

  /** "Dernière coupe : Lexir (Saison de décembre 2026)" */
  def lastCup(houses: List[String], season: String): String

  // --- The rewards' path ---

  def rewardPathTitle: String
  def castle: String
  def whoAreYou: String
  def noRewardsFor: String
  def pathStart: String
  def toUnlock: String
  def waitingToUse: String
  def stillToUse: String
  def markUsed: String
  def unmarkUsed: String

  /** "125 points gagnés cette saison" */
  def pointsEarned(points: Int): String

  /** "2 récompenses débloquées" */
  def rewardsUnlocked(count: Int): String

  /** "Encore 25 points avant : 🎬 Choisir le film familial" */
  def pointsBefore(missing: Int, reward: String): String

  /** "Encore 25 points" */
  def morePoints(missing: Int): String
  def usedOn(day: LocalDate): String
  def wonIn(season: String): String
  def markUsedQuestion(member: String, reward: String): String
  def unmarkUsedQuestion(member: String, reward: String): String

  // --- The parents' area ---

  def parentArea: String
  def typePin: String
  def trustDevice: String
  def unlock: String
  def wrongPin: String

  // --- The settings ---

  def housesTab: String
  def membersTab: String
  def actionsTab: String
  def rewardsTab: String
  def rulesTab: String

  def addHouse: String
  def houseName: String
  def crest: String
  def mainColour: String
  def secondColour: String
  def mascot: String
  def motto: String

  def addMember: String
  def firstName: String
  def avatar: String
  def house: String
  def noHouse: String
  def profileLabel: String
  def profile(profile: Profile): String
  def birthDate: String
  def individualRewards: String

  def addAction: String
  def actionLabel: String
  def pictogram: String
  def category: String
  def actionKindLabel: String
  def actionKind(kind: ActionKind): String
  def points: String
  def description: String
  def membersWhoCan: String
  def maxFrequency: String
  def frequency(frequency: Option[Frequency]): String

  def addReward: String
  def rewardName: String
  def illustration: String
  def threshold: String
  def rewardFor: String
  def renewable: String
  def available: String
  def unavailable: String
  def renewableEachSeason: String
  def onlyOnce: String

  def rules: String
  def spreadsheet: String
  def removalsCountForHouse: String
  def negativeScores: String
  def parentalPin: String
  def pinSet: String
  def noPin: String
  def setPin: String
  def changePin: String
  def removePin: String
  def lockNow: String
  def pinExplanation: String
  def newPin: String
  def confirmPin: String
  def pinFormat: String
  def pinsDiffer: String

}

object I18n {

  /** The language of the app. */
  val current: I18n = FrenchI18n
}
