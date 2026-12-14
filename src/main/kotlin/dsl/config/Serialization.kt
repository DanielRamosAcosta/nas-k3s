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

/**
 * A configuration model written in snake_case, nested objects included: implemented by its root
 * class, so that the serializers below pick the naming from the model itself.
 */
interface SnakeCase

private val namings = listOf(null, PropertyNamingStrategies.SNAKE_CASE)

private val jsonMappers = namings.associateWith { naming ->
  jacksonMapperBuilder()
      .changeDefaultPropertyInclusion { it.withValueInclusion(JsonInclude.Include.NON_NULL) }
      .enable(SerializationFeature.INDENT_OUTPUT)
      .propertyNamingStrategy(naming)
      .build()
}

private val yamlMappers = namings.associateWith { naming ->
  YAMLMapper.builder(YAMLFactory.builder().disable(YAMLWriteFeature.WRITE_DOC_START_MARKER).build())
      // Templating tools read the file as text before parsing it, so an expression must not be
      // split over several lines.
      .disable(YAMLWriteFeature.SPLIT_LINES)
      .addModule(kotlinModule())
      .changeDefaultPropertyInclusion { it.withValueInclusion(JsonInclude.Include.NON_NULL) }
      .propertyNamingStrategy(naming)
      .build()
}

private val Any.naming: PropertyNamingStrategy?
  get() = if (this is SnakeCase) PropertyNamingStrategies.SNAKE_CASE else null

private val Any.json
  get() = jsonMappers.getValue(naming)

/**
 * A configuration object as plain maps and lists, e.g. a Helm chart's values; nulls are left out.
 */
fun Any.toValues(): Map<String, Any> =
    json.convertValue(this, object : TypeReference<Map<String, Any>>() {})

/**
 * A configuration object as an INI file: each property is a `[section]` whose own properties are
 * its keys. Lists are written comma-separated; null properties are left out.
 */
fun Any.toIni(): String =
    toValues().entries.joinToString("\n") { (section, keys) ->
      val lines =
          (keys as Map<*, *>).map { (key, it) ->
            "$key = ${if (it is List<*>) it.joinToString(", ") else it}"
          }
      (listOf("[$section]") + lines).joinToString("\n", postfix = "\n")
    }

/** A configuration object as a JSON file; null properties are left out. */
fun Any.toJson(): String = json.writeValueAsString(this) + "\n"

/** A configuration object as a single line of JSON, e.g. for a command-line argument. */
fun Any.toCompactJson(): String =
    json.writer().without(SerializationFeature.INDENT_OUTPUT).writeValueAsString(this)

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
fun Any.toYaml(): String =
    yamlMappers.getValue(naming).writeValueAsString(this).replace(verbatimPlaceholder) {
      String(Base64.getDecoder().decode(it.groupValues[1]))
    }
