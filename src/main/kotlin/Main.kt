import databases.valkey.Valkey
import dsl.render

fun main() = render { Valkey("valkey/valkey:9.2.1-alpine") }
