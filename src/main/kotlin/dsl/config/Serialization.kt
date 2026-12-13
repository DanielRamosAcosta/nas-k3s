package dsl.config

import com.fasterxml.jackson.annotation.JsonInclude
import java.util.Base64
import tools.jackson.core.JsonGenerator
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.PropertyNamingStrategy
import tools.jackson.databind.SerializationContext
import tools.jackson.databind.SerializationFeature
import tools.jackson.databind.annotation.JsonSerialize
import tools.jackson.databind.ser.std.StdSerializer
import tools.jackson.dataformat.yaml.YAMLFactory
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.dataformat.yaml.YAMLWriteFeature
import tools.jackson.module.kotlin.jacksonMapperBuilder
import tools.jackson.module.kotlin.kotlinModule

private val json =
    Naming.entries.associateWith { naming ->
      jacksonMapperBuilder()
          .changeDefaultPropertyInclusion { it.withValueInclusion(JsonInclude.Include.NON_NULL) }
          .enable(SerializationFeature.INDENT_OUTPUT)
          .propertyNamingStrategy(naming.strategy)
          .build()
    }

private val yaml =
    Naming.entries.associateWith { naming ->
      YAMLMapper.builder(
              YAMLFactory.builder().disable(YAMLWriteFeature.WRITE_DOC_START_MARKER).build()
          )
          // Templating tools read the file as text before parsing it, so an expression must not be
          // split over several lines.
          .disable(YAMLWriteFeature.SPLIT_LINES)
          .addModule(kotlinModule())
          .changeDefaultPropertyInclusion { it.withValueInclusion(JsonInclude.Include.NON_NULL) }
          .propertyNamingStrategy(naming.strategy)
          .build()
    }

/** How property names are written: as declared in Kotlin, or converted to snake_case. */
enum class Naming(internal val strategy: PropertyNamingStrategy?) {
  AS_DECLARED(null),
  SNAKE_CASE(PropertyNamingStrategies.SNAKE_CASE),
}

/**
 * A configuration object as plain maps and lists, e.g. a Helm chart's values; nulls are left out.
 */
fun toValues(value: Any, naming: Naming = Naming.AS_DECLARED): Map<String, Any> =
    json.getValue(naming).convertValue(value, object : TypeReference<Map<String, Any>>() {})

/**
 * A configuration object as an INI file: each property is a `[section]` whose own properties are
 * its keys. Lists are written comma-separated; null properties are left out.
 */
fun toIni(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    toValues(value, naming).entries.joinToString("\n") { (section, keys) ->
      val lines =
          (keys as Map<*, *>).map { (key, it) ->
            "$key = ${if (it is List<*>) it.joinToString(", ") else it}"
          }
      (listOf("[$section]") + lines).joinToString("\n", postfix = "\n")
    }

/** A configuration object as a JSON file; null properties are left out. */
fun toJson(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    json.getValue(naming).writeValueAsString(value) + "\n"

/** A configuration object as a single line of JSON, e.g. for a command-line argument. */
fun toCompactJson(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    json
        .getValue(naming)
        .writer()
        .without(SerializationFeature.INDENT_OUTPUT)
        .writeValueAsString(value)

/**
 * A YAML value written as is, without the quotes every string gets: for a template expression that
 * must expand into YAML syntax itself, like a multi-line block.
 */
@JsonSerialize(using = VerbatimSerializer::class) class Verbatim(val text: String)

private const val VERBATIM_MARK = "verbatim:"
private val verbatimPlaceholder = Regex("\"$VERBATIM_MARK([A-Za-z0-9+/=]*)\"")

private class VerbatimSerializer : StdSerializer<Verbatim>(Verbatim::class.java) {
  override fun serialize(value: Verbatim, gen: JsonGenerator, context: SerializationContext) {
    gen.writeString(VERBATIM_MARK + Base64.getEncoder().encodeToString(value.text.toByteArray()))
  }
}

/** A configuration object as a YAML file; null properties are left out. */
fun toYaml(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    yaml.getValue(naming).writeValueAsString(value).replace(verbatimPlaceholder) {
      String(Base64.getDecoder().decode(it.groupValues[1]))
    }
