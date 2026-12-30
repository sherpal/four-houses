package models

import java.time.LocalDate

import models.RewardPaths.Status

class RewardPathsSuite extends munit.FunSuite {

  private def day(month: Int, day: Int) = LocalDate.of(2026, month, day)

  private def member(id: String, rewards: Boolean = true) =
    Member(id, id.capitalize, "", Some("lexir"), None, Profile.Child, rewards, active = true)

  private def reward(id: String, threshold: Int, renewable: Boolean = true) =
    Reward(id, id, "", threshold, Nil, renewable, available = true)

  private def operation(id: String, at: LocalDate, member: String, points: Int) =
    Operation(
      id,
      at.atTime(12, 0),
      Some(member),
      Some("lexir"),
      points,
      countsForHouse = true,
      None,
      "",
      "",
      "maman",
      None
    )

  private val november = Season("novembre", "Novembre", day(11, 1), day(11, 30), Nil, "")
  private val december = Season("decembre", "Décembre", day(12, 1), day(12, 31), Nil, "")

  private val jeu  = reward("jeu", 50)
  private val film = reward("film", 150, renewable = false)
  private val parc = reward("parc", 300)

  private val family = Family.empty.copy(
    members = List(member("ezechiel"), member("papa", rewards = false)),
    rewards = List(jeu, film, parc),
    seasons = List(november, december),
    operations = List(
      operation("1", day(11, 10), "ezechiel", 160),
      operation("2", day(11, 12), "papa", 500),
      operation("3", day(12, 5), "ezechiel", 170),
      operation("4", day(12, 6), "ezechiel", -30)
    )
  )

  private def unlock(reward: Reward, season: Season, used: Boolean = false) =
    Unlock(
      RewardPaths.id("ezechiel", reward.id, season.id),
      "ezechiel",
      reward.id,
      season.id,
      season.start.plusDays(10),
      Option.when(used)(Use(season.start.plusDays(12), "maman"))
    )

  private def recorded(family: Family, today: LocalDate) =
    RewardPaths.toRecord(family, today).map(unlock => (unlock.reward, unlock.season))

  test("the rewards reached in the current season are recorded") {
    assertEquals(recorded(family, day(12, 30)), List("jeu" -> "decembre", "film" -> "decembre"))
    assertEquals(
      RewardPaths.toRecord(family, day(12, 30)).head,
      Unlock("ezechiel-jeu-decembre", "ezechiel", "jeu", "decembre", day(12, 30), None)
    )
  }

  test("a renewable reward is recorded each season, the others once") {
    val won = family.copy(unlocks = List(unlock(jeu, november), unlock(film, november)))
    assertEquals(recorded(won, day(12, 30)), List("jeu" -> "decembre"))
    assertEquals(
      recorded(won.copy(unlocks = won.unlocks :+ unlock(jeu, december)), day(12, 30)),
      Nil
    )
  }

  test("the rewards of a season that ended lately are still recorded") {
    assertEquals(
      recorded(family, day(12, 3)),
      List("jeu" -> "novembre", "film" -> "novembre", "jeu" -> "decembre")
    )
    assertEquals(recorded(family, day(12, 15)).map(_._2).distinct, List("decembre"))
  }

  test("the path of a member: the rewards to unlock, waiting, used") {
    val won = family.copy(unlocks =
      List(unlock(jeu, november), unlock(film, november, used = true), unlock(jeu, december))
    )
    val path = RewardPaths.path(won, member("ezechiel"), Some(december))
    assertEquals(path.points, 170)
    assertEquals(
      path.steps.map(step => (step.reward.id, step.status, step.wonIn.map(_.id))),
      List(
        ("jeu", Status.Waiting(unlock(jeu, december)), None),
        ("film", Status.Used(unlock(film, november, used = true)), Some("novembre")),
        ("parc", Status.Locked, None)
      )
    )
    assertEquals(path.next, Some(parc))
    assertEquals(path.missing, Some(130))
    assertEquals(path.unlocked, 2)
    // (november's game, not used yet)
    assertEquals(path.waiting, List(unlock(jeu, november) -> jeu))
  }

  test("an unavailable reward is on the path only once unlocked") {
    val closed =
      family.copy(rewards = List(jeu.copy(available = false), film.copy(available = false)))
    assertEquals(RewardPaths.path(closed, member("ezechiel"), Some(december)).steps, Nil)
    val won = closed.copy(unlocks = List(unlock(film, november)))
    assertEquals(
      RewardPaths.path(won, member("ezechiel"), Some(december)).steps.map(_.reward.id),
      List("film")
    )
  }

  test("without a season, nothing is earned") {
    val path = RewardPaths.path(family, member("ezechiel"), None)
    assertEquals((path.points, path.next), (0, Some(jeu)))
  }

  test("using a reward, and cancelling that") {
    val used = RewardPaths.use(unlock(jeu, december), "papa", day(12, 30))
    assertEquals(used.used, Some(Use(day(12, 30), "papa")))
    assertEquals(RewardPaths.unuse(used), unlock(jeu, december))
  }
}
