package fourhousescup.screens

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{IconName, MessageStripDesign}
import com.raquo.laminar.api.L.*

import fourhousescup.storage.FamilyStore
import fourhousescup.{Route, Router}
import services.i18n.I18n

/** The `content` made by a parent (giving points, cancelling them), once this device knows which
  * parent uses it: it asks once (see [[FamilyStore.parent]]).
  */
object ParentChoice {

  def apply(store: FamilyStore)(content: => HtmlElement): HtmlElement =
    div(
      child <-- store.parent.map(_.isDefined).distinct.map {
        case false => whoGives(store)
        case true => content
      }
    )

  private def whoGives(store: FamilyStore): HtmlElement = {
    val i18n = I18n.current

    Card(
      _.slots.header := Card.header(_.titleText := i18n.whoGives),
      div(
        className := "card-content",
        Text(i18n.whoGivesExplanation),
        children <-- store.family.map(FamilyStore.parents).map {
          case Nil =>
            List(
              MessageStrip(
                _.design := MessageStripDesign.Information,
                _.hideCloseButton := true,
                i18n.noParents
              ),
              div(
                className := "row",
                Button(
                  _.icon := IconName.settings,
                  i18n.settings,
                  _.events.onClick --> (_ => Router.go(Route.Settings))
                )
              )
            )
          case parents =>
            List(
              div(
                className := "tiles",
                parents.map(parent =>
                  PointsScreen.tile(parent.avatar, parent.firstName)(
                    onClick --> (_ => store.chooseParent(Some(parent.id)))
                  )
                )
              )
            )
        }
      )
    )
  }
}
