package fourhousescup.screens.dashboard

import com.raquo.laminar.api.L.*
import com.raquo.laminar.api.L.svg as s

import models.House

/** A house's hourglass, its bottom bulb filled with gems of its colour up to `fill` (from 0 to 1),
  * with the gems falling into it (see [[DashboardScreen]]) drawn over it.
  */
object Hourglass {

  /** The bottom bulb, in the drawing (100 × 160). */
  private val bottom = 148.0
  private val height = 66.0

  /** Where a falling gem lands (from the top of the hourglass, in %), for this fill. */
  def landing(fill: Double): Double = (bottom - fill * height) / 160 * 100

  private val glass =
    "M22,14 C22,52 46,70 48,80 C46,90 22,108 22,146 L78,146 C78,108 54,90 52,80 C54,70 78,52 78,14 Z"

  def apply(house: House, fill: Signal[Double], drops: HtmlElement): HtmlElement = {
    val gems = s"gems-${house.id}"
    val clip = s"glass-${house.id}"

    div(
      className := "hourglass",
      s.svg(
        s.viewBox := "0 0 100 160",
        s.defs(
          s.pattern(
            s.idAttr := gems,
            s.patternUnits := "userSpaceOnUse",
            s.width := "12",
            s.height := "10",
            // (the gems behind, darker)
            s.rect(s.width := "12", s.height := "10", s.fill := house.colour),
            s.rect(s.width := "12", s.height := "10", s.fill := "rgba(0,0,0,0.4)"),
            s.polygon(s.points := "6,0 12,5 6,10 0,5", s.fill := house.colour),
            s.polygon(s.points := "6,1.5 9,5 6,5", s.fill := "rgba(255,255,255,0.55)"),
            s.polygon(s.points := "0,0 3,0 0,2.5", s.fill := house.colour),
            s.polygon(s.points := "12,10 9,10 12,7.5", s.fill := house.colour)
          ),
          s.clipPathTag(s.idAttr := clip, s.path(s.d := glass))
        ),
        // the glass
        s.path(s.d := glass, s.className := "hourglass-glass"),
        // the gems, risen from below the bulb up to the fill
        s.g(
          s.clipPathAttr := s"url(#$clip)",
          s.rect(
            s.className := "hourglass-gems",
            s.x := "0",
            s.y := (bottom - height).toString,
            s.width := "100",
            s.height := (height + 4).toString,
            s.fill := s"url(#$gems)",
            s.style <-- fill.map(fill =>
              s"transform: translateY(${((1 - fill.min(1).max(0)) * height).round}px)"
            )
          )
        ),
        s.path(s.d := glass, s.className := "hourglass-shine"),
        // the frame
        s.rect(
          s.className := "hourglass-frame",
          s.x := "10",
          s.y := "4",
          s.width := "80",
          s.height := "10",
          s.rx := "3"
        ),
        s.rect(
          s.className := "hourglass-frame",
          s.x := "10",
          s.y := "146",
          s.width := "80",
          s.height := "10",
          s.rx := "3"
        ),
        s.rect(
          s.className := "hourglass-post",
          s.x := "14",
          s.y := "14",
          s.width := "4",
          s.height := "132"
        ),
        s.rect(
          s.className := "hourglass-post",
          s.x := "82",
          s.y := "14",
          s.width := "4",
          s.height := "132"
        )
      ),
      drops
    )
  }
}
