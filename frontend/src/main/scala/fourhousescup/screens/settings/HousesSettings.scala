package fourhousescup.screens.settings

import scala.concurrent.ExecutionContext

import com.raquo.laminar.api.L.*

import fourhousescup.storage.FamilyStore
import models.sheets.Tables
import models.{House, Ids}
import services.i18n.I18n

object HousesSettings {

  private val crests =
    List(
      "🛡️",
      "🦁",
      "🦅",
      "🐉",
      "🦉",
      "🐍",
      "🦡",
      "🐺",
      "🦊",
      "🐻",
      "🐓",
      "🐒",
      "🦄",
      "⚔️",
      "👑",
      "⭐",
      "🔥",
      "🌊",
      "🌳",
      "⚡"
    )

  def apply(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val i18n = I18n.current

    ListEditor[House](
      store,
      Tables.houses,
      i18n.addHouse,
      house =>
        ListEditor.Item(
          s"${house.crest} ${house.name}",
          List(house.mascot, house.motto).filter(_.nonEmpty).mkString(" · "),
          if house.active then "" else i18n.inactive(feminine = true),
          inactive = !house.active
        ),
      () => House("", "", "#1565c0", "#ffd54f", crests.head, "", "", active = true),
      (house, family) => house.copy(id = Ids.readable(house.name, family.houses.map(_.id).toSet)),
      draft => {
        val fields = Fields(draft)
        List(
          fields.text(i18n.houseName, required = true)(
            _.name,
            (house, name) => house.copy(name = name)
          ),
          fields.emoji(i18n.crest, crests)(_.crest, (house, crest) => house.copy(crest = crest)),
          div(
            className := "row",
            fields.colour(i18n.mainColour)(
              _.mainColour,
              (house, colour) => house.copy(mainColour = colour)
            ),
            fields.colour(i18n.secondColour)(
              _.secondColour,
              (house, colour) => house.copy(secondColour = colour)
            )
          ),
          fields.text(i18n.mascot)(_.mascot, (house, mascot) => house.copy(mascot = mascot)),
          fields.text(i18n.motto)(_.motto, (house, motto) => house.copy(motto = motto)),
          fields.switch(i18n.active(feminine = true))(
            _.active,
            (house, active) => house.copy(active = active)
          )
        )
      },
      house => Option.when(house.name.trim.isEmpty)(i18n.nameRequired)
    )
  }
}
