package dsl

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper
import com.fasterxml.jackson.dataformat.yaml.util.StringQuotingChecker
import io.fabric8.kubernetes.api.model.GenericKubernetesResource
import io.fabric8.kubernetes.api.model.HasMetadata
import io.fabric8.kubernetes.api.model.ObjectMeta
import io.fabric8.kubernetes.api.model.ObjectMetaBuilder

/**
 * Kubernetes parses YAML 1.1, which reads an unquoted `1970-01-01T00:00:00Z` as a timestamp and
 * `100` as a number: a string starting like either keeps its quotes.
 */
private object QuoteNumbersAndTimestamps : StringQuotingChecker.Default() {
  override fun needToQuoteValue(value: String) =
      super.needToQuoteValue(value) || value.firstOrNull()?.isDigit() == true
}

private val manifestYaml: ObjectMapper =
    YAMLMapper.builder(
            YAMLFactory.builder()
                .stringQuotingChecker(QuoteNumbersAndTimestamps)
                .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)
                .disable(YAMLGenerator.Feature.SPLIT_LINES)
                .enable(YAMLGenerator.Feature.MINIMIZE_QUOTES)
                .enable(YAMLGenerator.Feature.ALWAYS_QUOTE_NUMBERS_AS_STRINGS)
                .enable(YAMLGenerator.Feature.LITERAL_BLOCK_STYLE)
                .enable(YAMLGenerator.Feature.INDENT_ARRAYS_WITH_INDICATOR)
                .build()
        )
        .build()

internal fun toManifest(obj: HasMetadata): String = manifestYaml.writeValueAsString(obj)

internal fun objectMeta(
    name: String,
    labels: Map<String, String>? = null,
    annotations: Map<String, String>? = null,
): ObjectMeta =
    ObjectMetaBuilder().withName(name).addToLabels(labels).addToAnnotations(annotations).build()

/** An object of a kind outside the Kubernetes API (a CRD's), with its [spec] as plain maps. */
internal fun customResource(
    apiVersion: String,
    kind: String,
    metadata: ObjectMeta,
    spec: Map<String, Any>,
): GenericKubernetesResource =
    GenericKubernetesResource().apply {
      this.apiVersion = apiVersion
      this.kind = kind
      this.metadata = metadata
      additionalProperties["spec"] = spec
    }

/** [kind] object [name] of a CRD's API [apiVersion], with its [spec] as plain maps. */
context(scope: AppScope)
fun CustomResource(apiVersion: String, kind: String, name: String, spec: Map<String, Any>) {
  scope.add(customResource(apiVersion, kind, objectMeta(name), spec))
}
