package models

/** What the dashboard (the castle's hall, for the whole family) shows of a season, besides the
  * [[Scores]].
  */
object Dashboard {

  /** The last points given (not taken, nor cancelled) in the season, the most recent first. */
  def lastGoodActions(family: Family, season: Season, count: Int): List[Operation] =
    Scores.operations(family, season).filter(_.points > 0).reverse.take(count)

  /** The points of a full hourglass: the most points of a house (at least 100), rounded up to 50,
    * so that the hourglasses compare the houses.
    */
  def hourglassScale(points: List[Int]): Int = {
    val most = (100 :: points).max
    (most + 49) / 50 * 50
  }

  /** The members' rewards reached in `after` that were not in `before` (e.g. once new operations
    * were read), the lowest first.
    */
  def newlyReached(before: Family, after: Family, season: Season): List[(Member, Reward)] =
    after.members.filter(_.active).flatMap { member =>
      val reachedBefore =
        Scores.rewardProgress(before, season, member).fold(Nil)(_.reached).map(_.id).toSet
      Scores
        .rewardProgress(after, season, member)
        .fold(Nil)(_.reached)
        .filterNot(reward => reachedBefore(reward.id))
        .map(member -> _)
    }

  /** The members whose progress the dashboard shows: the active ones with rewards. */
  def progressing(family: Family): List[Member] =
    family.members.filter(member => member.active && member.rewards)
}
