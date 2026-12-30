package fourhousescup.screens.settings

import scala.concurrent.ExecutionContext

import com.raquo.laminar.api.L.*

import fourhousescup.storage.FamilyStore
import models.sheets.Tables
import models.{Ids, Member, Profile}
import services.i18n.I18n

object MembersSettings {

  private val avatars = List(
    "🦉",
    "🦁",
    "🐉",
    "🐯",
    "🐻",
    "🐼",
    "🦊",
    "🐸",
    "🐵",
    "🦄",
    "🐱",
    "🐶",
    "🐰",
    "🦖",
    "🐧",
    "🧙",
    "🧚",
    "🦸",
    "👨",
    "👩",
    "👴",
    "👵"
  )

  def apply(store: FamilyStore)(using ExecutionContext): HtmlElement = {
    val i18n = I18n.current

    ListEditor[Member](
      store,
      Tables.members,
      i18n.addMember,
      member =>
        ListEditor.Item(
          s"${member.avatar} ${member.firstName}",
          (i18n
            .profile(member.profile) :: member.house.flatMap(store.now().house).map(_.name).toList)
            .mkString(" · "),
          if member.active then "" else i18n.inactive(feminine = false),
          inactive = !member.active
        ),
      () => Member("", "", avatars.head, None, None, Profile.Child, rewards = true, active = true),
      (member, family) =>
        member.copy(id = Ids.readable(member.firstName, family.members.map(_.id).toSet)),
      draft => {
        val fields = Fields(draft)
        // the active houses, and the member's one
        val houses = store
          .now()
          .houses
          .filter(house => house.active || draft.now().house.contains(house.id))
          .map(house => Option(house.id) -> s"${house.crest} ${house.name}")
        List(
          fields.text(i18n.firstName, required = true)(
            _.firstName,
            (member, name) => member.copy(firstName = name)
          ),
          fields.emoji(i18n.avatar, avatars)(
            _.avatar,
            (member, avatar) => member.copy(avatar = avatar)
          ),
          fields.select(i18n.house, (None -> i18n.noHouse) :: houses)(
            _.house,
            (member, house) => member.copy(house = house)
          ),
          fields.select(
            i18n.profileLabel,
            Profile.values.toList.map(profile => profile -> i18n.profile(profile))
          )(
            _.profile,
            (member, profile) => member.copy(profile = profile)
          ),
          fields.date(i18n.birthDate)(_.birthDate, (member, date) => member.copy(birthDate = date)),
          fields.switch(i18n.individualRewards)(
            _.rewards,
            (member, rewards) => member.copy(rewards = rewards)
          ),
          fields.switch(i18n.active(feminine = false))(
            _.active,
            (member, active) => member.copy(active = active)
          )
        )
      },
      member => Option.when(member.firstName.trim.isEmpty)(i18n.nameRequired)
    )
  }
}
