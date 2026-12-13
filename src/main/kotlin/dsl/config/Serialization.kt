package dsl.config

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.core.JsonGenerator
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.ObjectWriter
import com.fasterxml.jackson.databind.PropertyNamingStrategies
import com.fasterxml.jackson.databind.PropertyNamingStrategy
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.databind.SerializerProvider
import com.fasterxml.jackson.databind.annotation.JsonSerialize
import com.fasterxml.jackson.databind.ser.std.StdSerializer
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper
import com.fasterxml.jackson.module.kotlin.jacksonMapperBuilder
import com.fasterxml.jackson.module.kotlin.kotlinModule
import java.util.Base64

private val json =
    jacksonMapperBuilder()
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .enable(SerializationFeature.INDENT_OUTPUT)
        .build()

private val yaml =
    YAMLMapper.builder(YAMLFactory().disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER))
        // Templating tools read the file as text before parsing it, so an expression must not be
        // split over several lines.
        .disable(YAMLGenerator.Feature.SPLIT_LINES)
        .addModule(kotlinModule())
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .build()

/** How property names are written: as declared in Kotlin, or converted to snake_case. */
enum class Naming(internal val strategy: PropertyNamingStrategy?) {
  AS_DECLARED(null),
  SNAKE_CASE(PropertyNamingStrategies.SNAKE_CASE),
}

/**
 * A configuration object as plain maps and lists, e.g. a Helm chart's values; nulls are left out.
 */
fun toValues(value: Any, naming: Naming = Naming.AS_DECLARED): Map<String, Any> {
  val mapper =
      if (naming.strategy == null) json else json.copy().setPropertyNamingStrategy(naming.strategy)
  return mapper.convertValue(value, object : TypeReference<Map<String, Any>>() {})
}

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
    json.withNaming(naming).writeValueAsString(value) + "\n"

/** A configuration object as a single line of JSON, e.g. for a command-line argument. */
fun toCompactJson(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    json.withNaming(naming).without(SerializationFeature.INDENT_OUTPUT).writeValueAsString(value)

/**
 * A YAML value written as is, without the quotes every string gets: for a template expression that
 * must expand into YAML syntax itself, like a multi-line block.
 */
@JsonSerialize(using = VerbatimSerializer::class) class Verbatim(val text: String)

private const val VERBATIM_MARK = "verbatim:"
private val verbatimPlaceholder = Regex("\"$VERBATIM_MARK([A-Za-z0-9+/=]*)\"")

private class VerbatimSerializer : StdSerializer<Verbatim>(Verbatim::class.java) {
  override fun serialize(value: Verbatim, gen: JsonGenerator, provider: SerializerProvider) =
      gen.writeString(VERBATIM_MARK + Base64.getEncoder().encodeToString(value.text.toByteArray()))
}

/** A configuration object as a YAML file; null properties are left out. */
fun toYaml(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    yaml.withNaming(naming).writeValueAsString(value).replace(verbatimPlaceholder) {
      String(Base64.getDecoder().decode(it.groupValues[1]))
    }

private fun ObjectMapper.withNaming(naming: Naming): ObjectWriter =
    if (naming.strategy == null) writer()
    else copy().setPropertyNamingStrategy(naming.strategy).writer()
