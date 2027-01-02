package dsl

import io.fabric8.kubernetes.api.model.GenericKubernetesResource
import io.fabric8.kubernetes.api.model.HasMetadata
import io.fabric8.kubernetes.api.model.LabelSelector
import io.fabric8.kubernetes.api.model.LabelSelectorBuilder
import io.fabric8.kubernetes.api.model.ObjectMeta
import io.fabric8.kubernetes.api.model.ObjectMetaBuilder
import java.security.MessageDigest
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import tools.jackson.dataformat.yaml.YAMLFactory
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.dataformat.yaml.YAMLWriteFeature

/**
 * Every string quoted: Kubernetes parses YAML 1.1, where a bare `100`, `on` or
 * `1970-01-01T00:00:00Z` is a number, a boolean or a date.
 */
private val manifestYaml: ObjectMapper =
    YAMLMapper.builder(
            YAMLFactory.builder()
                .disable(YAMLWriteFeature.WRITE_DOC_START_MARKER)
                .disable(YAMLWriteFeature.SPLIT_LINES)
                .enable(YAMLWriteFeature.LITERAL_BLOCK_STYLE)
                .enable(YAMLWriteFeature.INDENT_ARRAYS_WITH_INDICATOR)
                .build()
        )
        .build()

internal fun toManifest(obj: HasMetadata): String = manifestYaml.writeValueAsString(obj)

internal fun manifestTree(obj: HasMetadata): JsonNode = manifestYaml.valueToTree(obj)

private const val HASH_LENGTH = 8

internal fun contentHash(content: Any): String =
    MessageDigest.getInstance("SHA-256")
        .digest(manifestYaml.writeValueAsBytes(content))
        .toHexString()
        .take(HASH_LENGTH)

internal fun objectMeta(
    name: String? = null,
    labels: Map<String, String> = emptyMap(),
    annotations: Map<String, String> = emptyMap(),
): ObjectMeta =
    ObjectMetaBuilder().withName(name).addToLabels(labels).addToAnnotations(annotations).build()

internal fun labelSelector(labels: Map<String, String>): LabelSelector =
    LabelSelectorBuilder().addToMatchLabels(labels).build()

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

context(scope: AppScope)
fun CustomResource(
    apiVersion: String,
    kind: String,
    name: String,
    spec: Map<String, Any>,
    annotations: Map<String, String> = emptyMap(),
) {
  scope.add(customResource(apiVersion, kind, objectMeta(name, annotations = annotations), spec))
}
