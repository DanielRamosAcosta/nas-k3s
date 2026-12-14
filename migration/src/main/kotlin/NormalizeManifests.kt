// TODO: temporary Tanka → Kotlin migration tooling, delete with the migration/ directory.
// Normalizes Tanka's artifacts away for scripts/golden-master.sh while `manifests` comes from
// Tanka.
import java.io.File
import tools.jackson.databind.SerializationFeature
import tools.jackson.databind.json.JsonMapper
import tools.jackson.dataformat.yaml.YAMLFactory
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.dataformat.yaml.YAMLWriteFeature

private val yaml =
    YAMLMapper.builder(
            YAMLFactory.builder()
                .disable(YAMLWriteFeature.WRITE_DOC_START_MARKER)
                .enable(YAMLWriteFeature.MINIMIZE_QUOTES)
                .build()
        )
        .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
        .build()

private data class Resource(val app: String, val kind: String, val name: String, val body: Any)

@Suppress("UNCHECKED_CAST")
private fun readResources(dir: File): List<Resource> =
    dir.walk()
        .filter { it.isFile && (it.extension == "yaml" || it.extension == "yml") }
        .flatMap { file ->
          yaml.readerFor(Map::class.java).readValues<Map<String, Any?>>(file).readAll()
        }
        .filterNotNull()
        .map { doc ->
          val metadata = doc["metadata"] as? Map<*, *> ?: emptyMap<String, Any>()
          val labels = metadata["labels"] as? Map<*, *> ?: emptyMap<String, Any>()
          Resource(
              app = labels["app"]?.toString() ?: "_unlabeled",
              kind = doc["kind"].toString(),
              name = metadata["name"].toString(),
              body =
                  (withoutTankaArtifacts(doc) as MutableMap<String, Any?>)
                      .also(::withoutNamespaceIfClusterScoped)
                      .also(::canonicalizeConfigFiles),
          )
        }
        .toList()

private val json =
    JsonMapper.builder().enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).build()

/**
 * JSON/YAML files inside ConfigMaps are compared by content, not formatting: Kotlin serializes
 * them, so indentation and key order differ from the hand-written files. `$schema` is an
 * editor-only key the apps never read.
 */
@Suppress("UNCHECKED_CAST")
private fun parsesAsYamlMap(value: Any?) =
    runCatching { yaml.readValue(value.toString(), Any::class.java) }.getOrNull() is Map<*, *>

private fun canonicalizeConfigFiles(doc: Map<String, Any?>) {
  if (doc["kind"] != "ConfigMap") return
  val data = doc["data"] as? MutableMap<String, Any?> ?: return
  data.replaceAll { key, value ->
    val mapper =
        when (key.removeSuffix(".local").substringAfterLast('.')) {
          "json" -> json
          "yml",
          "yaml" -> yaml
          // Settings embedded as YAML under a plain key (e.g. Argo CD's `oidc.config`).
          else -> if (parsesAsYamlMap(value)) yaml else return@replaceAll value
        }
    // Some "YAML" files are really templates (e.g. Prowlarr's Go-templated definitions).
    val content =
        runCatching { mapper.readValue(quoteTemplateValues(value.toString()), Any::class.java) }
            .getOrNull() ?: return@replaceAll value
    (content as? MutableMap<String, Any?>)?.remove("\$schema")
    mapper.writerWithDefaultPrettyPrinter().writeValueAsString(content)
  }
}

/**
 * A template expanding to YAML syntax goes unquoted (Authelia's multi-line secrets), which no YAML
 * parser accepts. Quoted, it is compared as the string it is.
 */
private val unquotedTemplateValue =
    Regex("""^(\s*(?:- )?[\w.-]+: )(\{\{.*}})\s*$""", RegexOption.MULTILINE)

private fun quoteTemplateValues(text: String) =
    unquotedTemplateValue.replace(text) {
      it.groupValues[1] + json.writeValueAsString(it.groupValues[2])
    }

/** What a chart's `.Release.Service` is under Tanka and under `helm template`. */
private val helmReleaseServices = setOf("Helmraiser", "Helm")

/**
 * What Tanka adds to a Helm chart's render and `helm template` does not: its `managed-by` label and
 * the explicit nulls of the chart's empty values. The `checksum/` annotations hash the ConfigMaps,
 * which are compared by content, so their formatting would make them differ anyway.
 */
@Suppress("UNCHECKED_CAST")
private fun withoutTankaArtifacts(value: Any?): Any? =
    when (value) {
      is Map<*, *> ->
          value
              .filterValues { it != null }
              .filterNot { (key, it) ->
                key == "app.kubernetes.io/managed-by" && it in helmReleaseServices
              }
              .mapValues { (key, it) ->
                if (key.toString().startsWith("checksum/")) "<checksum>"
                else withoutTankaArtifacts(it)
              }
              .toMutableMap()
      is List<*> -> value.map(::withoutTankaArtifacts)
      // Jsonnet writes the large integers of the CRDs as decimals.
      is Number -> value.toDouble()
      else -> value
    }

/** Kinds outside any namespace: Tanka gives some of them one, which the API server ignores. */
private val clusterScopedKinds = setOf("IngressClass", "ClusterRole", "ClusterRoleBinding")

@Suppress("UNCHECKED_CAST")
private fun withoutNamespaceIfClusterScoped(doc: MutableMap<String, Any?>) {
  if (doc["kind"] in clusterScopedKinds)
      (doc["metadata"] as? MutableMap<String, Any?>)?.remove("namespace")
}

private fun write(resources: List<Resource>, out: File) {
  resources.forEach {
    val file = out.resolve("${it.app}/${it.kind}-${it.name}.yaml")
    file.parentFile.mkdirs()
    file.writeText(yaml.writeValueAsString(it.body))
  }
}

// Usage: goldenDir actualDir outDir [apps] (apps default to those present in actualDir)
fun main(args: Array<String>) {
  val (goldenDir, actualDir, outDir) = args.take(3).map(::File)
  val actual = readResources(actualDir)
  val apps = args.drop(3).toSet().ifEmpty { actual.map { it.app }.toSet() }

  write(readResources(goldenDir).filter { it.app in apps }, outDir.resolve("golden"))
  write(actual.filter { it.app in apps }, outDir.resolve("actual"))
}
