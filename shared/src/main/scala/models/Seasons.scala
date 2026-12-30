package models

import java.time.LocalDate
import java.time.temporal.ChronoUnit

import services.i18n.I18n

/** The seasons of the cup: their lengths and names, their closing (the cup goes to the house with
  * the most points), and the next one, once the last one ended (so that the parents have nothing to
  * do).
  */
object Seasons {

  /** The last day of a season of this length starting on `start` (a custom one keeps `end`). */
  def end(start: LocalDate, length: SeasonLength, end: LocalDate): LocalDate = length match {
    case SeasonLength.Week => start.plusDays(6)
    case SeasonLength.Month => start.plusMonths(1).minusDays(1)
    case SeasonLength.Quarter => start.plusMonths(3).minusDays(1)
    case SeasonLength.Custom => end
  }

  /** The length of a season read without one: a month when it is a calendar month. */
  def lengthOf(start: LocalDate, end: LocalDate): SeasonLength =
    if start.getDayOfMonth == 1 && end == start.plusMonths(1).minusDays(1) then SeasonLength.Month
    else SeasonLength.Custom

  /** The season from `start` (to `end`, for a custom one), named after its dates. */
  def season(
      start: LocalDate,
      length: SeasonLength,
      end: LocalDate,
      participants: List[String],
      taken: Set[String]
  ): Season = {
    val last = Seasons.end(start, length, end)
    val name = I18n.current.seasonName(start, last, length)
    Season(Ids.readable(name, taken), name, start, last, participants, "", length)
  }

  /** The season's result, as of now (its scores and winners). */
  def close(family: Family, season: Season, today: LocalDate): Season = {
    val standings = Scores.standings(family, season)
    val winners   = standings.filter(standing => standing.rank == 1 && standing.points > 0)
    season.copy(result =
      Some(
        SeasonResult(
          today,
          winners.map(_.house.id),
          standings.map(standing => standing.house.id -> standing.points)
        )
      )
    )
  }

  /** The seasons that ended, but are not closed yet. */
  def toClose(family: Family, today: LocalDate): List[Season] =
    family.seasons.filter(season => season.result.isEmpty && season.end.isBefore(today))

  /** The season to start (when the family chains them, and none is running): after the last one, as
    * long as it, with its participants; the one of today if the app was not opened for a while.
    */
  def next(family: Family, today: LocalDate): Option[Season] =
    Option
      .when(family.settings.chainSeasons && Scores.seasonOf(family.seasons, today).isEmpty)(
        family.seasons.maxByOption(_.end.toEpochDay)
      )
      .flatten
      .filter(_.end.isBefore(today))
      .map { last =>
        val days = ChronoUnit.DAYS.between(last.start, last.end)
        def after(season: Season): Season = {
          val start = season.end.plusDays(1)
          season.copy(start = start, end = end(start, last.length, start.plusDays(days)))
        }
        val current = Iterator.iterate(after(last))(after).find(!_.end.isBefore(today)).get
        season(
          current.start,
          last.length,
          current.end,
          last.participants,
          family.seasons.map(_.id).toSet
        )
      }

  /** The cups won by each house (in the closed seasons). */
  def cups(family: Family): Map[String, Int] =
    family.seasons
      .flatMap(_.result.toList.flatMap(_.winners))
      .groupMapReduce(identity)(_ => 1)(_ + _)
}
