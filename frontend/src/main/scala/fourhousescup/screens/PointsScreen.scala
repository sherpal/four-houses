package fourhousescup.screens

import scala.concurrent.ExecutionContext

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.{
  ButtonDesign,
  IconName,
  MessageStripDesign,
  TitleLevel
}
import com.raquo.laminar.api.L.*

import fourhousescup.storage.FamilyStore
import fourhousescup.{Route, Router}
import models.Giving.Target
import models.{Action, ActionKind, Family, Giving, Member}
import services.i18n.I18n

/** Giving (or taking) points, in three taps for an action of the catalogue: who, which action, then
  * validate (see [[GiveDialog]]). The parent giving them is the one of the device, asked once.
  */
object PointsScreen {

  private def i18n: I18n = I18n.current

  /** The free points that have a shortcut (the last one to type another number). */
  private val shortcuts = List(5, 10, 20)

  def apply(store: FamilyStore)(using ExecutionContext): HtmlElement =
    div(
      className := "content",
      // (the points other devices gave, for the frequencies and the favourites)
      onMountCallback(_ => store.reload()),
      child <-- store.parent.map(_.isDefined).distinct.map {
        case false => whoGives(store)
        case true => giving(store)
      }
    )

  /** The choice of the parent using this device. */
  private def whoGives(store: FamilyStore): HtmlElement =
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
                  tile(parent.avatar, parent.firstName)(
                    onClick --> (_ => store.chooseParent(Some(parent.id)))
                  )
                )
              )
            )
        }
      )
    )

  private def giving(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val target = Var[Target](Target.Members(Nil))
    val kind   = Var(ActionKind.Gain)
    val dialog = GiveDialog(store, done = target.writer.contramap(_ => Target.Members(Nil)))

    val chosen: Signal[Boolean] = target.signal.map {
      case Target.Members(members) => members.nonEmpty
      case Target.House(_) => true
    }

    def toggle(member: String, beneficiaries: List[Member]): Unit = target.update {
      case Target.Members(members) if members.contains(member) =>
        Target.Members(members.filterNot(_ == member))
      case Target.Members(members) =>
        Target.Members(beneficiaries.map(_.id).filter((member :: members).contains))
      case Target.House(_) => Target.Members(List(member))
    }

    def give(action: Option[Action], points: Int): Unit =
      dialog.open(target.now(), kind.now(), action, points)

    div(
      className := "points",
      div(
        className := "row given-by",
        child.text <-- store.parent.map(parent =>
          i18n.givenBy(parent.fold("")(parent => s"${parent.avatar} ${parent.firstName}"))
        ),
        Button(
          _.design := ButtonDesign.Transparent,
          i18n.change,
          _.events.onClick --> (_ => store.chooseParent(None))
        )
      ),
      Title(_.level := TitleLevel.H3, i18n.forWhom),
      child <-- store.family.map(family => (family, Giving.beneficiaries(family))).map {
        case (_, Nil) =>
          MessageStrip(
            _.design := MessageStripDesign.Information,
            _.hideCloseButton := true,
            i18n.noBeneficiaries
          )
        case (family, beneficiaries) =>
          div(
            className := "tiles",
            beneficiaries.map(member =>
              tile(member.avatar, member.firstName)(
                houseColours(family, member.house),
                className("selected") <-- target.signal.map {
                  case Target.Members(members) => members.contains(member.id)
                  case Target.House(_) => false
                },
                onClick --> (_ => toggle(member.id, beneficiaries))
              )
            )
          )
      },
      div(
        className := "house-choice",
        Text(i18n.orAHouse),
        div(
          className := "row",
          children <-- store.family
            .map(_.houses.filter(_.active))
            .map(_.map { house =>
              button(
                className := "house-chip",
                tpe := "button",
                styleProp("--house-main") := house.mainColour,
                className("selected") <-- target.signal.map(_ == Target.House(house.id)),
                s"${house.crest} ${house.name}",
                onClick --> (_ =>
                  target.update(current =>
                    if current == Target.House(house.id) then Target.Members(Nil)
                    else Target.House(house.id)
                  )
                )
              )
            })
        )
      ),
      SegmentedButton(
        className := "kind",
        List(ActionKind.Gain -> i18n.giveMode, ActionKind.Loss -> i18n.removeMode).map(
          (itemKind, text) =>
            SegmentedButton.item(
              _.selected <-- kind.signal.map(_ == itemKind),
              dataAttr("kind") := itemKind.toString,
              text
            )
        ),
        _.events.onSelectionChange
          .map(_.detail.selectedItems.headOption.flatMap(_.dataset.get("kind")))
          .collect { case Some(selected) => ActionKind.valueOf(selected) } --> kind.writer
      ),
      // (hidden, but keeping its place: the tiles must not move under the finger)
      Text(
        className := "hint",
        styleProp("visibility") <-- chosen.map(if _ then "hidden" else "visible"),
        i18n.chooseFirst
      ),
      children <-- store.family
        .combineWith(kind.signal, target.signal)
        .map((family, kind, target) => actions(family, kind, target, give)),
      dialog.element
    )
  }

  /** The tiles of the actions possible for the target (with the favourites first), and of the free
    * points.
    */
  private def actions(
      family: Family,
      kind: ActionKind,
      target: Target,
      give: (Option[Action], Int) => Unit
  ): List[HtmlElement] = {
    val sign = if kind == ActionKind.Gain then 1 else -1
    val (members, noTarget) = target match {
      case Target.Members(members) => (members, members.isEmpty)
      case Target.House(_) => (Nil, false)
    }
    val possible = target match {
      case Target.House(_) => Nil
      case Target.Members(_) =>
        family.actions.filter(action =>
          action.active && action.kind == kind && members.forall(action.allowedFor)
        )
    }
    val favourites = Giving.favourites(family, kind, 6).filter(possible.contains)

    def section(title: String, tiles: List[HtmlElement]): HtmlElement =
      div(
        className := "tiles-section",
        Title(_.level := TitleLevel.H4, title),
        div(className := "tiles", tiles)
      )

    def actionTile(action: Action): HtmlElement =
      tile(action.pictogram, action.label, Some(action.signedPoints))(
        title := action.description,
        disabled := noTarget,
        onClick --> (_ => give(Some(action), action.points))
      )

    val free = section(
      i18n.freePoints,
      shortcuts.map(points =>
        tile("", i18n.freePoints, Some(sign * points))(
          disabled := noTarget,
          onClick --> (_ => give(None, points))
        )
      ) :+ tile("✏️", i18n.otherPoints)(disabled := noTarget, onClick --> (_ => give(None, 1)))
    )

    val catalogue =
      if target.isInstanceOf[Target.House] then Nil
      else if possible.isEmpty && !noTarget then
        List(
          MessageStrip(
            _.design := MessageStripDesign.Information,
            _.hideCloseButton := true,
            i18n.noActions
          )
        )
      else
        Option
          .when(favourites.nonEmpty)(section(i18n.mostUsed, favourites.map(actionTile)))
          .toList ++
          possible
            .groupBy(_.category)
            .toList
            .sortBy((category, _) => possible.indexWhere(_.category == category))
            .map((category, actions) => section(category, actions.map(actionTile)))

    catalogue :+ free
  }

  /** A big button, for the fingers (and with a big emoji, for those who cannot read yet). */
  private def tile(icon: String, text: String, points: Option[Int] = None)(
      modifiers: Modifier[HtmlElement]*
  ): HtmlElement =
    button(
      className := "tile",
      tpe := "button",
      Option.when(icon.nonEmpty)(span(className := "tile-icon", icon)),
      span(className := "tile-text", text),
      points.map(points =>
        span(
          className := s"tile-points ${if points < 0 then "loss" else "gain"}",
          i18n.signedPoints(points)
        )
      ),
      modifiers
    )

  private def houseColours(family: Family, house: Option[String]): Modifier[HtmlElement] =
    family.house(house.getOrElse("")).map(house => styleProp("--house-main") := house.mainColour)
}
