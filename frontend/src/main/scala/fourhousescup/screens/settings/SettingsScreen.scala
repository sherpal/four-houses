package fourhousescup.screens.settings

import scala.concurrent.ExecutionContext

import be.doeraene.webcomponents.ui5.*
import be.doeraene.webcomponents.ui5.configkeys.TabLayout
import com.raquo.laminar.api.L.*

import fourhousescup.screens.ParentArea
import fourhousescup.storage.FamilyStore
import services.i18n.I18n

/** The settings of the family, behind the parental PIN: a tab per part. */
object SettingsScreen {

  def apply(store: FamilyStore, changeSpreadsheet: Observer[Unit])(using
      ExecutionContext
  ): HtmlElement = {
    val i18n = I18n.current

    div(
      className := "content",
      ParentArea(store)(
        TabContainer(
          className := "settings",
          _.tabLayout := TabLayout.Inline,
          _.tab(_.text := i18n.housesTab, HousesSettings(store)),
          _.tab(_.text := i18n.membersTab, MembersSettings(store)),
          _.tab(_.text := i18n.actionsTab, ActionsSettings(store)),
          _.tab(_.text := i18n.rewardsTab, RewardsSettings(store)),
          _.tab(_.text := i18n.seasonsTab, SeasonsSettings(store)),
          _.tab(_.text := i18n.rulesTab, RulesSettings(store, changeSpreadsheet))
        )
      )
    )
  }
}
