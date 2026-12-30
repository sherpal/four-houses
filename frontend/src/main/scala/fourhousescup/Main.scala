package fourhousescup

import scala.concurrent.ExecutionContext

import be.doeraene.webcomponents.ui5.Localization
import be.doeraene.webcomponents.ui5.theming.Theming
import com.raquo.laminar.api.L.*
import org.scalajs.dom

object Main {
  given ExecutionContext = ExecutionContext.global

  def main(args: Array[String]): Unit = {
    // UI5's texts and dates, in the language of index.html's UI5 config (loaded when needed)
    Theming.WebComponentsAssets
    Theming.WebComponentsFioriAssets
    Localization

    renderOnDomContentLoaded(dom.document.getElementById("root"), App())
  }
}
