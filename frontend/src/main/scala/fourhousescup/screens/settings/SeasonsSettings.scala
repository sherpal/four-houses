package fourhousescup.screens.settings

import java.time.LocalDate

import scala.concurrent.ExecutionContext

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.laminar.api.L.*

import fourhousescup.Clock
import fourhousescup.storage.FamilyStore
import models.sheets.Tables
import models.{Family, Ids, Season, SeasonLength, Seasons}
import services.i18n.I18n

/** The seasons of the cup: their dates (from a length, or custom ones), participants and prize, and
  * the result of the closed ones (which can be computed again, after a late correction).
  */
object SeasonsSettings {

  def apply(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val i18n = I18n.current

    /** The season with these dates: its name follows them, unless the parents chose another one. */
    def dated(season: Season, start: LocalDate, length: SeasonLength, end: LocalDate): Season = {
      val last = Seasons.end(start, length, end)
      val name =
        if season.name.trim.isEmpty ||
          season.name == i18n.seasonName(season.start, season.end, season.length)
        then i18n.seasonName(start, last, length)
        else season.name
      season.copy(name = name, start = start, end = last, length = length)
    }

    def status(family: Family, season: Season): String = {
      val today = Clock.today()
      season.result match {
        case Some(result) =>
          result.winners.flatMap(family.house) match {
            case Nil => i18n.noWinner
            case winners => s"🏆 ${i18n.and(winners.map(_.name))}"
          }
        case None if season.contains(today) => i18n.running
        case None if season.start.isAfter(today) => i18n.upcoming
        case None => i18n.ended
      }
    }

    ListEditor[Season](
      store,
      Tables.seasons,
      i18n.addSeason,
      season =>
        ListEditor.Item(
          season.name,
          i18n.fromTo(season.start, season.end),
          status(store.now(), season)
        ),
      () => {
        val seasons = store.now().seasons
        val start = seasons
          .maxByOption(_.end.toEpochDay)
          .map(_.end.plusDays(1))
          .getOrElse(Clock.today().withDayOfMonth(1))
        Seasons.season(start, SeasonLength.Month, start, Nil, Set.empty).copy(id = "")
      },
      (season, family) =>
        season.copy(id = Ids.readable(season.name, family.seasons.map(_.id).toSet)),
      draft => {
        val fields = Fields(draft)
        List(
          fields.text(i18n.seasonNameLabel, required = true)(
            _.name,
            (season, name) => season.copy(name = name)
          ),
          div(
            className := "row",
            fields.date(i18n.start)(
              season => Some(season.start),
              (season, start) => start.fold(season)(dated(season, _, season.length, season.end))
            ),
            fields.select(
              i18n.length,
              SeasonLength.values.toList.map(length => length -> i18n.seasonLength(length))
            )(
              _.length,
              (season, length) => dated(season, season.start, length, season.end)
            )
          ),
          fields.date(i18n.end)(
            season => Some(season.end),
            // (another end than the length's makes a custom season)
            (season, end) =>
              end.fold(season)(end =>
                if end == season.end then season
                else dated(season, season.start, SeasonLength.Custom, end)
              )
          ),
          fields.several(
            i18n.participants,
            i18n.everyone,
            store
              .now()
              .members
              .filter(_.active)
              .map(member => member.id -> s"${member.avatar} ${member.firstName}")
          )(_.participants, (season, participants) => season.copy(participants = participants)),
          fields.text(i18n.seasonPrize)(_.prize, (season, prize) => season.copy(prize = prize)),
          div(
            child.maybe <-- draft.signal.map(_.result.map { result =>
              val family = store.now()
              div(
                className := "field",
                Label(_.showColon := true, i18n.result),
                Text(
                  result.points
                    .map((house, points) =>
                      s"${family.house(house).fold(house)(_.name)} : ${i18n.pointsCount(points)}"
                    )
                    .mkString(" · ")
                ),
                div(
                  className := "row",
                  Button(
                    _.design := ButtonDesign.Transparent,
                    _.icon := IconName.refresh,
                    i18n.computeAgain,
                    _.events.onClick --> (_ =>
                      draft.update(season => Seasons.close(store.now(), season, Clock.today()))
                    )
                  )
                )
              )
            })
          )
        )
      },
      season =>
        if season.name.trim.isEmpty then Some(i18n.nameRequired)
        else Option.when(season.end.isBefore(season.start))(i18n.endBeforeStart)
    )
  }
}
