package fourhousescup.screens.dashboard

import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

import scala.scalajs.js
import scala.util.{Random, Try}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.airstream.web.DomEventStream
import com.raquo.laminar.api.L.*
import org.scalajs.dom

import fourhousescup.storage.{FamilyStore, LocalStorage}
import fourhousescup.{Clock, Route, Router}
import models.{Dashboard, Family, House, Member, Operation, Scores, Season, Seasons}
import services.i18n.I18n

/** The great hall of the castle, for the whole family (on a tablet, in full screen): the houses'
  * banners and hourglasses, the children's way to their rewards, and the last good actions. It
  * reads the spreadsheet again every 30 seconds, and celebrates the points given since it last
  * looked (on this device): gems fall in the hourglass, the scores count up, and a message says
  * bravo (and more for a reward reached).
  */
object DashboardScreen {

  private def i18n: I18n = I18n.current

  private val pollEvery = 30000

  /** The operations celebrated at most at once (e.g. when the tablet wakes up after a day). */
  private val celebratedAtMost = 5

  /** Until when the operations were seen (celebrated) on this device. */
  private val seenKey = "dashboard-seen-until"

  /** The closed seasons whose cup was celebrated on this device. */
  private val cupsKey = "dashboard-cups-seen"

  /** How long a cup is celebrated after its season closed. */
  private val cupsFor = 3L

  /** Gems falling in a house's hourglass. */
  private final case class Drop(id: Int, house: String, left: Double, delay: Double)

  def apply(store: FamilyStore): HtmlElement = {
    val drops       = Var(List.empty[Drop])
    val celebration = Celebrations()
    val fullScreen  = Var(false)

    // the operations seen: those until the last visit (all of them, on the first one)
    var seen = Option.empty[Set[String]]

    def look(family: Family): Unit = {
      val seenIds = seen.getOrElse {
        val until =
          LocalStorage.read[String](seenKey).flatMap(at => Try(LocalDateTime.parse(at)).toOption)
        family.operations
          .filter(operation => until.forall(!operation.at.isAfter(_)))
          .map(_.id)
          .toSet
      }
      val fresh = family.operations.filterNot(operation => seenIds(operation.id))
      Scores.seasonOf(family.seasons, Clock.today()).foreach { season =>
        val before =
          family.copy(operations = family.operations.filter(operation => seenIds(operation.id)))
        celebrate(family, season, fresh, Dashboard.newlyReached(before, family, season))
      }
      seen = Some(seenIds ++ fresh.map(_.id))
      celebrateCups(family)
      family.operations
        .map(_.at)
        .maxByOption(at => (at.toLocalDate.toEpochDay, at.toLocalTime.toSecondOfDay))
        .foreach(at => LocalStorage.write(seenKey, at.toString))
    }

    def celebrate(
        family: Family,
        season: Season,
        fresh: List[Operation],
        rewards: List[(Member, models.Reward)]
    ): Unit = {
      val celebrated = fresh
        .filter(operation =>
          operation.cancelled.isEmpty && operation.points > 0 && season.contains(
            operation.at.toLocalDate
          )
        )
        .sortWith((first, second) => first.at.isBefore(second.at))
        .takeRight(celebratedAtMost)
      val newDrops = celebrated.flatMap(operation =>
        operation.house.filter(_ => operation.countsForHouse).toList.flatMap { house =>
          List.fill((operation.points / 5).max(3).min(12))(
            Drop(Random.nextInt(), house, 40 + Random.nextDouble() * 20, Random.nextDouble() * 1.2)
          )
        }
      )
      if newDrops.nonEmpty && !Counter.reducedMotion then {
        drops.update(_ ++ newDrops)
        js.timers.setTimeout(3500)(drops.update(_.filterNot(newDrops.contains))): Unit
      }
      celebrated.foreach(operation =>
        celebration.show(
          Celebrations.Celebration(
            operation.member.flatMap(family.member).fold("⭐")(_.avatar),
            i18n.cheer(
              operation.points,
              operation.house.flatMap(family.house).map(_.name),
              operation.member.flatMap(family.member).map(_.firstName)
            ),
            special = false
          )
        )
      )
      rewards.foreach((member, reward) =>
        celebration.show(
          Celebrations.Celebration(
            reward.illustration,
            i18n.rewardReached(member.firstName, reward.name),
            special = true
          )
        )
      )
    }

    /** The cups of the seasons closed lately, once per device. */
    def celebrateCups(family: Family): Unit = {
      val celebrated = LocalStorage.read[List[String]](cupsKey).getOrElse(Nil).toSet
      val since      = Clock.today().minusDays(cupsFor)
      val cups = family.seasons.filter(season =>
        !celebrated(season.id) &&
          season.result.exists(result =>
            result.winners.nonEmpty && !result.closedOn.isBefore(since)
          )
      )
      cups.foreach(season =>
        celebration.show(
          Celebrations.Celebration(
            "🏆",
            i18n.cupWon(
              season.result.toList.flatMap(_.winners).flatMap(family.house).map(_.name),
              season.name,
              season.prize
            ),
            special = true
          )
        )
      )
      if cups.nonEmpty then LocalStorage.write(cupsKey, (celebrated ++ cups.map(_.id)).toList)
    }

    def toggleFullScreen(): Unit = {
      val document = dom.document.asInstanceOf[js.Dynamic]
      if js.isUndefined(document.fullscreenElement) || document.fullscreenElement == null then {
        document.documentElement.requestFullscreen().asInstanceOf[js.UndefOr[js.Promise[Unit]]]
        // (the tablet stays awake, where the browser can)
        val navigator = dom.window.navigator.asInstanceOf[js.Dynamic]
        if !js.isUndefined(navigator.wakeLock) then
          navigator.wakeLock
            .request("screen")
            .asInstanceOf[js.Promise[js.Any]]
            .`catch`(_ => ()): Unit
      } else document.exitFullscreen(): Unit
    }

    div(
      className := "castle",
      EventStream.periodic(pollEvery) --> (_ => store.reload()),
      store.family --> look,
      DomEventStream[dom.Event](dom.document, "fullscreenchange") --> (_ =>
        fullScreen.set(dom.document.asInstanceOf[js.Dynamic].fullscreenElement != null)
      ),
      div(
        className := "castle-header",
        span(className := "torch", "🔥"),
        div(
          className := "castle-title-block",
          h1(className := "castle-title", i18n.cupTitle),
          div(
            className := "castle-season",
            child.text <-- store.family.map(family =>
              Scores
                .seasonOf(family.seasons, Clock.today())
                .fold(noSeason(family))(season =>
                  s"${season.name} · ${i18n.daysLeft(ChronoUnit.DAYS.between(Clock.today(), season.end).toInt)}"
                )
            )
          )
        ),
        span(className := "torch", "🔥"),
        div(
          className := "castle-buttons",
          Button(
            className := "castle-give",
            _.design := ButtonDesign.Transparent,
            _.icon := IconName.`add-favorite`,
            _.tooltip := i18n.givePoints,
            _.events.onClick --> (_ => Router.go(Route.Points))
          ),
          Button(
            _.design := ButtonDesign.Transparent,
            _.icon <-- fullScreen.signal.map(
              if _ then IconName.`exit-full-screen` else IconName.`full-screen`
            ),
            _.tooltip <-- fullScreen.signal.map(if _ then i18n.exitFullScreen else i18n.fullScreen),
            _.events.onClick --> (_ => toggleFullScreen())
          )
        )
      ),
      child <-- store.family
        .map(family => Scores.seasonOf(family.seasons, Clock.today()).map(_.id))
        .distinct
        .map {
          case None => div()
          case Some(_) => hall(store, drops.signal)
        },
      celebration.element
    )
  }

  /** The houses, the children and the last good actions of the current season. */
  private def hall(store: FamilyStore, drops: Signal[List[Drop]]): HtmlElement = {
    val season: Signal[Option[Season]] =
      store.family.map(family => Scores.seasonOf(family.seasons, Clock.today()))
    val standings = store.family.combineWith(season).map {
      case (family, Some(season)) => Scores.standings(family, season)
      case (_, None) => Nil
    }
    val scale = standings.map(standings => Dashboard.hourglassScale(standings.map(_.points)))

    div(
      className := "castle-hall",
      div(
        className := "banners",
        // (keyed by the whole house: a banner is drawn again when its house changes)
        children <-- store.family.map(_.houses.filter(_.active)).split(identity) { (house, _, _) =>
          val id       = house.id
          val standing = standings.map(_.find(_.house.id == id))
          val cups     = store.family.map(Seasons.cups(_).getOrElse(id, 0))
          val points   = standing.map(_.fold(0)(_.points))
          banner(
            house,
            cups,
            standing.map(_.fold(0)(_.rank)),
            points,
            points.combineWith(scale).map((points, scale) => points.toDouble / scale),
            drops.map(_.filter(_.house == id))
          )
        }
      ),
      div(
        className := "castle-panels",
        div(
          className := "parchment",
          h2(i18n.individualProgress),
          children <-- store.family.combineWith(season).map {
            case (family, Some(season)) =>
              Dashboard.progressing(family).map(progress(family, season, _))
            case _ => Nil
          }
        ),
        div(
          className := "parchment",
          h2(i18n.lastGoodActions),
          children <-- store.family.combineWith(season).map {
            case (family, Some(season)) =>
              Dashboard.lastGoodActions(family, season, 6) match {
                case Nil => List(div(className := "parchment-empty", i18n.noGoodActionsYet))
                case operations => operations.map(goodAction(family, _))
              }
            case _ => Nil
          }
        )
      )
    )
  }

  /** No season running: the last cup, if any. */
  private def noSeason(family: Family): String =
    family.seasons
      .filter(_.result.exists(_.winners.nonEmpty))
      .maxByOption(_.end.toEpochDay)
      .fold(i18n.noSeason)(season =>
        s"${i18n.noSeason} ${i18n
          .lastCup(season.result.toList.flatMap(_.winners).flatMap(family.house).map(_.name), season.name)}"
      )

  private def banner(
      house: House,
      cups: Signal[Int],
      rank: Signal[Int],
      points: Signal[Int],
      fill: Signal[Double],
      drops: Signal[List[Drop]]
  ): HtmlElement =
    div(
      className := "banner-pole",
      styleProp("--house-main") := house.mainColour,
      styleProp("--house-second") := house.secondColour,
      div(className := "banner-rod"),
      div(
        className := "banner",
        div(
          className := "banner-rank",
          // (no medals before the first points)
          child.text <-- rank.combineWith(points).map {
            case (_, 0) => ""
            case (1, _) => "🥇"
            case (2, _) => "🥈"
            case (3, _) => "🥉"
            case (rank, _) => i18n.rank(rank)
          }
        ),
        div(className := "banner-crest", house.crest),
        div(className := "banner-name", house.name),
        // (as many cups as won, for those who cannot read yet; a number beyond 5)
        div(
          className := "banner-cups",
          child.text <-- cups.map {
            case cups if cups <= 5 => "🏆" * cups
            case cups => s"🏆 × $cups"
          }
        ),
        Option.when(house.motto.nonEmpty)(div(className := "banner-motto", house.motto)),
        Hourglass(
          house,
          fill,
          div(
            className := "drops",
            children <-- drops.split(_.id)((_, drop, _) =>
              span(
                className := "drop",
                styleProp("left") := s"${drop.left}%",
                styleProp("animation-delay") := s"${drop.delay}s",
                styleProp("--land") <-- fill.map(fill => s"${Hourglass.landing(fill)}%")
              )
            )
          )
        ),
        div(className := "banner-points", Counter(points)),
        Option.when(house.mascot.nonEmpty)(div(className := "banner-mascot", house.mascot))
      )
    )

  private def progress(family: Family, season: Season, member: Member): HtmlElement = {
    val score  = Scores.memberPoints(family, season, member.id)
    val reward = Scores.rewardProgress(family, season, member)
    val house  = member.house.flatMap(family.house)

    div(
      className := "progress",
      house.map(house => styleProp("--house-main") := house.mainColour),
      onClick --> (_ => Router.go(Route.Rewards(Some(member.id)))),
      div(className := "progress-avatar", member.avatar),
      div(
        className := "progress-main",
        div(
          className := "progress-name",
          span(member.firstName),
          span(className := "progress-score", i18n.pointsCount(score))
        ),
        reward.map { progress =>
          div(
            className := "progress-reward",
            div(
              className := "progress-bar",
              div(
                className := "progress-fill",
                styleProp("width") := s"${progress.next
                  .fold(100.0)(next => (progress.points.toDouble / next.threshold * 100).min(100))}%"
              )
            ),
            div(
              className := "progress-next",
              progress.reached.map(_.illustration).mkString,
              " ",
              progress.next.fold(i18n.allRewardsReached)(next =>
                s"${progress.points} / ${next.threshold} → ${next.illustration}"
              )
            )
          )
        }
      )
    )
  }

  private def goodAction(family: Family, operation: Operation): HtmlElement = {
    val member    = operation.member.flatMap(family.member)
    val pictogram = operation.action.flatMap(id => family.actions.find(_.id == id)).map(_.pictogram)

    div(
      className := "good-action",
      span(className := "good-action-icon", pictogram.getOrElse("⭐")),
      div(
        className := "good-action-main",
        div(
          member.fold(operation.house.flatMap(family.house).fold("")(_.name))(member =>
            s"${member.avatar} ${member.firstName}"
          ),
          " · ",
          operation.reason
        ),
        div(className := "good-action-when", i18n.when(operation.at, Clock.today()))
      ),
      span(className := "good-action-points", i18n.signedPoints(operation.points))
    )
  }
}
