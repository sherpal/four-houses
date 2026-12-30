package fourhousescup.screens

import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{ButtonDesign, IconName}
import com.raquo.laminar.api.L.*

import fourhousescup.google.{GoogleAuth, GoogleSheets}
import fourhousescup.Clock
import fourhousescup.storage.Database
import models.SpreadsheetId
import services.i18n.I18n

/** The choice of the spreadsheet: a new one (see [[Database.create]]), or one of the user (its URL
  * pasted, made ready by the [[MainScreen]]). Gives its id to `chosen`.
  */
object SpreadsheetScreen {

  def apply(sheets: GoogleSheets, chosen: Observer[String])(using
      ExecutionContext
  ): HtmlElement = {
    val i18n  = I18n.current
    val url   = Var("")
    val error = Var(Option.empty[String])
    val busy  = Var(false)

    def run(task: => Future[String]): Unit = {
      busy.set(true)
      error.set(None)
      task.onComplete { result =>
        busy.set(false)
        result match {
          case Success(id) => chosen.onNext(id)
          // (the App goes back to the sign-in)
          case Failure(_: GoogleAuth.NotSignedIn) => ()
          case Failure(failure) => error.set(Some(i18n.somethingFailed(failure.getMessage)))
        }
      }
    }

    Card(
      _.slots.header := Card.header(_.titleText := i18n.spreadsheetTitle),
      BusyIndicator(
        _.active <-- busy.signal,
        div(
          className := "card-content",
          Text(i18n.spreadsheetExplanation),
          ErrorStrip(error.signal),
          div(
            className := "row",
            Button(
              _.design := ButtonDesign.Emphasized,
              _.icon := IconName.add,
              _.disabled <-- busy.signal,
              i18n.createSpreadsheet,
              _.events.onClick --> (_ => run(Database.create(sheets, Clock.today())))
            )
          ),
          Label(i18n.orUseExistingSpreadsheet),
          div(
            className := "row",
            Input(
              className := "grow",
              _.placeholder := i18n.spreadsheetUrlPlaceholder,
              _.events.onInput.mapToValue --> url.writer
            ),
            Button(
              _.disabled <-- busy.signal,
              i18n.useSpreadsheet,
              _.events.onClick --> { _ =>
                SpreadsheetId.parse(url.now()) match {
                  case Some(id) => chosen.onNext(id)
                  case None => error.set(Some(i18n.notASpreadsheetUrl))
                }
              }
            )
          )
        )
      )
    )
  }
}
