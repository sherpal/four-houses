package fourhousescup.screens

import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{
  ButtonDesign,
  IconName,
  LinkTarget,
  MessageStripDesign
}
import com.raquo.laminar.api.L.*

import fourhousescup.google.GoogleAuth
import fourhousescup.storage.HousesStore
import models.{HousePoints, SpreadsheetId}
import services.i18n.I18n

/** The houses and their points, read from the spreadsheet, with buttons to give or take points
  * (written to the spreadsheet at once).
  */
object HousesScreen {

  def apply(store: HousesStore, changeSpreadsheet: Observer[Unit])(using
      ExecutionContext
  ): HtmlElement = {
    val i18n    = I18n.current
    val houses  = Var(List.empty[HousePoints])
    val loading = Var(false)
    val loaded  = Var(false)
    val error   = Var(Option.empty[String])

    def failed(failure: Throwable): Unit = failure match {
      // (the App goes back to the sign-in)
      case _: GoogleAuth.NotSignedIn => ()
      case _ => error.set(Some(i18n.somethingFailed(failure.getMessage)))
    }

    def reload(): Unit = {
      loading.set(true)
      error.set(None)
      store.read().onComplete { result =>
        loading.set(false)
        result match {
          case Success(read) =>
            houses.set(read)
            loaded.set(true)
          case Failure(failure) => failed(failure)
        }
      }
    }

    /** The writes, one after the other (not to write 11 after 12, after two clicks). */
    var writes = Future.unit

    /** Shows the points at once, and writes them. */
    def addPoints(row: Int, delta: Int): Unit =
      houses.now().find(_.row == row).foreach { house =>
        val points = house.points + delta
        houses.update(_.map(h => if h.row == row then h.copy(points = points) else h))
        writes = writes.recover(_ => ()).flatMap(_ => store.setPoints(house, points))
        // shows what the spreadsheet has
        writes.failed.foreach { failure =>
          failed(failure)
          reload()
        }
      }

    def houseCard(row: Int, house: Signal[HousePoints]): HtmlElement =
      Card(
        _.slots.header := Card.header(_.titleText <-- house.map(_.house)),
        div(
          className := "card-content",
          div(className := "house-points", child.text <-- house.map(_.points.toString)),
          div(
            className := "row",
            Button(
              className := "grow",
              _.icon := IconName.less,
              "1",
              _.events.onClick --> (_ => addPoints(row, -1))
            ),
            Button(
              className := "grow",
              _.design := ButtonDesign.Emphasized,
              _.icon := IconName.add,
              "1",
              _.events.onClick --> (_ => addPoints(row, 1))
            )
          )
        )
      )

    div(
      className := "content",
      onMountCallback(_ => reload()),
      div(
        className := "row",
        Button(
          _.icon := IconName.refresh,
          _.disabled <-- loading.signal,
          i18n.reload,
          _.events.onClick --> (_ => reload())
        ),
        Link(
          _.href := SpreadsheetId.url(store.spreadsheetId),
          _.target := LinkTarget._blank,
          _.icon := IconName.`table-view`,
          i18n.openSpreadsheet
        ),
        Button(
          _.design := ButtonDesign.Transparent,
          i18n.changeSpreadsheet,
          _.events.onClick.mapTo(()) --> changeSpreadsheet
        )
      ),
      ErrorStrip(error.signal),
      child.maybe <-- houses.signal.combineWith(loaded.signal).map { (houses, loaded) =>
        Option.when(loaded && houses.isEmpty)(
          MessageStrip(
            _.design := MessageStripDesign.Information,
            _.hideCloseButton := true,
            i18n.noHouses(i18n.housesSheet)
          )
        )
      },
      BusyIndicator(
        _.active <-- loading.signal,
        div(
          className := "houses",
          children <-- houses.signal.split(_.row)((row, _, house) => houseCard(row, house))
        )
      )
    )
  }
}
