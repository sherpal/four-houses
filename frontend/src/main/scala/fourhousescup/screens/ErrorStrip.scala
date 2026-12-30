package fourhousescup.screens

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.MessageStripDesign
import com.raquo.laminar.api.L.*

/** An error message, shown while `error` has one. */
object ErrorStrip {

  def apply(error: Signal[Option[String]]): Modifier[HtmlElement] =
    child.maybe <-- error.map(
      _.map(message =>
        MessageStrip(_.design := MessageStripDesign.Negative, _.hideCloseButton := true, message)
      )
    )
}
