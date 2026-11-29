import databases.postgres.Postgres
import databases.valkey.Valkey
import dsl.render
import media.seerr.Seerr

fun main() = render {
  Valkey("valkey/valkey:9.2.1-alpine")
  Seerr("ghcr.io/danielramosacosta/seerr:sha-d2a5a2b")
  Postgres("ghcr.io/immich-app/postgres:17-vectorchord0.4.3-pgvector0.8.0-pgvectors0.3.0")
}
