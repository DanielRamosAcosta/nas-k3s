package dsl.config

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.ObjectWriter
import com.fasterxml.jackson.databind.PropertyNamingStrategies
import com.fasterxml.jackson.databind.PropertyNamingStrategy
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper
import com.fasterxml.jackson.module.kotlin.jacksonMapperBuilder
import com.fasterxml.jackson.module.kotlin.kotlinModule

private val json =
    jacksonMapperBuilder()
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .enable(SerializationFeature.INDENT_OUTPUT)
        .build()

private val yaml =
    YAMLMapper.builder(YAMLFactory().disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER))
        .addModule(kotlinModule())
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .build()

/** How property names are written: as declared in Kotlin, or converted to snake_case. */
enum class Naming(internal val strategy: PropertyNamingStrategy?) {
  AS_DECLARED(null),
  SNAKE_CASE(PropertyNamingStrategies.SNAKE_CASE),
}

/** A configuration object as a JSON file; null properties are left out. */
fun toJson(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    json.withNaming(naming).writeValueAsString(value) + "\n"

/** A configuration object as a YAML file; null properties are left out. */
fun toYaml(value: Any, naming: Naming = Naming.AS_DECLARED): String =
    yaml.withNaming(naming).writeValueAsString(value)

private fun ObjectMapper.withNaming(naming: Naming): ObjectWriter =
    if (naming.strategy == null) writer()
    else copy().setPropertyNamingStrategy(naming.strategy).writer()
