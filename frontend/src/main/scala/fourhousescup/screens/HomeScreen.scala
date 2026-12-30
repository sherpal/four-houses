package fourhousescup.screens

import java.time.temporal.ChronoUnit

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName, MessageStripDesign}
import com.raquo.laminar.api.L.*

import fourhousescup.{Clock, Route, Router}
import fourhousescup.storage.FamilyStore
import models.{Family, Scores, Season}
import services.i18n.I18n

/** The ranking of the houses in the current season, and the points of the members (until the
  * dashboard of the castle replaces it).
  */
object HomeScreen {

  def apply(store: FamilyStore): HtmlElement = {
    val i18n = I18n.current

    div(
      className := "content",
      div(
        className := "row",
        Button(
          _.design := ButtonDesign.Emphasized,
          _.icon := IconName.`add-favorite`,
          i18n.givePoints,
          _.events.onClick --> (_ => Router.go(Route.Points))
        )
      ),
      child <-- store.family.map(family =>
        Scores.seasonOf(family.seasons, Clock.today()) match {
          case None =>
            MessageStrip(
              _.design := MessageStripDesign.Information,
              _.hideCloseButton := true,
              i18n.noSeason
            )
          case Some(season) => standings(family, season)
        }
      )
    )
  }

  private def standings(family: Family, season: Season): HtmlElement = {
    val i18n = I18n.current
    val left = ChronoUnit.DAYS.between(Clock.today(), season.end).toInt

    div(
      className := "home",
      Title(season.name),
      Text(i18n.daysLeft(left)),
      div(
        className := "houses",
        Scores.standings(family, season).map { standing =>
          val house = standing.house
          Card(
            className := "house-card",
            styleProp("--house-main") := house.mainColour,
            styleProp("--house-second") := house.secondColour,
            div(
              className := "card-content house-standing",
              div(className := "house-crest", house.crest),
              div(className := "house-name", s"${standing.rank}. ${house.name}"),
              div(className := "house-points", standing.points.toString),
              div(
                className := "house-members",
                family.members
                  .filter(member => member.active && member.house.contains(house.id))
                  .map(member =>
                    div(
                      s"${member.avatar} ${member.firstName} : ",
                      i18n.pointsCount(Scores.memberPoints(family, season, member.id))
                    )
                  )
              )
            )
          )
        }
      )
    )
  }
}
