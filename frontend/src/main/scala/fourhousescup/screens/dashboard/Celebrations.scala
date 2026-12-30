package fourhousescup.screens.dashboard

import scala.scalajs.js
import scala.util.Random

import com.raquo.laminar.api.L.*

/** The messages of the dashboard ("10 points pour Lexir ! Bravo Ézéchiel !"), one after the other,
  * over everything: a `special` one (a reward reached) stays longer, with confetti. A tap hides it.
  */
final class Celebrations {
  import Celebrations.*

  private val queue = Var(List.empty[(Int, Celebration)])

  def show(celebration: Celebration): Unit = queue.update(_ :+ (Random.nextInt() -> celebration))

  private def done(key: Int): Unit = queue.update(_.filterNot(_._1 == key))

  val element: HtmlElement = div(
    className := "celebrations",
    child.maybe <-- queue.signal
      .map(_.headOption)
      .distinct
      .map(_.map { (key, celebration) =>
        div(
          className := (if celebration.special then "celebration special" else "celebration"),
          onMountCallback(_ =>
            js.timers.setTimeout(if celebration.special then 7000 else 4000)(done(key)): Unit
          ),
          onClick --> (_ => done(key)),
          Option.when(celebration.special)(
            div(
              className := "confetti",
              List.fill(40)(
                span(
                  styleProp("left") := s"${Random.nextInt(100)}%",
                  styleProp("animation-delay") := s"${Random.nextDouble() * 1.5}s",
                  styleProp("background") := colours(Random.nextInt(colours.size))
                )
              )
            )
          ),
          div(
            className := "celebration-card",
            div(className := "celebration-icon", celebration.icon),
            div(className := "celebration-text", celebration.text)
          )
        )
      })
  )
}

object Celebrations {

  final case class Celebration(icon: String, text: String, special: Boolean)

  private val colours = Vector("#f6d27a", "#e2574c", "#4a90d9", "#5cb85c", "#b07cd8", "#ffffff")
}
