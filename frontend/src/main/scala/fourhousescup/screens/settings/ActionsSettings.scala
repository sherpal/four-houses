package fourhousescup.screens.settings

import scala.concurrent.ExecutionContext

import com.raquo.laminar.api.L.*

import fourhousescup.storage.FamilyStore
import models.sheets.Tables
import models.{Action, ActionKind, Frequency, Ids, Period}
import services.i18n.I18n

object ActionsSettings {

  private val pictograms = List(
    "🧽",
    "🧹",
    "🧸",
    "📚",
    "🧦",
    "🗑️",
    "🍽️",
    "🛏️",
    "👕",
    "🧺",
    "🎒",
    "🪥",
    "☀️",
    "🌙",
    "🤝",
    "🤗",
    "💪",
    "✅",
    "⭐",
    "💔",
    "✋"
  )

  private val frequencies: List[Option[Frequency]] = None :: List(
    Frequency(1, Period.Day),
    Frequency(2, Period.Day),
    Frequency(1, Period.Week),
    Frequency(2, Period.Week),
    Frequency(3, Period.Week)
  ).map(Some(_))

  def apply(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val i18n = I18n.current

    ListEditor[Action](
      store,
      Tables.actions,
      i18n.addAction,
      action =>
        ListEditor.Item(
          s"${action.pictogram} ${action.label}",
          action.category,
          if action.active then i18n.signedPoints(action.signedPoints)
          else i18n.inactive(feminine = true),
          inactive = !action.active
        ),
      () => Action("", "", pictograms.head, "", "", 10, ActionKind.Gain, Nil, None, active = true),
      (action, family) =>
        action.copy(id = Ids.readable(action.label, family.actions.map(_.id).toSet)),
      draft => {
        val fields = Fields(draft)
        val family = store.now()
        List(
          fields.text(i18n.actionLabel, required = true)(
            _.label,
            (action, label) => action.copy(label = label)
          ),
          fields.emoji(i18n.pictogram, pictograms)(
            _.pictogram,
            (action, pictogram) => action.copy(pictogram = pictogram)
          ),
          fields
            .suggested(i18n.category, family.actions.map(_.category).filter(_.nonEmpty).distinct)(
              _.category,
              (action, category) => action.copy(category = category)
            ),
          div(
            className := "row",
            fields.select(
              i18n.actionKindLabel,
              ActionKind.values.toList.map(kind => kind -> i18n.actionKind(kind))
            )(
              _.kind,
              (action, kind) => action.copy(kind = kind)
            ),
            fields.number(i18n.points, min = 1)(
              _.points,
              (action, points) => action.copy(points = points)
            )
          ),
          fields.text(i18n.description)(
            _.description,
            (action, text) => action.copy(description = text)
          ),
          fields.several(
            i18n.membersWhoCan,
            i18n.everyone,
            family.members
              .filter(_.active)
              .map(member => member.id -> s"${member.avatar} ${member.firstName}")
          )(_.members, (action, members) => action.copy(members = members)),
          fields.select(
            i18n.maxFrequency,
            frequencies.map(frequency => frequency -> i18n.frequency(frequency))
          )(
            _.maxFrequency,
            (action, frequency) => action.copy(maxFrequency = frequency)
          ),
          fields.switch(i18n.active(feminine = true))(
            _.active,
            (action, active) => action.copy(active = active)
          )
        )
      },
      action =>
        if action.label.trim.isEmpty then Some(i18n.nameRequired)
        else Option.when(action.points < 1)(i18n.positivePoints)
    )
  }
}
