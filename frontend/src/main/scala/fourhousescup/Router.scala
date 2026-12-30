package fourhousescup

import com.raquo.laminar.api.L.*
import org.scalajs.dom

/** The pages of the app, in the hash of the URL (so that the browser's back button works). */
enum Route(val hash: String) {
  case Home extends Route("")
  case Points extends Route("#/points")
  case History extends Route("#/historique")
  case Settings extends Route("#/reglages")
}

object Router {

  private def current(): Route =
    Route.values.find(_.hash == dom.window.location.hash).getOrElse(Route.Home)

  val page: Signal[Route] =
    windowEvents(_.onHashChange).map(_ => current()).toSignal(current()).distinct

  def go(page: Route): Unit = dom.window.location.hash = page.hash
}
