package services.i18n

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
  override def googleSignInFailed(reason: String): String =
    s"La connexion à Google a échoué : $reason"
  override def spreadsheetsAccessRefused: String =
    "Sans l'accès à vos feuilles de calcul (à cocher sur la page de Google), l'application ne peut pas garder les points."

  // --- Common ---

  override def retry: String                           = "Réessayer"
  override def reload: String                          = "Recharger"
  override def somethingFailed(reason: String): String = s"Une erreur s'est produite : $reason"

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

  // --- The houses ---

  override def housesSheet: String  = "Maisons"
  override def houseHeader: String  = "Maison"
  override def pointsHeader: String = "Points"
  override def defaultHouses: List[String] =
    List("Gryffondor", "Poufsouffle", "Serdaigle", "Serpentard")
  override def noHouses(sheet: String): String =
    s"Aucune maison dans la feuille « $sheet » du tableur."

  override def points(count: Int): String =
    if count.abs <= 1 then s"$count point" else s"$count points"
}
