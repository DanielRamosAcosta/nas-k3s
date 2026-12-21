package namespaces.system.crowdsec

import com.fasterxml.jackson.annotation.JsonValue

/**
 * A condition over an event, in CrowdSec's expr language. Reference:
 * https://docs.crowdsec.net/docs/next/expr/intro
 */
class Expr internal constructor(private val text: String) {
  @JsonValue override fun toString() = text
}

/** A field of the event; the values of `evt.Meta` are always strings. */
class Field internal constructor(private val path: String) {
  infix fun eq(value: String) = Expr("$path == '$value'")

  infix fun startsWith(prefix: String) = Expr("$path startsWith '$prefix'")

  @JsonValue override fun toString() = path
}

/** The HTTP status of an access-log line, which `evt.Meta` keeps as a string. */
class StatusField internal constructor(private val path: String) {
  infix fun eq(status: HttpStatus) = Expr("$path == '${status.code}'")

  @JsonValue override fun toString() = path
}

enum class HttpStatus(val code: Int) {
  OK(200),
  UNAUTHORIZED(401),
}

/** Holds when every one of [conditions] holds. */
fun allOf(vararg conditions: Expr) = Expr(conditions.joinToString(" && "))

/** The `evt.Meta` fields that the parsers of Traefik's access log fill in. */
object Meta {
  val service = Field("evt.Meta.service")
  val logType = Field("evt.Meta.log_type")
  val sourceIp = Field("evt.Meta.source_ip")
  val targetFqdn = Field("evt.Meta.target_fqdn")
  val httpPath = Field("evt.Meta.http_path")
  val httpStatus = StatusField("evt.Meta.http_status")
}
