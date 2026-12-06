import dsl.render
import namespaces.arr.lidarr.Lidarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import namespaces.databases.mariadb.MariaDb
import namespaces.databases.postgres.Postgres
import namespaces.databases.valkey.Valkey
import namespaces.media.grimmory.Grimmory
import namespaces.media.immich.Immich
import namespaces.media.invidious.Invidious
import namespaces.media.jellyfin.Jellyfin
import namespaces.media.navidrome.Navidrome
import namespaces.media.seerr.Seerr
import namespaces.media.sftpgo.Sftpgo

fun main() = render {
  val valkey =
      Valkey(
          "valkey/valkey:9.2.1-alpine",
          exporterImage = "docker.io/oliver006/redis_exporter:v1.99.0",
      )
  val postgres =
      Postgres(
          "ghcr.io/immich-app/postgres:17-vectorchord0.4.3-pgvector0.8.0-pgvectors0.3.0",
          exporterImage = "quay.io/prometheuscommunity/postgres-exporter:v0.21.1",
      )
  val mariadb =
      MariaDb(
          "lscr.io/linuxserver/mariadb:11.4.8-r0-ls201",
          exporterImage = "quay.io/prometheus/mysqld-exporter:v0.21.0",
      )

  Seerr("ghcr.io/danielramosacosta/seerr:sha-d2a5a2b", database = postgres)
  Sftpgo("docker.io/drakkan/sftpgo:v2.7.6-alpine")
  Jellyfin("docker.io/jellyfin/jellyfin:10.11.11")
  Grimmory("grimmory/grimmory:v3.5.1", database = mariadb)
  Immich(
      image = "ghcr.io/immich-app/immich-server:v3.4.2",
      machineLearningImage = "ghcr.io/immich-app/immich-machine-learning:v3.4.2",
      exporterImage = "eithan1231/immich-exporter:2025-05-12-commit-241dce4",
      database = postgres,
      cache = valkey,
  )
  Invidious(
      "quay.io/invidious/invidious:2.20261114.0",
      companionImage = "quay.io/invidious/invidious-companion:2026.11.27-2476628",
  )
  Navidrome("docker.io/deluan/navidrome:0.64.2")

  Radarr("ghcr.io/hotio/radarr:release-7.0.3.10918")
  Sonarr("ghcr.io/hotio/sonarr:release-4.0.20.3014")
  Lidarr("ghcr.io/hotio/lidarr:release-3.1.6.5079")
}
