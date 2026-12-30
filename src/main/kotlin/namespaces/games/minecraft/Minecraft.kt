package namespaces.games.minecraft

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.get
import dsl.networking.Service
import dsl.networking.ServiceType
import dsl.pod.Gi
import dsl.pod.NamespaceAccess
import dsl.pod.cores
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.CronJob
import dsl.workloads.Deployment
import dsl.workloads.Schedule
import dsl.workloads.StatefulSet
import kotlin.time.Duration.Companion.seconds
import platform.AppData
import platform.Cluster
import platform.ColdData
import platform.Exporter
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.StatefulProbes
import platform.Timezone
import platform.Variables
import versions.Images

private const val PORT = 25565
private const val PAUSED_MARKER = "/data/.paused"

/**
 * A Paper server that sleeps when nobody plays: mc-router wakes it up on the first connection and
 * scales it down after an idle hour. Nightly restic backups and a squaremap web map.
 */
object Minecraft : NasApp("minecraft", Namespace.GAMES) {
  private val minecraft = service(PORT)
  private val router = service(PORT, purpose = "router")
  private val map = service(80, purpose = "squaremap")

  override fun AppScope.declare(cluster: Cluster) {
    val rcon = SealedSecret(MinecraftRconSecret.entries, purpose = "rcon")
    val whitelist = SealedSecret(MinecraftWhitelistSecret.entries, purpose = "whitelist")
    val restic = SealedSecret(MinecraftResticSecret.entries, purpose = "restic")
    val nginxConfig = ConfigMap("default.conf")

    val server = StatefulSet {
      // mc-router scales it between zero and one.
      replicas = null
      governedByItsService = true
      RunAs(user = 1000, group = 1000)
      TerminationGracePeriod(90.seconds)
      Container(Images.MINECRAFT) {
        Port("minecraft", PORT)
        Port("rcon", 25575)
        Env {
          Variables(
              "EULA" to "TRUE",
              "TYPE" to "PAPER",
              "VERSION" to "26.3",
              "PAPER_BUILD" to 174,
              "PAPER_CHANNEL" to "experimental",
              "MEMORY" to "4G",
              "USE_AIKAR_FLAGS" to true,
              "OPS" to "Duning",
              "EXISTING_OPS_FILE" to "SYNCHRONIZE",
              "EXISTING_WHITELIST_FILE" to "SYNCHRONIZE",
              "DIFFICULTY" to "hard",
              "MOTD" to "§c§lE§6§ls§e§lc§a§lr§b§lo§9§lt§d§lo§c§ln§6§le§e§lt§a§la",
              "MODRINTH_PROJECTS" to "squaremap",
          )
          Secret(rcon)
          Secret(whitelist)
          Timezone()
        }
        Mounts {
          AppData() at "/data"
          emptyDir("tmp") at "/tmp"
        }
        Requests(cpu = 1.cores, memory = 6.Gi)
        Limits(memory = 6.Gi)
        Unprivileged()
        ReadOnlyRootFilesystem()
        RuntimeDefaultSeccomp()
        PreStop("/bin/sh", "-c", "touch $PAUSED_MARKER")
        PostStart("/bin/sh", "-c", "rm -f $PAUSED_MARKER")
        StatefulProbes(tcp())
      }
    }
    Service(
        minecraft,
        exposing = server,
        // mc-router routes to this Service by default.
        annotations = mapOf("mc-router.itzg.me/defaultServer" to "true"),
    )

    val routerDeployment =
        Deployment("router") {
          NamespaceAccess {
            ListWatch("", "services")
            ListWatch("apps", "statefulsets")
            Allow(
                "apps",
                listOf("statefulsets", "statefulsets/scale"),
                "get",
                "update",
                "patch",
                names = listOf(server.name),
            )
          }
          Container(Images.MINECRAFT_ROUTER) {
            Port("minecraft", PORT)
            Args(
                "--in-kube-cluster",
                "--auto-scale-up",
                "--auto-scale-down",
                "--auto-scale-down-after=1h",
                "--auto-scale-asleep-motd=Servidor dormido — conéctate para despertarlo",
                "--auto-scale-loading-motd=Arrancando el servidor, reconéctate en unos segundos",
            )
            Env { PodNamespace("KUBE_NAMESPACE") }
            NonRoot()
            ReadOnlyRootFilesystem()
            Unprivileged()
            RuntimeDefaultSeccomp()
            StandardProbes(tcp())
          }
        }
    Service(router, exposing = routerDeployment, type = ServiceType.LOAD_BALANCER)

    Exporter(Images.MINECRAFT_EXPORTER, port = 8080, probe = tcp()) {
      Args("export-for-prometheus", "--servers=${minecraft.host}")
    }

    CronJob("backup", Schedule.daily(hour = 5)) {
      RunAs(user = 1000, group = 1000)
      Container(Images.MINECRAFT_BACKUP) {
        Args("now")
        Env {
          Variables(
              "BACKUP_METHOD" to "restic",
              "RESTIC_REPOSITORY" to "/backups",
              "RESTIC_HOST" to "minecraft",
              "PRUNE_RESTIC_RETENTION" to "--keep-daily 7 --keep-weekly 4 --keep-monthly 6",
              "RCON_HOST" to minecraft.name,
              "BACKUP_NAME" to "minecraft",
          )
          Secret(restic)
          MinecraftRconSecret.RCON_PASSWORD.key from rcon[MinecraftRconSecret.RCON_PASSWORD]
        }
        Mounts {
          Mount(AppData(), at = "/data", readOnly = true)
          ColdData() at "/backups"
        }
      }
    }

    val mapDeployment =
        Deployment("squaremap") {
          Container("nginx", Images.NGINX) {
            Port(80)
            Mounts {
              Mount(AppData("plugins/squaremap/web"), at = "/usr/share/nginx/html", readOnly = true)
              nginxConfig at "/etc/nginx/conf.d"
            }
            StandardProbes(http("/"))
          }
        }
    Service(map, exposing = mapDeployment)
    IngressRoute(map, at = PublicHost("mcmap"))
  }
}
