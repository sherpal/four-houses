package fourhousescup.screens.settings

import java.time.LocalDate

import scala.util.Try

import be.doeraene.webcomponents.ui5.*
import com.raquo.laminar.api.L.*

/** The fields of the forms of the settings, each editing a part of the `draft` (got with `get`, set
  * with `set`). The texts and the dates follow the draft (another field may change them).
  */
final class Fields[A](draft: Var[A]) {

  private def labelled(label: String, required: Boolean)(field: HtmlElement): HtmlElement =
    div(className := "field", Label(_.required := required, _.showColon := true, label), field)

  def text(
      label: String,
      required: Boolean = false
  )(get: A => String, set: (A, String) => A): HtmlElement =
    labelled(label, required)(
      Input(
        _.value <-- draft.signal.map(get),
        _.events.onInput.mapToValue --> draft.updater[String](set)
      )
    )

  /** An emoji (typed, or one of the `suggestions`). */
  def emoji(label: String, suggestions: List[String])(
      get: A => String,
      set: (A, String) => A
  ): HtmlElement =
    labelled(label, required = false)(
      div(
        className := "emoji-field",
        Input(
          className := "emoji-input",
          _.value <-- draft.signal.map(get),
          _.events.onInput.mapToValue --> draft.updater[String](set)
        ),
        div(
          className := "emoji-suggestions",
          suggestions.map(emoji =>
            button(
              className := "emoji-suggestion",
              tpe := "button",
              emoji,
              onClick.mapTo(emoji) --> draft.updater[String](set)
            )
          )
        )
      )
    )

  def colour(label: String)(get: A => String, set: (A, String) => A): HtmlElement =
    labelled(label, required = false)(
      input(
        className := "colour-field",
        tpe := "color",
        value := get(draft.now()),
        onInput.mapToValue --> draft.updater[String](set)
      )
    )

  def switch(label: String)(get: A => Boolean, set: (A, Boolean) => A): HtmlElement =
    labelled(label, required = false)(
      Switch(
        _.checked := get(draft.now()),
        _.events.onCheckedChange --> draft.updater[Boolean](set)
      )
    )

  def number(label: String, min: Int)(get: A => Int, set: (A, Int) => A): HtmlElement =
    labelled(label, required = true)(
      StepInput(
        _.value := get(draft.now()).toDouble,
        _.min := min.toDouble,
        _.events.onChange.map(_.target.value.toInt) --> draft.updater[Int](set)
      )
    )

  /** One of the `options` (a value and its text). */
  def select[B](label: String, options: List[(B, String)], required: Boolean = true)(
      get: A => B,
      set: (A, B) => A
  ): HtmlElement =
    labelled(label, required)(
      Select(
        _.value := options.indexWhere(_._1 == get(draft.now())).toString,
        options.zipWithIndex.map { case ((_, text), index) =>
          Select.option(_.value := index.toString, text)
        },
        _.events.onChange
          .map(_.detail.selectedOption.maybeValue.flatMap(_.toIntOption).flatMap(options.lift))
          .collect { case Some((option, _)) => option } --> draft.updater[B](set)
      )
    )

  /** Some of the `options` (ids and their texts). */
  def several(label: String, placeholder: String, options: List[(String, String)])(
      get: A => List[String],
      set: (A, List[String]) => A
  ): HtmlElement =
    labelled(label, required = false)(
      MultiComboBox(
        _.placeholder := placeholder,
        _.selectedValues := get(draft.now()),
        options.map((id, text) => MultiComboBox.item(_.value := id, _.text := text)),
        _.events.onSelectionChange.map(_.target.selectedValues) --> draft.updater[List[String]](set)
      )
    )

  /** A text, or one of the `suggestions`. */
  def suggested(label: String, suggestions: List[String], required: Boolean = false)(
      get: A => String,
      set: (A, String) => A
  ): HtmlElement =
    labelled(label, required)(
      ComboBox(
        _.value := get(draft.now()),
        suggestions.map(suggestion => ComboBox.item(_.text := suggestion)),
        _.events.onInput.map(_.target.value) --> draft.updater[String](set),
        _.events.onChange.map(_.target.value) --> draft.updater[String](set)
      )
    )

  def date(
      label: String
  )(get: A => Option[LocalDate], set: (A, Option[LocalDate]) => A): HtmlElement =
    labelled(label, required = false)(
      DatePicker(
        _.valueFormat := "yyyy-MM-dd",
        _.displayFormat := "dd/MM/yyyy",
        _.value <-- draft.signal.map(get(_).fold("")(_.toString)),
        _.events.onChange.map(event => Try(LocalDate.parse(event.detail.value)).toOption) -->
          draft.updater[Option[LocalDate]](set)
      )
    )
}
