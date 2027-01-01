package dsl.workloads

@JvmInline
value class Schedule private constructor(val expression: String) {
  companion object {
    fun daily(hour: Int, minute: Int = 0): Schedule {
      require(hour in 0..23) { "hour must be 0..23, was $hour" }
      require(minute in 0..59) { "minute must be 0..59, was $minute" }
      return Schedule("$minute $hour * * *")
    }

    /** Never fires on its own (February 31st): it is launched by hand. */
    val manual = Schedule("0 0 31 2 *")
  }
}
