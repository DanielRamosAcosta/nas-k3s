package dsl

import io.fabric8.kubernetes.api.model.GenericKubernetesResource
import io.fabric8.kubernetes.api.model.HasMetadata
import io.fabric8.kubernetes.api.model.ObjectMeta
import io.fabric8.kubernetes.api.model.ObjectMetaBuilder
import java.security.MessageDigest
import tools.jackson.databind.ObjectMapper
import tools.jackson.dataformat.yaml.YAMLFactory
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.dataformat.yaml.YAMLWriteFeature

/**
 * Every string quoted, multi-line ones as literal blocks: Kubernetes parses YAML 1.1, whose
 * implicit types would turn a bare `100`, `on` or `1970-01-01T00:00:00Z` into a number, a boolean
 * or a date.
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

private const val HASH_LENGTH = 8

/** Short hash of what [content] renders to. */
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
fun CustomResource(
    apiVersion: String,
    kind: String,
    name: String,
    spec: Map<String, Any>,
    annotations: Map<String, String> = emptyMap(),
) {
  scope.add(customResource(apiVersion, kind, objectMeta(name, annotations = annotations), spec))
}
