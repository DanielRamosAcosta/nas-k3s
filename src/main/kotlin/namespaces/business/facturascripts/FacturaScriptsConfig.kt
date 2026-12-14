package namespaces.business.facturascripts

import namespaces.databases.DatabaseLogin
import platform.TIMEZONE
import platform.templateVar

/** `config.php`: FacturaScripts reads its settings as PHP constants. */
internal fun facturaScriptsConfig(database: DatabaseLogin, passwordVariable: String) =
    phpDefines(
        "FS_DB_TYPE" to "postgresql",
        "FS_DB_HOST" to database.host,
        "FS_DB_PORT" to database.port,
        "FS_DB_NAME" to database.name,
        "FS_DB_USER" to database.username,
        "FS_DB_PASS" to templateVar(passwordVariable),
        "FS_LANG" to "es_ES",
        "FS_TIMEZONE" to TIMEZONE,
        "FS_DEBUG" to false,
        "FS_COOKIES_EXPIRE" to 31_536_000,
        "FS_ROUTE" to "",
        "FS_DB_FOREIGN_KEYS" to true,
    )

private fun phpDefines(vararg constants: Pair<String, Any>) =
    constants.joinToString("\n", prefix = "<?php\n", postfix = "\n") { (name, value) ->
      "define('$name', ${if (value is String) "'$value'" else value});"
    }
