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

fun Any.toValues(): Map<String, Any> =
    json.convertValue(this, object : TypeReference<Map<String, Any>>() {})

fun Any.toIni(): String =
    toValues().entries.joinToString("\n") { (section, keys) ->
      val lines =
          (keys as Map<*, *>).map { (key, it) ->
            "$key = ${if (it is List<*>) it.joinToString(", ") else it}"
          }
      (listOf("[$section]") + lines).joinToString("\n", postfix = "\n")
    }

fun Any.toJson(): String = json.writeValueAsString(this) + "\n"

fun Any.toCompactJson(): String =
    json.writer().without(SerializationFeature.INDENT_OUTPUT).writeValueAsString(this)

@JsonSerialize(using = VerbatimSerializer::class) class Verbatim(val text: String)

private const val VERBATIM_MARK = "verbatim:"
private val verbatimPlaceholder = Regex("\"$VERBATIM_MARK([A-Za-z0-9+/=]*)\"")

private class VerbatimSerializer : StdSerializer<Verbatim>(Verbatim::class.java) {
  override fun serialize(value: Verbatim, gen: JsonGenerator, context: SerializationContext) {
    gen.writeString(VERBATIM_MARK + Base64.getEncoder().encodeToString(value.text.toByteArray()))
  }
}

fun Any.toYaml(): String =
    yamlMappers.getValue(naming).writeValueAsString(this).replace(verbatimPlaceholder) {
      String(Base64.getDecoder().decode(it.groupValues[1]))
    }
