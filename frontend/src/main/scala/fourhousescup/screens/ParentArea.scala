package fourhousescup.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName, InputType}
import com.raquo.laminar.api.L.*
import com.raquo.laminar.codecs.StringAsIsCodec

import fourhousescup.storage.FamilyStore
import services.i18n.I18n

/** The parents' screens: the `content` once the parental PIN is typed (see
  * [[fourhousescup.storage.ParentLock]]).
  */
object ParentArea {

  def apply(store: FamilyStore)(content: => HtmlElement)(using ExecutionContext): HtmlElement =
    div(
      child <-- store.lock
        .isLocked(store.family.map(_.settings))
        .map(if _ then pinCard(store) else content)
    )

  private def pinCard(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val i18n    = I18n.current
    val pin     = Var("")
    val trusted = Var(false)
    val error   = Var(Option.empty[String])
    val busy    = Var(false)

    def unlock(): Unit = {
      busy.set(true)
      error.set(None)
      store.lock.unlock(pin.now(), store.now().settings, trusted.now()).onComplete { result =>
        busy.set(false)
        result match {
          case Success(true) => ()
          case Success(false) =>
            pin.set("")
            error.set(Some(i18n.wrongPin))
          case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
        }
      }
    }

    Card(
      _.slots.header := Card.header(_.titleText := i18n.parentArea),
      div(
        className := "card-content",
        Text(i18n.typePin),
        Input(
          _.tpe := InputType.Password,
          htmlAttr("inputmode", StringAsIsCodec) := "numeric",
          _.value <-- pin.signal,
          _.events.onInput.mapToValue --> pin.writer,
          onKeyDown.filter(_.key == "Enter") --> (_ => unlock())
        ),
        CheckBox(
          _.text := i18n.trustDevice,
          _.events.onChange.map(_.target.checked) --> trusted.writer
        ),
        ErrorStrip(error.signal),
        div(
          className := "row",
          Button(
            _.design := ButtonDesign.Emphasized,
            _.icon := IconName.unlocked,
            _.disabled <-- busy.signal,
            i18n.unlock,
            _.events.onClick --> (_ => unlock())
          )
        )
      )
    )
  }
}
