package fourhousescup

import com.raquo.laminar.api.L.*
import org.scalajs.dom

/** The pages of the app, in the hash of the URL (so that the browser's back button works). */
enum Route {
  case Home, Points, History, Settings

  /** A member's path to their rewards (or the choice of the member). */
  case Rewards(member: Option[String])

  def hash: String = this match {
    case Home => ""
    case Points => "#/points"
    case History => "#/historique"
    case Settings => "#/reglages"
    case Rewards(member) => s"#/recompenses${member.fold("")(member => s"/$member")}"
  }
}

object Route {

  def of(hash: String): Route = hash match {
    case "#/points" => Points
    case "#/historique" => History
    case "#/reglages" => Settings
    case "#/recompenses" => Rewards(None)
    case s"#/recompenses/$member" if member.nonEmpty => Rewards(Some(member))
    case _ => Home
  }
}

object Router {

  private def current(): Route = Route.of(dom.window.location.hash)

  val page: Signal[Route] =
    windowEvents(_.onHashChange).map(_ => current()).toSignal(current()).distinct

  def go(page: Route): Unit = dom.window.location.hash = page.hash
}
