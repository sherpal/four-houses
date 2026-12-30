package fourhousescup

import java.time.{LocalDate, LocalDateTime}

import scala.scalajs.js

/** The time of the device (where the family lives: no time zones, the dates are local ones). */
object Clock {

  def now(): LocalDateTime = {
    val date = new js.Date()
    LocalDateTime.of(
      date.getFullYear().toInt,
      date.getMonth().toInt + 1,
      date.getDate().toInt,
      date.getHours().toInt,
      date.getMinutes().toInt,
      date.getSeconds().toInt
    )
  }

  def today(): LocalDate = now().toLocalDate
}
