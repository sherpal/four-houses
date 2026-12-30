package fourhousescup.screens

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{
  ButtonDesign,
  IconName,
  MessageStripDesign,
  TitleLevel
}
import com.raquo.laminar.api.L.*

import fourhousescup.Clock
import fourhousescup.google.GoogleAuth
import fourhousescup.screens.settings.Fields
import fourhousescup.storage.FamilyStore
import models.History.{Filter, Who}
import models.sheets.Tables
import models.{ActionKind, Family, History, Operation, Scores}
import services.i18n.I18n

/** The operations, filtered, the most recent first (by day), each with a button to cancel it (or to
  * restore it, when cancelled by mistake).
  */
object HistoryScreen {

  private def i18n: I18n = I18n.current

  /** The operations shown at first, and added by "show more". */
  private val page = 50

  def apply(store: FamilyStore)(using ExecutionContext): HtmlElement =
    div(
      className := "content",
      // (the operations of the other devices)
      onMountCallback(_ => store.reload()),
      ParentChoice(store)(history(store))
    )

  private def history(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val filter = Var(
      Filter.all.copy(season = Scores.seasonOf(store.now().seasons, Clock.today()).map(_.id))
    )
    val limit = Var(page)
    val busy  = Var(Set.empty[String])
    val error = Var(Option.empty[String])

    /** Cancels (or restores) the operation. */
    def toggle(operation: Operation): Unit =
      store.parentNow().filter(_ => !busy.now().contains(operation.id)).foreach { parent =>
        busy.update(_ + operation.id)
        error.set(None)
        val changed =
          if operation.cancelled.isDefined then History.restore(operation)
          else History.cancel(operation, parent.id, Clock.now())
        store.save(Tables.operations, changed).onComplete { result =>
          busy.update(_ - operation.id)
          result match {
            case Success(_) | Failure(_: GoogleAuth.NotSignedIn) => ()
            case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
          }
        }
      }

    div(
      className := "history",
      Title(i18n.history),
      filters(store.now(), filter),
      filter.signal.changes --> (_ => limit.set(page)),
      ErrorStrip(error.signal),
      children <-- store.family
        .combineWith(filter.signal, limit.signal)
        .map((family, filter, count) =>
          History.operations(family, filter) match {
            case Nil =>
              List(
                MessageStrip(
                  _.design := MessageStripDesign.Information,
                  _.hideCloseButton := true,
                  i18n.noOperations
                )
              )
            case operations =>
              operations
                .take(count)
                .groupBy(_.at.toLocalDate)
                .toList
                .sortBy((day, _) => -day.toEpochDay)
                .map((day, operations) =>
                  div(
                    className := "history-day",
                    Title(_.level := TitleLevel.H5, i18n.day(day)),
                    operations.map(row(family, _, busy.signal, toggle))
                  )
                ) ++
                Option
                  .when(operations.size > count)(
                    div(
                      className := "row",
                      Button(
                        i18n.showMore,
                        _.events.onClick --> (_ => limit.update(_ + page))
                      )
                    )
                  )
                  .toList
          }
        )
    )
  }

  private def filters(family: Family, filter: Var[Filter]): HtmlElement = {
    val fields = Fields(filter)
    val who: List[(Option[Who], String)] =
      (None -> i18n.everyone) ::
        family.members.map(member =>
          Some(Who.Member(member.id)) -> s"${member.avatar} ${member.firstName}"
        ) ++
        family.houses.map(house => Some(Who.House(house.id)) -> s"${house.crest} ${house.name}")
    val seasons: List[(Option[String], String)] =
      (None -> i18n.allSeasons) ::
        family.seasons.sortBy(-_.start.toEpochDay).map(season => Some(season.id) -> season.name)
    val kinds: List[(Option[ActionKind], String)] = List(
      None                  -> i18n.allKinds,
      Some(ActionKind.Gain) -> i18n.gains,
      Some(ActionKind.Loss) -> i18n.losses
    )

    div(
      className := "history-filters",
      fields.select(i18n.whose, who, required = false)(
        _.who,
        (filter, who) => filter.copy(who = who)
      ),
      fields.select(i18n.season, seasons, required = false)(
        _.season,
        (filter, season) => filter.copy(season = season)
      ),
      fields.select(i18n.actionKindLabel, kinds, required = false)(
        _.kind,
        (filter, kind) => filter.copy(kind = kind)
      ),
      fields.switch(i18n.showCancelled)(
        _.cancelled,
        (filter, cancelled) => filter.copy(cancelled = cancelled)
      )
    )
  }

  private def row(
      family: Family,
      operation: Operation,
      busy: Signal[Set[String]],
      toggle: Operation => Unit
  ): HtmlElement = {
    def name(member: String): String =
      family.member(member).fold(member)(member => s"${member.avatar} ${member.firstName}")
    val house = operation.house.flatMap(family.house)
    val who = operation.member.fold(house.fold("")(house => s"${house.crest} ${house.name}"))(name)
    val pictogram = operation.action
      .flatMap(id => family.actions.find(_.id == id))
      .fold("")(action => s"${action.pictogram} ")
    val details = List(
      operation.member match {
        case None => Some(i18n.directlyToHouse)
        case Some(_) if !operation.countsForHouse => Some(i18n.notForHouse)
        case Some(_) => house.map(_.name)
      },
      Some(i18n.byParent(name(operation.by))),
      Option(operation.comment).filter(_.nonEmpty).map(comment => s"« $comment »")
    ).flatten
    val cancelled = operation.cancelled.isDefined

    div(
      className := (if cancelled then "history-row cancelled" else "history-row"),
      div(className := "history-time", i18n.time(operation.at)),
      div(
        className := "history-main",
        div(className := "history-what", s"$who · $pictogram${operation.reason}"),
        div(className := "history-details", details.mkString(" · ")),
        operation.cancelled.map(cancellation =>
          div(
            className := "history-details",
            i18n.cancelledOn(cancellation.at, name(cancellation.by))
          )
        )
      ),
      div(
        className := s"history-points ${if operation.points < 0 then "loss" else "gain"}",
        i18n.signedPoints(operation.points)
      ),
      Button(
        _.design := ButtonDesign.Transparent,
        _.icon := (if cancelled then IconName.redo else IconName.undo),
        if cancelled then i18n.restore else i18n.cancel,
        _.disabled <-- busy.map(_.contains(operation.id)),
        _.events.onClick --> (_ => toggle(operation))
      )
    )
  }
}
