import dsl.render
import namespaces.databases.postgres.Postgres
import namespaces.databases.valkey.Valkey
import namespaces.media.grimmory.Grimmory
import namespaces.media.jellyfin.Jellyfin
import namespaces.media.seerr.Seerr
import namespaces.media.sftpgo.Sftpgo

fun main() = render {
  Valkey("valkey/valkey:9.2.1-alpine")
  Seerr("ghcr.io/danielramosacosta/seerr:sha-d2a5a2b")
  Sftpgo("docker.io/drakkan/sftpgo:v2.7.6-alpine")
  Jellyfin("docker.io/jellyfin/jellyfin:10.11.11")
  Grimmory("grimmory/grimmory:v3.5.1")
  Postgres("ghcr.io/immich-app/postgres:17-vectorchord0.4.3-pgvector0.8.0-pgvectors0.3.0")
}
