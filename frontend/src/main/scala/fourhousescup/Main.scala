package fourhousescup

import scala.concurrent.ExecutionContext

import com.raquo.laminar.api.L.*
import org.scalajs.dom

object Main {
  given ExecutionContext = ExecutionContext.global

  def main(args: Array[String]): Unit =
    renderOnDomContentLoaded(dom.document.getElementById("root"), App())
}
