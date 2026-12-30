package fourhousescup.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, MessageStripDesign}
import com.raquo.laminar.api.L.*

import fourhousescup.Clock
import fourhousescup.google.GoogleAuth
import fourhousescup.storage.FamilyStore
import models.Giving.Target
import models.sheets.Tables
import models.{Action, ActionKind, Family, Giving, Ids}
import services.i18n.I18n

/** The confirmation of points to give (or take), with an optional comment, and the number of points
  * and the reason for free points. The validation writes the operations (once, even when tapped
  * twice), then shows a toast and tells `done`.
  */
final class GiveDialog(store: FamilyStore, done: Observer[Unit])(using ExecutionContext) {
  import GiveDialog.Draft

  private def i18n: I18n = I18n.current

  private val editing = Var(Option.empty[Var[Draft]])
  private val busy    = Var(false)
  private val error   = Var(Option.empty[String])
  private val saved   = EventBus[String]()

  /** Opens the dialog for `points` (positive: the `kind` says whether they are given or taken). */
  def open(target: Target, kind: ActionKind, action: Option[Action], points: Int): Unit = {
    error.set(None)
    editing.set(Some(Var(Draft(target, kind, action, points, "", ""))))
  }

  private def close(): Unit = if !busy.now() then editing.set(None)

  private def validate(draft: Draft): Unit =
    (busy.now(), store.parentNow()) match {
      case (false, Some(parent)) =>
        val family = store.now()
        val operations = Giving.operations(
          family,
          draft.target,
          draft.signedPoints,
          draft.action,
          draft.action.fold(draft.reason.trim)(_.label) match {
            case "" => i18n.freeReason(draft.kind)
            case reason => reason
          },
          draft.comment.trim,
          parent.id,
          Clock.now(),
          () => Ids.random()
        )
        busy.set(true)
        error.set(None)
        store.add(Tables.operations, operations).onComplete { result =>
          busy.set(false)
          result match {
            case Success(_) =>
              editing.set(None)
              saved
                .emit(i18n.pointsGiven(draft.signedPoints, GiveDialog.names(family, draft.target)))
              done.onNext(())
            case Failure(_: GoogleAuth.NotSignedIn) => editing.set(None)
            case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
          }
        }
      case _ => ()
    }

  val element: HtmlElement = div(
    Dialog(
      className := "give-dialog",
      _.open <-- editing.signal.map(_.isDefined),
      _.headerText <-- editing.signal.map(_.fold("")(_.now().kind match {
        case ActionKind.Gain => i18n.giveMode
        case ActionKind.Loss => i18n.removeMode
      })),
      child.maybe <-- editing.signal.map(_.map(form)),
      ErrorStrip(error.signal),
      _.events.onClose --> (_ => editing.set(None)),
      _.slots.footer := div(
        className := "dialog-footer",
        Button(
          _.design := ButtonDesign.Transparent,
          i18n.cancel,
          _.events.onClick --> (_ => close())
        ),
        Button(
          _.design := ButtonDesign.Emphasized,
          _.disabled <-- busy.signal,
          i18n.validate,
          _.events.onClick --> (_ => editing.now().foreach(draft => validate(draft.now())))
        )
      )
    ),
    Toast(_.showFromTextEvents(saved.events))
  )

  private def form(draft: Var[Draft]): HtmlElement = {
    val initial = draft.now()
    val family  = store.now()

    // (only a warning: the parent can give it anyway)
    val warning: Option[HtmlElement] = (initial.action, initial.target) match {
      case (Some(action), Target.Members(members)) =>
        action.maxFrequency
          .zip(
            Option(Giving.tooOften(family, members, action, Clock.today())).filter(_.nonEmpty)
          )
          .map((frequency, tooOften) =>
            MessageStrip(
              _.design := MessageStripDesign.Critical,
              _.hideCloseButton := true,
              i18n.tooOften(tooOften.flatMap(family.member).map(_.firstName), frequency)
            )
          )
      case _ => None
    }

    div(
      className := "form give-form",
      div(
        className := "give-who",
        i18n.and(GiveDialog.names(family, initial.target, withIcons = true))
      ),
      initial.action match {
        case Some(action) =>
          div(
            className := "give-what",
            span(className := "tile-icon", action.pictogram),
            span(action.label)
          )
        case None =>
          div(
            className := "form",
            div(
              className := "field",
              Label(_.required := true, _.showColon := true, i18n.points),
              StepInput(
                _.value := initial.points.toDouble,
                _.min := 1,
                _.events.onChange.map(_.target.value.toInt) -->
                  draft.updater[Int]((draft, points) => draft.copy(points = points))
              )
            ),
            div(
              className := "field",
              Label(_.showColon := true, i18n.reason),
              Input(
                _.placeholder := i18n.freeReason(initial.kind),
                _.events.onInput.mapToValue -->
                  draft.updater[String]((draft, reason) => draft.copy(reason = reason))
              )
            )
          )
      },
      div(
        className := s"give-points ${if initial.kind == ActionKind.Loss then "loss" else "gain"}",
        child.text <-- draft.signal.map(draft => i18n.signedPoints(draft.signedPoints))
      ),
      warning,
      div(
        className := "field",
        Label(_.showColon := true, i18n.comment),
        Input(
          _.events.onInput.mapToValue -->
            draft.updater[String]((draft, comment) => draft.copy(comment = comment))
        )
      )
    )
  }
}

object GiveDialog {

  /** The points to validate (positive: `kind` says whether they are given or taken). */
  private final case class Draft(
      target: Target,
      kind: ActionKind,
      action: Option[Action],
      points: Int,
      reason: String,
      comment: String
  ) {
    def signedPoints: Int = if kind == ActionKind.Loss then -points else points
  }

  /** Who gets the points (with their emoji, for those who cannot read yet). */
  private def names(family: Family, target: Target, withIcons: Boolean = false): List[String] =
    target match {
      case Target.House(id) =>
        family
          .house(id)
          .map(house => if withIcons then s"${house.crest} ${house.name}" else house.name)
          .toList
      case Target.Members(members) =>
        members
          .flatMap(family.member)
          .map(member =>
            if withIcons then s"${member.avatar} ${member.firstName}" else member.firstName
          )
    }
}
