package fourhousescup.screens.settings

import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{
  ButtonDesign,
  IconName,
  InputType,
  LinkTarget,
  TitleLevel,
  WrappingType
}
import com.raquo.laminar.api.L.*

import fourhousescup.google.GoogleAuth
import fourhousescup.screens.ErrorStrip
import fourhousescup.storage.FamilyStore
import models.{Settings, SpreadsheetId}
import services.i18n.I18n

/** The rules of the family, the parental PIN, and the spreadsheet. */
object RulesSettings {

  def apply(store: FamilyStore, changeSpreadsheet: Observer[Unit])(using
      ExecutionContext
  ): HtmlElement = {
    val i18n     = I18n.current
    val settings = store.family.map(_.settings)
    val busy     = Var(false)
    val error    = Var(Option.empty[String])

    def run(task: => Future[Unit]): Unit = {
      busy.set(true)
      error.set(None)
      task.onComplete { result =>
        busy.set(false)
        result match {
          case Success(_) | Failure(_: GoogleAuth.NotSignedIn) => ()
          case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
        }
      }
    }

    def update(change: Settings => Settings): Unit = run(
      store.saveSettings(change(store.now().settings))
    )

    def rule(
        label: String,
        get: Settings => Boolean,
        set: (Settings, Boolean) => Settings
    ): HtmlElement =
      div(
        className := "row",
        Switch(
          _.checked  <-- settings.map(get),
          _.disabled <-- busy.signal,
          _.events.onCheckedChange --> (checked => update(set(_, checked)))
        ),
        Label(_.wrappingType := WrappingType.Normal, label)
      )

    val pinDialogOpen = Var(false)

    div(
      className := "settings-list",
      ErrorStrip(error.signal),
      Title(_.level := TitleLevel.H4, i18n.rules),
      rule(
        i18n.removalsCountForHouse,
        _.removalsCountForHouse,
        (s, b) => s.copy(removalsCountForHouse = b)
      ),
      rule(i18n.negativeScores, _.negativeScores, (s, b) => s.copy(negativeScores = b)),
      rule(i18n.chainSeasons, _.chainSeasons, (s, b) => s.copy(chainSeasons = b)),
      Title(_.level := TitleLevel.H4, i18n.parentalPin),
      Text(
        child.text <-- settings.map(s => if s.pinHash.isDefined then i18n.pinSet else i18n.noPin)
      ),
      div(
        className := "row",
        Button(
          _.icon := IconName.key,
          child.text <-- settings.map(s =>
            if s.pinHash.isDefined then i18n.changePin else i18n.setPin
          ),
          _.events.onClick --> (_ => pinDialogOpen.set(true))
        ),
        child.maybe <-- settings.map(s =>
          Option.when(s.pinHash.isDefined)(
            Button(
              _.design := ButtonDesign.Transparent,
              _.disabled <-- busy.signal,
              i18n.removePin,
              _.events.onClick --> (_ => update(_.copy(pinHash = None)))
            )
          )
        ),
        child.maybe <-- settings.map(s =>
          Option.when(s.pinHash.isDefined)(
            Button(
              _.design := ButtonDesign.Transparent,
              _.icon := IconName.locked,
              i18n.lockNow,
              _.events.onClick --> (_ => store.lock.lock())
            )
          )
        )
      ),
      pinDialog(store, pinDialogOpen),
      Title(_.level := TitleLevel.H4, i18n.spreadsheet),
      div(
        className := "row",
        Link(
          _.href := SpreadsheetId.url(store.database.spreadsheetId),
          _.target := LinkTarget._blank,
          _.icon := IconName.`table-view`,
          i18n.openSpreadsheet
        ),
        Button(
          _.icon := IconName.refresh,
          _.disabled <-- busy.signal,
          i18n.reload,
          _.events.onClick --> (_ => run(store.reload()))
        ),
        Button(
          _.design := ButtonDesign.Transparent,
          i18n.changeSpreadsheet,
          _.events.onClick.mapTo(()) --> changeSpreadsheet
        )
      )
    )
  }

  /** A dialog to type a new PIN (twice). */
  private def pinDialog(store: FamilyStore, open: Var[Boolean])(using
      ExecutionContext
  ): HtmlElement = {
    val i18n         = I18n.current
    val pin          = Var("")
    val confirmation = Var("")
    val error        = Var(Option.empty[String])
    val busy         = Var(false)

    def save(): Unit =
      if !pin.now().matches("[0-9]{4,8}") then error.set(Some(i18n.pinFormat))
      else if pin.now() != confirmation.now() then error.set(Some(i18n.pinsDiffer))
      else {
        busy.set(true)
        error.set(None)
        store.lock
          .hash(pin.now())
          .flatMap { hash =>
            // (before the PIN is set, not to lock the screen that sets it)
            store.lock.opened()
            store.saveSettings(store.now().settings.copy(pinHash = Some(hash)))
          }
          .onComplete { result =>
            busy.set(false)
            result match {
              case Success(_) | Failure(_: GoogleAuth.NotSignedIn) => open.set(false)
              case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
            }
          }
      }

    def pinInput(value: Var[String], label: String): HtmlElement =
      div(
        className := "field",
        Label(_.required := true, _.showColon := true, label),
        Input(
          _.tpe := InputType.Password,
          htmlAttr("inputmode", com.raquo.laminar.codecs.StringAsIsCodec) := "numeric",
          _.value <-- value.signal,
          _.events.onInput.mapToValue --> value.writer
        )
      )

    Dialog(
      _.open <-- open.signal,
      _.headerText := i18n.parentalPin,
      open.signal.changes.filter(identity) --> { _ =>
        pin.set("")
        confirmation.set("")
        error.set(None)
      },
      div(
        className := "form",
        Text(i18n.pinExplanation),
        pinInput(pin, i18n.newPin),
        pinInput(confirmation, i18n.confirmPin),
        ErrorStrip(error.signal)
      ),
      _.events.onClose --> (_ => open.set(false)),
      _.slots.footer := div(
        className := "dialog-footer",
        Button(
          _.design := ButtonDesign.Transparent,
          i18n.cancel,
          _.events.onClick --> (_ => open.set(false))
        ),
        Button(
          _.design := ButtonDesign.Emphasized,
          _.disabled <-- busy.signal,
          i18n.save,
          _.events.onClick --> (_ => save())
        )
      )
    )
  }
}
