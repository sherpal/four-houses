package fourhousescup.screens.settings

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.laminar.api.L.*

import fourhousescup.google.GoogleAuth
import fourhousescup.screens.ErrorStrip
import fourhousescup.storage.FamilyStore
import models.Family
import models.sheets.Table
import services.i18n.I18n

/** The elements of a table, in a list: a click on one opens a dialog to edit it, a button adds one.
  * Nothing is deleted: the elements are deactivated instead (with a switch in their form).
  */
object ListEditor {

  /** How an element is shown in the list (an inactive one is dimmed). */
  final case class Item(
      text: String,
      description: String,
      additionalText: String = "",
      inactive: Boolean = false
  )

  def apply[A](
      store: FamilyStore,
      table: Table[A],
      addText: String,
      item: A => Item,
      newElement: () => A,
      identify: (A, Family) => A,
      form: Var[A] => List[HtmlElement],
      validate: A => Option[String]
  )(using ExecutionContext): HtmlElement = {
    val i18n = I18n.current

    /** The element in the dialog, and whether it is a new one. */
    val editing = Var(Option.empty[(Var[A], Boolean)])
    val busy    = Var(false)
    val error   = Var(Option.empty[String])

    def edit(element: A, isNew: Boolean): Unit = {
      error.set(None)
      editing.set(Some((Var(element), isNew)))
    }

    /** Saves the element (a new one gets its id, from its name, see [[models.Ids.readable]]). */
    def save(element: A, isNew: Boolean): Unit = validate(element) match {
      case Some(invalid) => error.set(Some(invalid))
      case None =>
        busy.set(true)
        error.set(None)
        store.save(table, if isNew then identify(element, store.now()) else element).onComplete {
          result =>
            busy.set(false)
            result match {
              case Success(_) => editing.set(None)
              case Failure(_: GoogleAuth.NotSignedIn) => editing.set(None)
              case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
            }
        }
    }

    div(
      className := "settings-list",
      div(
        className := "row",
        Button(
          _.design := ButtonDesign.Emphasized,
          _.icon := IconName.add,
          addText,
          _.events.onClick --> (_ => edit(newElement(), isNew = true))
        )
      ),
      UList(
        children <-- store.family
          .map(table.in)
          .map(_.map { element =>
            val shown = item(element)
            UList.item(
              dataAttr("id") := table.id(element),
              _.text := shown.text,
              _.description := shown.description,
              _.additionalText := shown.additionalText,
              _.iconEnd := true,
              _.icon := IconName.edit,
              className := (if shown.inactive then "inactive" else "")
            )
          }),
        _.events.onItemClick.map(_.detail.item.dataset.get("id")) --> { id =>
          table
            .in(store.now())
            .find(element => id.contains(table.id(element)))
            .foreach(edit(_, isNew = false))
        }
      ),
      Dialog(
        _.open <-- editing.signal.map(_.isDefined),
        _.headerText <-- editing.signal.map(
          _.fold("")((_, isNew) => if isNew then addText else i18n.edit)
        ),
        child.maybe <-- editing.signal.map(
          _.map((draft, _) => div(className := "form", form(draft)))
        ),
        ErrorStrip(error.signal),
        _.events.onClose --> (_ => editing.set(None)),
        _.slots.footer := div(
          className := "dialog-footer",
          Button(
            _.design := ButtonDesign.Transparent,
            i18n.cancel,
            _.events.onClick --> (_ => editing.set(None))
          ),
          Button(
            _.design := ButtonDesign.Emphasized,
            _.disabled <-- busy.signal,
            i18n.save,
            _.events.onClick --> (_ =>
              editing.now().foreach((draft, isNew) => save(draft.now(), isNew))
            )
          )
        )
      )
    )
  }
}
