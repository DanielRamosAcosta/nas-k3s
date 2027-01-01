package dsl.workloads

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59

@JvmInline
value class Schedule private constructor(val expression: String) {
  companion object {
    fun daily(hour: Int, minute: Int = 0): Schedule {
      require(hour in 0..LAST_HOUR) { "hour must be 0..$LAST_HOUR, was $hour" }
      require(minute in 0..LAST_MINUTE) { "minute must be 0..$LAST_MINUTE, was $minute" }
      return Schedule("$minute $hour * * *")
    }

    /** Never fires on its own (February 31st): it is launched by hand. */
    val manual = Schedule("0 0 31 2 *")
  }
}
