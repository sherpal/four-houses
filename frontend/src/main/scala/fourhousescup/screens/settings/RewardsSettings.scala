package fourhousescup.screens.settings

import scala.concurrent.ExecutionContext

import com.raquo.laminar.api.L.*

import fourhousescup.storage.FamilyStore
import models.sheets.Tables
import models.{Ids, Reward}
import services.i18n.I18n

object RewardsSettings {

  private val illustrations =
    List("🎁", "🎲", "🍝", "🎬", "🏞️", "🍰", "🎡", "🎵", "🎨", "📖", "🃏", "👑", "🍦", "🚲")

  def apply(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val i18n = I18n.current

    ListEditor[Reward](
      store,
      Tables.rewards,
      i18n.addReward,
      reward =>
        ListEditor.Item(
          s"${reward.illustration} ${reward.name}",
          if reward.renewable then i18n.renewableEachSeason else i18n.onlyOnce,
          if reward.available then i18n.pointsCount(reward.threshold) else i18n.unavailable,
          inactive = !reward.available
        ),
      () => Reward("", "", illustrations.head, 50, Nil, renewable = true, available = true),
      (reward, family) =>
        reward.copy(id = Ids.readable(reward.name, family.rewards.map(_.id).toSet)),
      draft => {
        val fields = Fields(draft)
        List(
          fields.text(i18n.rewardName, required = true)(
            _.name,
            (reward, name) => reward.copy(name = name)
          ),
          fields.emoji(i18n.illustration, illustrations)(
            _.illustration,
            (reward, illustration) => reward.copy(illustration = illustration)
          ),
          fields.number(i18n.threshold, min = 1)(
            _.threshold,
            (reward, threshold) => reward.copy(threshold = threshold)
          ),
          fields.several(
            i18n.rewardFor,
            i18n.everyone,
            store
              .now()
              .members
              .filter(member => member.active && member.rewards)
              .map(member => member.id -> s"${member.avatar} ${member.firstName}")
          )(_.members, (reward, members) => reward.copy(members = members)),
          fields.switch(i18n.renewable)(
            _.renewable,
            (reward, renewable) => reward.copy(renewable = renewable)
          ),
          fields.switch(i18n.available)(
            _.available,
            (reward, available) => reward.copy(available = available)
          )
        )
      },
      reward =>
        if reward.name.trim.isEmpty then Some(i18n.nameRequired)
        else Option.when(reward.threshold < 1)(i18n.positivePoints)
    )
  }
}
