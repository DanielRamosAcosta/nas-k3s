import namespaces.arr.deluge.Deluge
import namespaces.arr.jdownloader.JDownloader
import namespaces.arr.laligaproxy.LaligaProxy
import namespaces.arr.lidarr.Lidarr
import namespaces.arr.norznab.Norznab
import namespaces.arr.prowlarr.Prowlarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.slskd.Slskd
import namespaces.arr.sonarr.Sonarr
import namespaces.auth.authelia.Authelia
import namespaces.business.facturascripts.FacturaScripts
import namespaces.business.facturascripts.FacturaScriptsOidcClient
import namespaces.business.wger.Wger
import namespaces.business.wger.WgerOidcClient
import namespaces.communications.matrix.Matrix
import namespaces.communications.matrix.SynapseOidcClient
import namespaces.databases.couchdb.CouchDb
import namespaces.databases.couchdb.CouchDbAuthBruteForce
import namespaces.databases.mariadb.MariaDb
import namespaces.databases.postgres.Postgres
import namespaces.databases.valkey.Valkey
import namespaces.games.minecraft.Minecraft
import namespaces.media.beets.Beets
import namespaces.media.grimmory.Grimmory
import namespaces.media.grimmory.GrimmoryOidcClient
import namespaces.media.immich.Immich
import namespaces.media.immich.ImmichOidcClient
import namespaces.media.invidious.Invidious
import namespaces.media.jellyfin.Jellyfin
import namespaces.media.jellyfin.JellyfinOidcClient
import namespaces.media.navidrome.Navidrome
import namespaces.media.seerr.Seerr
import namespaces.media.seerr.SeerrApiWhitelist
import namespaces.media.seerr.SeerrOidcClient
import namespaces.media.sftpgo.Sftpgo
import namespaces.media.sftpgo.SftpgoOidcClient
import namespaces.monitoring.alloy.Alloy
import namespaces.monitoring.blackboxexporter.BlackboxExporter
import namespaces.monitoring.grafana.Grafana
import namespaces.monitoring.grafana.GrafanaOidcClient
import namespaces.monitoring.kubestatemetrics.KubeStateMetrics
import namespaces.monitoring.loki.Loki
import namespaces.monitoring.nodeexporter.NodeExporter
import namespaces.monitoring.nutexporter.NutExporter
import namespaces.monitoring.scraparr.Scraparr
import namespaces.monitoring.smartctlexporter.SmartctlExporter
import namespaces.monitoring.victoriametrics.VictoriaMetrics
import namespaces.system.argocd.ArgoCd
import namespaces.system.argocd.ArgoCdCliOidcClient
import namespaces.system.argocd.ArgoCdOidcClient
import namespaces.system.cloudflare.Cloudflare
import namespaces.system.crowdsec.Crowdsec
import namespaces.system.genericdeviceplugin.GenericDevicePlugin
import namespaces.system.gluetun.Gluetun
import namespaces.system.reloader.Reloader
import namespaces.system.sealedsecrets.SealedSecrets
import namespaces.system.smtprelay.SmtpRelay
import namespaces.system.traefik.Traefik
import platform.Nas

fun main() = Nas {
  val valkey =
      Valkey(
          "valkey/valkey:9.2.2-alpine",
          exporterImage = "docker.io/oliver006/redis_exporter:v1.99.0",
      )
  val postgres =
      Postgres(
          "ghcr.io/immich-app/postgres:17-vectorchord0.4.3-pgvector0.8.0-pgvectors0.3.0",
          exporterImage = "quay.io/prometheuscommunity/postgres-exporter:v0.21.1",
      )
  SealedSecrets(chartVersion = "2.18.4")
  Reloader(chartVersion = "2.2.9")
  val mail = SmtpRelay("boky/postfix:v5.2.1")
  Cloudflare(ddnsImage = "docker.io/favonia/cloudflare-ddns:1.18.0")
  GenericDevicePlugin(
      "ghcr.io/squat/generic-device-plugin:382f3461ae87b65c8a821ae65feccf346bbad792"
  )
  val loki = Loki("docker.io/grafana/loki:3.7.11")
  Alloy("docker.io/grafana/alloy:v1.22.1", loki = loki)
  val crowdsec =
      Crowdsec(
          chartVersion = "0.23.0",
          database = postgres,
          whitelists = listOf(SeerrApiWhitelist),
          scenarios = listOf(CouchDbAuthBruteForce),
          logs = loki,
      )
  Traefik(
      chartVersion = "39.0.5",
      acmeEmail = "danielramosacosta1@gmail.com",
      crowdsec = crowdsec,
  )
  val authelia =
      Authelia(
          "ghcr.io/authelia/authelia:4.39.28",
          database = postgres,
          mail = mail,
          clients =
              listOf(
                  ImmichOidcClient,
                  SftpgoOidcClient,
                  JellyfinOidcClient,
                  GrimmoryOidcClient,
                  SeerrOidcClient,
                  GrafanaOidcClient,
                  FacturaScriptsOidcClient,
                  WgerOidcClient,
                  SynapseOidcClient,
                  ArgoCdOidcClient,
                  ArgoCdCliOidcClient,
              ),
      )
  ArgoCd(chartVersion = "9.4.10", sso = authelia, cache = valkey)
  CouchDb(
      "docker.io/apache/couchdb:3.5.4",
      exporterImage = "docker.io/gesellix/couchdb-prometheus-exporter:v30.17.0",
      curlImage = "docker.io/curlimages/curl:8.23.0",
      crowdsec = crowdsec,
  )
  val mariadb =
      MariaDb(
          "lscr.io/linuxserver/mariadb:11.4.8-r0-ls201",
          exporterImage = "quay.io/prometheus/mysqld-exporter:v0.21.0",
      )

  Seerr("ghcr.io/danielramosacosta/seerr:sha-d2a5a2b", database = postgres)
  Sftpgo("docker.io/drakkan/sftpgo:v2.8.0-alpine", database = postgres, sso = authelia)
  val jellyfin = Jellyfin("docker.io/jellyfin/jellyfin:10.11.11")
  Grimmory("grimmory/grimmory:v3.5.1", database = mariadb)
  Immich(
      image = "ghcr.io/immich-app/immich-server:v3.4.2",
      machineLearningImage = "ghcr.io/immich-app/immich-machine-learning:v3.4.2",
      exporterImage = "eithan1231/immich-exporter:2025-05-12-commit-241dce4",
      database = postgres,
      cache = valkey,
      sso = authelia,
      mail = mail,
      crowdsec = crowdsec,
  )
  Invidious(
      "quay.io/invidious/invidious:2.20261114.0",
      companionImage = "quay.io/invidious/invidious-companion:2026.11.27-2476628",
      database = postgres,
  )
  FacturaScripts(
      "docker.io/facturascripts/facturascripts:2026.72",
      rsyncImage = "instrumentisto/rsync-ssh:alpine3.23-r3",
      database = postgres,
  )
  Wger(
      "docker.io/wger/server:2.7",
      nginxImage = "docker.io/nginx:1.31.11-alpine",
      database = postgres,
      cache = valkey,
      mail = mail,
      sso = authelia,
  )
  Matrix(
      synapseImage = "ghcr.io/element-hq/synapse:v1.166.0",
      bridgeImage = "dock.mau.dev/mautrix/whatsapp:v0.2611.0",
      database = postgres,
      sso = authelia,
  )
  Minecraft(
      "docker.io/itzg/minecraft-server:java25",
      routerImage = "docker.io/itzg/mc-router:1.57.4",
      exporterImage = "docker.io/itzg/mc-monitor:1.21.1",
      backupImage = "docker.io/itzg/mc-backup:2026.11.2",
      nginxImage = "docker.io/nginx:1.31.11-alpine",
  )
  Navidrome("docker.io/deluan/navidrome:0.64.2")

  val radarr = Radarr("ghcr.io/hotio/radarr:release-7.0.3.10918")
  val sonarr = Sonarr("ghcr.io/hotio/sonarr:release-4.0.20.3014")
  val lidarr = Lidarr("ghcr.io/hotio/lidarr:release-3.1.6.5079")
  Prowlarr("ghcr.io/hotio/prowlarr:release-2.7.0.5723", busyboxImage = "busybox:1.38.0")
  Deluge(
      "docker.io/linuxserver/deluge:2.2.0",
      exporterImage = "docker.io/ngosang/deluge-exporter:1.0.2",
  )
  JDownloader("docker.io/jlesage/jdownloader-2:v26.11.2")
  Slskd("slskd/slskd:0.26.2")
  val vpn = Gluetun("ghcr.io/qdm12/gluetun:v3.41.3")
  val laliga = LaligaProxy("ghcr.io/danielramosacosta/laliga-proxy:main-26782b7", vpn = vpn)
  Norznab("ghcr.io/danielramosacosta/norznab:main-26acf44", cache = valkey, laliga = laliga)
  Beets("lscr.io/linuxserver/beets:2.6.1-ls311")

  NodeExporter("quay.io/prometheus/node-exporter:v1.13.1")
  SmartctlExporter("quay.io/prometheuscommunity/smartctl-exporter:v0.15.0")
  val nut = NutExporter("ghcr.io/druggeri/nut_exporter:3.3.0")
  val blackbox = BlackboxExporter("quay.io/prometheus/blackbox-exporter:v0.29.1")
  val kubeStateMetrics =
      KubeStateMetrics("registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.20.0")
  val metrics =
      VictoriaMetrics(
          "victoriametrics/victoria-metrics:v1.156.0-enterprise",
          nut = nut,
          blackbox = blackbox,
          kubeStateMetrics = kubeStateMetrics,
      )
  Grafana(
      "docker.io/grafana/grafana-oss:13.0.2",
      database = postgres,
      sso = authelia,
      mail = mail,
      logs = loki,
      metrics = metrics,
  )
  Scraparr(
      "ghcr.io/thecfu/scraparr:3.2.1",
      jellyfin = jellyfin,
      radarr = radarr,
      sonarr = sonarr,
      lidarr = lidarr,
  )
}
