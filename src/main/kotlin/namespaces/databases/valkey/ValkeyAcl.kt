package namespaces.databases.valkey

import platform.templateVar

internal const val EXPORTER_USER = "exporter"

private val EXPORTER_COMMANDS =
    listOf(
        "client|setname",
        "command|info",
        "commandlog|len",
        "config|get",
        "info",
        "latency|histogram",
        "latency|latest",
        "ping",
        "select",
        "slowlog|get",
        "slowlog|len",
    )

internal fun valkeyAcl(): String {
  val apps =
      ValkeyUser.entries.map { user ->
        val databases = user.databases.joinToString(",") { "${it.index}" }
        val password = templateVar(user.passwordVariable)
        val commands = listOf("+@all", "-@admin") + user.adminCommands.map { "+$it" }
        "user ${user.username} on >$password ~* &* db=$databases ${commands.joinToString(" ")}"
      }
  val exporter =
      "user $EXPORTER_USER on >${templateVar(ValkeyExporterSecret.REDIS_PASSWORD)} " +
          EXPORTER_COMMANDS.joinToString(" ") { "+$it" }
  // Without this line, Valkey lets anyone in as `default`, with no password.
  val default = "user default off"
  return (apps + exporter + default).joinToString("\n", postfix = "\n")
}

internal val ValkeyUser.passwordVariable
  get() = "${name}_PASSWORD"
