package namespaces.system.traefik

/**
 * The subset of the `traefik` chart's values we set; every other one keeps the chart's default.
 * Reference: https://github.com/traefik/traefik-helm-chart/blob/master/traefik/values.yaml
 */
internal data class TraefikValues(
    val priorityClassName: String,
    val tolerations: List<Toleration>,
    val certificatesResolvers: Map<String, CertificatesResolver>,
    val experimental: Experimental,
    val env: List<EnvVar>,
    val deployment: Deployment,
    val additionalVolumeMounts: List<VolumeMount>,
    val updateStrategy: UpdateStrategy,
    val ports: Ports,
    val accessLog: AccessLogs,
    val service: ChartService,
)

internal data class Toleration(val key: String, val operator: String, val effect: String? = null)

internal data class Experimental(val plugins: Map<String, Plugin>)

internal data class Plugin(val moduleName: String, val version: String)

internal data class EnvVar(val name: String, val valueFrom: ValueFrom)

internal data class ValueFrom(val secretKeyRef: SecretKeyRef)

internal data class SecretKeyRef(val name: String, val key: String)

internal data class CertificatesResolver(val acme: Acme)

internal data class Acme(
    val email: String,
    /** Where the issued certificates are kept, so they survive the pod. */
    val storage: String,
    val dnsChallenge: DnsChallenge,
)

/** Proves the domain through a TXT record; reads the provider's token from the environment. */
internal data class DnsChallenge(val provider: String)

internal data class Deployment(val additionalVolumes: List<Volume>)

internal data class Volume(
    val name: String,
    val hostPath: HostPath? = null,
    val secret: SecretVolume? = null,
)

internal data class HostPath(val path: String, val type: String)

internal data class SecretVolume(val secretName: String)

internal data class VolumeMount(
    val name: String,
    val mountPath: String,
    val readOnly: Boolean? = null,
)

internal data class UpdateStrategy(val rollingUpdate: RollingUpdate)

internal data class RollingUpdate(val maxUnavailable: Int, val maxSurge: Int)

internal data class Ports(val web: EntryPoint, val websecure: EntryPoint)

internal data class EntryPoint(
    /** Port of the NAS itself where the entry point listens. */
    val hostPort: Int,
    val http: PortHttp? = null,
    val forwardedHeaders: ForwardedHeaders,
    val transport: Transport? = null,
)

/** Proxies whose X-Forwarded-* headers Traefik believes. */
internal data class ForwardedHeaders(val trustedIPs: List<String>)

internal data class Transport(val respondingTimeouts: RespondingTimeouts)

/** [readTimeout] bounds reading the whole request, body included. */
internal data class RespondingTimeouts(val readTimeout: String)

internal data class PortHttp(val redirections: Redirections)

internal data class Redirections(val entryPoint: RedirectionTarget)

internal data class RedirectionTarget(val to: String, val scheme: String)

/** One line per request, with its status, size and duration. */
internal data class AccessLogs(val enabled: Boolean, val format: String)

internal data class ChartService(val spec: ServiceSpec)

internal data class ServiceSpec(val type: String, val ipFamilyPolicy: String)
