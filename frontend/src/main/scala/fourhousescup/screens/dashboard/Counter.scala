package fourhousescup.screens.dashboard

import com.raquo.laminar.api.L.*
import org.scalajs.dom

/** A number that counts up (or down) to each new value, instead of jumping to it. */
object Counter {

  private val duration = 1500.0

  /** Whether the user asked their device for less motion. */
  def reducedMotion: Boolean =
    dom.window.matchMedia("(prefers-reduced-motion: reduce)").matches

  def apply(value: Signal[Int]): HtmlElement = {
    val shown = Var(0.0)
    // (the first value is shown at once; each animation stops the one before)
    var started   = false
    var animation = 0

    def animate(to: Int): Unit = {
      animation += 1
      val current = animation
      val from    = shown.now()
      val start   = dom.window.performance.now()

      def step(now: Double): Unit = if current == animation then {
        val progress = ((now - start) / duration).min(1.0).max(0.0)
        shown.set(from + (to - from) * (1 - math.pow(1 - progress, 3)))
        if progress < 1 then dom.window.requestAnimationFrame(now => step(now)): Unit
      }

      dom.window.requestAnimationFrame(now => step(now)): Unit
    }

    span(
      value --> { value =>
        if started && !reducedMotion then animate(value)
        else shown.set(value.toDouble)
        started = true
      },
      child.text <-- shown.signal.map(_.round.toString)
    )
  }
}
