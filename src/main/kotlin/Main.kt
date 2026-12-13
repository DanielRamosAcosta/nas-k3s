import dsl.render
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
import namespaces.databases.couchdb.CouchDb
import namespaces.databases.couchdb.CouchDbAuthBruteForce
import namespaces.databases.mariadb.MariaDb
import namespaces.databases.postgres.Postgres
import namespaces.databases.valkey.Valkey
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
import namespaces.monitoring.blackboxexporter.BlackboxExporter
import namespaces.monitoring.kubestatemetrics.KubeStateMetrics
import namespaces.monitoring.nodeexporter.NodeExporter
import namespaces.monitoring.nutexporter.NutExporter
import namespaces.monitoring.scraparr.Scraparr
import namespaces.monitoring.smartctlexporter.SmartctlExporter
import namespaces.system.crowdsec.Crowdsec
import namespaces.system.gluetun.Gluetun
import namespaces.system.smtprelay.SmtpRelay
import platform.NasPolicies

fun main() =
    render(NasPolicies) {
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
      val mail = SmtpRelay("boky/postfix:v5.2.1")
      val crowdsec =
          Crowdsec(
              chartVersion = "0.23.0",
              database = postgres,
              whitelists = listOf(SeerrApiWhitelist),
              scenarios = listOf(CouchDbAuthBruteForce),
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
                  ),
          )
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
      NutExporter("ghcr.io/druggeri/nut_exporter:3.3.0")
      BlackboxExporter("quay.io/prometheus/blackbox-exporter:v0.29.1")
      KubeStateMetrics("registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.20.0")
      Scraparr(
          "ghcr.io/thecfu/scraparr:3.2.1",
          jellyfin = jellyfin,
          radarr = radarr,
          sonarr = sonarr,
          lidarr = lidarr,
      )
    }
