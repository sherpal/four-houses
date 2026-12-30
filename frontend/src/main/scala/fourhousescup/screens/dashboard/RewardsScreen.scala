package fourhousescup.screens.dashboard

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.laminar.api.L.*

import fourhousescup.google.GoogleAuth
import fourhousescup.screens.{ErrorStrip, ParentArea, ParentChoice}
import fourhousescup.storage.FamilyStore
import fourhousescup.{Clock, Route, Router}
import models.RewardPaths.{Path, Status, Step}
import models.sheets.Tables
import models.{Dashboard, Family, Member, Reward, RewardPaths, Scores, Unlock}
import services.i18n.I18n

/** A child's path to their rewards ("Mon parcours de récompenses"), for the children (in the
  * castle): the rewards of the season on a path, the child on it, and the rewards won waiting to be
  * used. A parent marks a reward as used (behind the parental PIN).
  */
object RewardsScreen {

  private def i18n: I18n = I18n.current

  /** The unlock a parent marks as used (or not used anymore, `use` false). */
  private final case class Marking(unlock: Unlock, reward: Reward, member: Member, use: Boolean)

  def apply(store: FamilyStore, member: Option[String])(using ExecutionContext): HtmlElement = {
    val marking = Var(Option.empty[Marking])

    div(
      className := "castle rewards-page",
      // (the points given on the other devices, and the rewards they unlocked)
      onMountCallback(_ => store.reload()),
      div(
        className := "rewards-header",
        Button(
          _.design := ButtonDesign.Transparent,
          _.icon := IconName.`nav-back`,
          i18n.castle,
          _.events.onClick --> (_ => Router.go(Route.Home))
        ),
        h1(className := "castle-title", i18n.rewardPathTitle)
      ),
      div(
        className := "rewards-children",
        children <-- store.family
          .map(Dashboard.progressing)
          .map(_.map { child =>
            button(
              className := (if member.contains(child.id) then "child selected" else "child"),
              tpe := "button",
              span(className := "child-avatar", child.avatar),
              span(child.firstName),
              onClick --> (_ => Router.go(Route.Rewards(Some(child.id))))
            )
          })
      ),
      child <-- store.family.map { family =>
        member.flatMap(family.member).filter(_.rewards) match {
          case None =>
            div(
              className := "parchment rewards-choose",
              member.fold(i18n.whoAreYou)(_ => i18n.noRewardsFor)
            )
          case Some(member) =>
            val season = Scores.seasonOf(family.seasons, Clock.today())
            path(family, member, RewardPaths.path(family, member, season), marking.writer)
        }
      },
      useDialog(store, marking)
    )
  }

  private def path(
      family: Family,
      member: Member,
      path: Path,
      mark: Observer[Option[Marking]]
  ): HtmlElement = {
    def markButton(step: Step, unlock: Unlock, use: Boolean): HtmlElement =
      Button(
        _.design := (if use then ButtonDesign.Emphasized else ButtonDesign.Transparent),
        _.icon := (if use then IconName.accept else IconName.undo),
        if use then i18n.markUsed else i18n.unmarkUsed,
        _.events.onClick.mapTo(Some(Marking(unlock, step.reward, member, use))) --> mark
      )

    div(
      className := "parchment path",
      div(
        className := "path-header",
        div(className := "path-avatar", member.avatar),
        div(
          h2(member.firstName),
          div(className := "path-points", i18n.pointsEarned(path.points)),
          div(i18n.rewardsUnlocked(path.unlocked)),
          div(
            className := "path-next",
            path.next.fold(i18n.allRewardsReached)(next =>
              i18n.pointsBefore(path.missing.getOrElse(0), s"${next.illustration} ${next.name}")
            )
          )
        )
      ),
      div(className := "path-start", s"🚩 ${i18n.pathStart}"),
      path.steps.zipWithIndex.map { (step, index) =>
        val previous = if index == 0 then 0 else path.steps(index - 1).reward.threshold
        val fill =
          ((path.points - previous).toDouble / (step.reward.threshold - previous).max(1))
            .max(0)
            .min(1)
        // (the child is on the segment they walk)
        val here = path.points >= previous && path.points < step.reward.threshold
        val (statusClass, status, action) = step.status match {
          case Status.Locked =>
            (
              "locked",
              s"🔒 ${if path.next.contains(step.reward) then i18n.morePoints(path.missing.getOrElse(0))
              else i18n.toUnlock}",
              None
            )
          case Status.Waiting(unlock) =>
            ("waiting", s"🎁 ${i18n.waitingToUse}", Some(markButton(step, unlock, use = true)))
          case Status.Used(unlock) =>
            (
              "used",
              s"✅ ${unlock.used.fold("")(use => i18n.usedOn(use.on))}",
              Some(markButton(step, unlock, use = false))
            )
        }

        div(
          className := s"path-step $statusClass",
          div(
            className := "path-rail",
            div(
              className := "path-segment",
              div(className := "path-fill", styleProp("height") := s"${fill * 100}%"),
              Option.when(here)(
                div(
                  className := "path-marker",
                  styleProp("top") := s"${fill * 100}%",
                  member.avatar
                )
              )
            ),
            div(className := "path-node", step.reward.illustration)
          ),
          div(
            className := "path-info",
            div(className := "path-threshold", i18n.pointsCount(step.reward.threshold)),
            div(className := "path-name", step.reward.name),
            div(className := "path-status", status),
            step.wonIn.map(season => div(className := "path-won", i18n.wonIn(season.name))),
            Option.unless(step.reward.renewable)(div(className := "path-won", i18n.onlyOnce)),
            action
          )
        )
      },
      Option.when(path.waiting.nonEmpty)(
        div(
          className := "path-waiting",
          h2(i18n.stillToUse),
          path.waiting.map { (unlock, reward) =>
            div(
              className := "good-action",
              span(className := "good-action-icon", reward.illustration),
              div(
                className := "good-action-main",
                div(reward.name),
                div(
                  className := "good-action-when",
                  family.season(unlock.season).fold("")(season => i18n.wonIn(season.name))
                )
              ),
              markButton(Step(reward, Status.Waiting(unlock), None), unlock, use = true)
            )
          }
        )
      )
    )
  }

  /** Marking a reward as used (or not), by a parent: behind the PIN, and the device's parent. */
  private def useDialog(store: FamilyStore, marking: Var[Option[Marking]])(using
      ExecutionContext
  ): HtmlElement = {
    val busy  = Var(false)
    val error = Var(Option.empty[String])

    def save(current: Marking): Unit =
      store.parentNow().filter(_ => !busy.now()).foreach { parent =>
        busy.set(true)
        error.set(None)
        val unlock =
          if current.use then RewardPaths.use(current.unlock, parent.id, Clock.today())
          else RewardPaths.unuse(current.unlock)
        store.save(Tables.unlocks, unlock).onComplete { result =>
          busy.set(false)
          result match {
            case Success(_) | Failure(_: GoogleAuth.NotSignedIn) => marking.set(None)
            case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
          }
        }
      }

    Dialog(
      _.open <-- marking.signal.map(_.isDefined),
      _.headerText <-- marking.signal.map(
        _.fold("")(marking => s"${marking.reward.illustration} ${marking.reward.name}")
      ),
      marking.signal.changes --> (_ => error.set(None)),
      child.maybe <-- marking.signal.map(_.map { current =>
        div(
          className := "form",
          ParentArea(store)(
            ParentChoice(store)(
              div(
                className := "form",
                Text(
                  if current.use then
                    i18n.markUsedQuestion(current.member.firstName, current.reward.name)
                  else i18n.unmarkUsedQuestion(current.member.firstName, current.reward.name)
                ),
                ErrorStrip(error.signal),
                div(
                  className := "row",
                  Button(
                    _.design := ButtonDesign.Emphasized,
                    _.disabled <-- busy.signal,
                    i18n.validate,
                    _.events.onClick --> (_ => save(current))
                  )
                )
              )
            )
          )
        )
      }),
      _.events.onClose --> (_ => marking.set(None)),
      _.slots.footer := div(
        className := "dialog-footer",
        Button(
          _.design := ButtonDesign.Transparent,
          i18n.close,
          _.events.onClick --> (_ => marking.set(None))
        )
      )
    )
  }
}
