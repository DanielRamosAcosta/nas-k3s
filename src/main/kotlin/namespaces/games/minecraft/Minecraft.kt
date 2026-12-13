package namespaces.games.minecraft

import dsl.RootScope
import dsl.networking.PortNaming
import dsl.networking.Service
import dsl.networking.ServiceType
import dsl.pod.NamespaceAccess
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.CronJob
import dsl.workloads.Deployment
import dsl.workloads.Schedule
import dsl.workloads.StatefulSet
import kotlin.time.Duration.Companion.seconds
import platform.App
import platform.AppData
import platform.ColdData
import platform.Exporter
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.StatefulProbes
import platform.Timezone
import platform.Variables
import platform.publishing

private const val PORT = 25565
private const val PAUSED_MARKER = "/data/.paused"

/**
 * A Paper server that sleeps when nobody plays: mc-router wakes it up on the first connection and
 * scales it down after an idle hour. Nightly restic backups and a squaremap web map.
 */
context(_: RootScope)
fun Minecraft(
    image: String,
    routerImage: String,
    exporterImage: String,
    backupImage: String,
    nginxImage: String,
) =
    App("minecraft", Namespace.GAMES) {
      val rcon = SealedSecret(MinecraftRconSecret.entries, purpose = "rcon")
      val restic = SealedSecret(MinecraftResticSecret.entries, purpose = "restic")

      val server = StatefulSet {
        // mc-router scales it between zero and one.
        replicas = null
        governedByItsService = true
        RunAs(user = 1000, group = 1000)
        TerminationGracePeriod(90.seconds)
        Container(image) {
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
                "DIFFICULTY" to "hard",
                "MOTD" to "§c§lE§6§ls§e§lc§a§lr§b§lo§9§lt§d§lo§c§ln§6§le§e§lt§a§la",
                "MODRINTH_PROJECTS" to "squaremap",
            )
            Secret(rcon)
            Timezone()
          }
          Mounts {
            AppData(at = "/data")
            Volume(emptyDir("tmp"), at = "/tmp")
          }
          Requests(cpu = "1", memory = "6Gi")
          Limits(memory = "6Gi")
          Unprivileged()
          ReadOnlyRootFilesystem()
          RuntimeDefaultSeccomp()
          PreStop("/bin/sh", "-c", "touch $PAUSED_MARKER")
          PostStart("/bin/sh", "-c", "rm -f $PAUSED_MARKER")
          StatefulProbes(tcp())
        }
      }
      val minecraft =
          Service.exposing(
              server,
              // mc-router routes to the port named `minecraft`, and to this Service by default.
              portNaming = PortNaming.PORT,
              annotations = mapOf("mc-router.itzg.me/defaultServer" to "true"),
          )

      val router =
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
            Container(routerImage) {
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
      Service.exposing(router, type = ServiceType.LOAD_BALANCER)

      Exporter(exporterImage, port = 8080, probe = http("/metrics")) {
        Args("export-for-prometheus", "--servers=${minecraft.host}")
      }

      CronJob("backup", Schedule.daily(hour = 5)) {
        RunAs(user = 1000, group = 1000)
        Container(backupImage) {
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
            Secret(
                MinecraftRconSecret.RCON_PASSWORD.key,
                rcon,
                MinecraftRconSecret.RCON_PASSWORD.key,
            )
          }
          Mounts {
            AppData(at = "/data", readOnly = true)
            ColdData(at = "/backups")
          }
        }
      }

      val map =
          Deployment("squaremap") {
            Container("nginx", nginxImage) {
              Port(80)
              Mounts {
                AppData("plugins/squaremap/web", at = "/usr/share/nginx/html", readOnly = true)
                File("default.conf", "/etc/nginx/conf.d")
              }
              StandardProbes(http("/"))
            }
          }
      IngressRoute.publishing(Service.exposing(map), at = PublicHost("mcmap"))
    }
