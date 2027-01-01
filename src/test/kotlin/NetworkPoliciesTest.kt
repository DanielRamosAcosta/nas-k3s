import dsl.App
import dsl.AppScope
import dsl.RootScope
import dsl.networking.ApiServer
import dsl.networking.ClusterNetwork
import dsl.networking.DenyByDefault
import dsl.networking.ForeignPods
import dsl.networking.NetworkPolicies
import dsl.networking.PodPort
import dsl.networking.PodSelector
import dsl.networking.ReachableFromAnywhere
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.ClusterAccess
import dsl.pod.PodScope
import dsl.prometheus.Scrape
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import dsl.workloads.Job
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicy
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyPeer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import platform.Internet
import platform.NasPolicies

private val cluster =
    ClusterNetwork(
        dns = PodSelector("kube-system", mapOf("k8s-app" to "kube-dns")),
        node = "192.0.2.1",
        ingressController = PodSelector("system", mapOf("name" to "ingress")),
        metricsCollector = PodSelector("monitoring", mapOf("name" to "metrics")),
    )

private val server = ServiceRef("server", 5432, "databases")
private const val DNS = "kube-system 53/UDP 53/TCP"

class NetworkPoliciesTest {
  @Test
  fun `a pod that declares nothing is closed in both directions`() {
    val policy = synth { App("lonely", "media") { workload() } }.policy("lonely")

    assertEquals(listOf("Ingress", "Egress"), policy.spec.policyTypes)
    assertEquals(mapOf("name" to "lonely"), policy.spec.podSelector.matchLabels)
    assertEquals(emptyList<String>(), policy.ingress())
    assertEquals(emptyList<String>(), policy.egress())
  }

  @Test
  fun `a connection declared by the client opens both ends, and DNS`() {
    val root = synth {
      App("client", "media") { workload { Reaches(server) } }
      App("server", "databases") { serve(server) }
    }

    assertEquals(listOf(DNS, "databases/server 5432/TCP"), root.policy("client").egress())
    assertEquals(emptyList<String>(), root.policy("client").ingress())
    assertEquals(listOf("media/client 5432/TCP"), root.policy("server").ingress())
    assertEquals(emptyList<String>(), root.policy("server").egress())
  }

  @Test
  fun `every pod may ask the DNS, which k3s deploys`() {
    val root = synth {
      App("k3s", "kube-system") {
        ForeignPods("coredns", cluster.dns) { Reaches(ApiServer) }
        DenyByDefault("media")
      }
    }
    val dns = root.policy("coredns").spec.ingress.single()

    assertEquals(emptyMap<String, String>(), dns.from.single().namespaceSelector.matchLabels)
    assertEquals(listOf("53/UDP", "53/TCP"), dns.ports.map { "${it.port.intVal}/${it.protocol}" })
  }

  @Test
  fun `denying by default selects every pod of the namespace and opens nothing`() {
    val policy = synth {
      App("k3s", "kube-system") { DenyByDefault("media") }
    }
        .policy("deny-by-default-media")

    assertEquals("media", policy.metadata.namespace)
    assertEquals(emptyMap<String, String>(), policy.spec.podSelector.matchLabels)
    assertEquals(listOf("Ingress", "Egress"), policy.spec.policyTypes)
    assertEquals(emptyList<String>(), policy.ingress() + policy.egress())
  }

  @Test
  fun `routes, scrapes and API access need nothing else`() {
    val web = ServiceRef("web", 80, "media")
    val policy = synth {
      App("web", "media") {
        serve(web) {
          ClusterAccess { ListWatch("", "pods") }
          containers.single().Scrape(9090)
        }
        IngressRoute(web, at = "web.example.com")
      }
    }
        .policy("web")

    assertEquals(listOf("system/ingress 80/TCP", "monitoring/metrics 9090/TCP"), policy.ingress())
    assertEquals(listOf(DNS, "192.0.2.1/32 6443/TCP"), policy.egress())
  }

  @Test
  fun `the metrics collector reaches everything that is scraped`() {
    val policy = synth {
      App("metrics", "monitoring") { workload { Reaches(PodPort(cluster.dns, 9153)) } }
      App("web", "media") { workload { containers.single().Scrape(9090) } }
    }
        .policy("metrics")

    assertEquals(listOf(DNS, "kube-system 9153/TCP", "media/web 9090/TCP"), policy.egress())
  }

  @Test
  fun `the ingress controller reaches only what has a route`() {
    val web = ServiceRef("web", 80, "media")
    val policy = synth {
      App("ingress", "system") { workload() }
      App("server", "databases") { serve(server) }
      App("web", "media") {
        serve(web)
        IngressRoute(web, at = "web.example.com")
      }
    }
        .policy("ingress")

    assertEquals(listOf(DNS, "media/web 80/TCP"), policy.egress())
  }

  @Test
  fun `a pod takes connections from outside only on the ports it says`() {
    val policy = synth {
      App("game", "games") { workload { ReachableFromAnywhere(25565) } }
    }
        .policy("game")

    assertEquals(listOf("0.0.0.0/0 25565/TCP"), policy.ingress())
    assertEquals(emptyList<String>(), policy.egress())
  }

  @Test
  fun `a pod on the network of the host is reached at the address of the node`() {
    val root = synth {
      App("client", "media") { workload { Reaches(server) } }
      App("server", "databases") { serve(server) { HostNetwork() } }
    }

    assertEquals(listOf(DNS, "192.0.2.1/32 5432/TCP"), root.policy("client").egress())
    assertTrue(root.policies().none { it.metadata.name == "server" })
  }

  @Test
  fun `a job is selected by a name that does not change with its content`() {
    val root = synth {
      App("server", "databases") {
        serve(server)
        Job("create-user") {
          Reaches(server)
          Container("image")
        }
      }
    }

    assertEquals(listOf("databases/server-create-user 5432/TCP"), root.policy("server").ingress())
    val job = root.apps.single().objects.single { it.kind == "Job" }
    val labels = (job as io.fabric8.kubernetes.api.model.batch.v1.Job).spec.template.metadata.labels
    assertEquals(root.policy("server-create-user").spec.podSelector.matchLabels, labels)
  }

  @Test
  fun `the internet never includes the private ranges`() {
    val policy = synth {
      App("browser", "media") { workload { Reaches(Internet.https) } }
    }
        .policy("browser")
    val block = policy.spec.egress.last().to.single().ipBlock

    assertEquals("0.0.0.0/0", block.cidr)
    assertTrue(block.except.containsAll(listOf("10.0.0.0/8", "192.168.0.0/16", "100.64.0.0/10")))
  }

  @Test
  fun `the ports of one server are opened together`() {
    val admin = server.onPort(9090)
    val root = synth {
      App("client", "media") { workload { Reaches(server, admin) } }
      App("server", "databases") {
        val pod = Deployment {
          Container("image") {
            Port("main", server.port)
            Port("admin", admin.port)
          }
        }
        Service(server, exposing = pod)
      }
    }

    assertEquals(listOf("media/client 5432/TCP 9090/TCP"), root.policy("server").ingress())
  }

  @Test
  fun `any port still means one protocol`() {
    val policy = synth {
      App("peer", "arr") { workload { Reaches(Internet.anyTcpPort) } }
    }
        .policy("peer")
    val port = policy.spec.egress.last().ports.single()

    assertEquals("TCP", port.protocol)
    assertEquals(null, port.port)
  }

  @Test
  fun `naming the service of another app without declaring it fails`() {
    val error =
        assertThrows(IllegalStateException::class.java) {
          synth {
            App("client", "media") {
              workload { containers.single().Env { Value("DB_HOST", server.host) } }
            }
            App("server", "databases") { serve(server) }
          }
        }

    assertTrue("client -> server.databases.svc.cluster.local" in error.message.orEmpty())
  }

  @Test
  fun `reaching a service nobody emits fails`() {
    assertThrows(IllegalStateException::class.java) {
      synth { App("client", "media") { workload { Reaches(server) } } }
    }
  }
}

private fun synth(content: RootScope.() -> Unit) =
    RootScope(NasPolicies).apply {
      content()
      NetworkPolicies(cluster)
    }

private fun AppScope.workload(content: PodScope.() -> Unit = {}) = Deployment {
  Container("image")
  content()
}

private fun AppScope.serve(service: ServiceRef, content: PodScope.() -> Unit = {}) {
  val pod = Deployment {
    Container("image") { Port("main", service.port) }
    content()
  }
  Service(service, exposing = pod)
}

private fun RootScope.policies() = apps.flatMap { it.objects }.filterIsInstance<NetworkPolicy>()

private fun RootScope.policy(name: String) = policies().single { it.metadata.name == name }

private fun NetworkPolicy.ingress() =
    spec.ingress.map { rule ->
      describe(rule.from, rule.ports.map { "${it.port.intVal}/${it.protocol}" })
    }

private fun NetworkPolicy.egress() =
    spec.egress.map { rule ->
      describe(rule.to, rule.ports.map { "${it.port.intVal}/${it.protocol}" })
    }

private fun describe(peers: List<NetworkPolicyPeer>, ports: List<String>): String {
  val peer = peers.single()
  val name =
      peer.ipBlock?.cidr
          ?: run {
            val namespace = peer.namespaceSelector.matchLabels.values.single()
            val pods = peer.podSelector.matchLabels
            if ("k8s-app" in pods) namespace else "$namespace/${pods.values.single()}"
          }
  return (listOf(name) + ports).joinToString(" ")
}
