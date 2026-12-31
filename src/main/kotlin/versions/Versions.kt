package versions

import dsl.helm.Chart

/** Every image the NAS runs, `<image>:<tag>`, one per line for Renovate. */
object Images {
  const val ALLOY = "docker.io/grafana/alloy:v1.23.0"
  const val AUTHELIA = "ghcr.io/authelia/authelia:4.39.28"
  const val BEETS = "lscr.io/linuxserver/beets:2.15.0-ls367"
  const val BLACKBOX_EXPORTER = "quay.io/prometheus/blackbox-exporter:v0.30.0"
  const val BAZARR = "ghcr.io/hotio/bazarr:release-1.6.3"
  const val BUSYBOX = "busybox:1.38.0"
  const val CLEANUPARR = "ghcr.io/cleanuparr/cleanuparr:2.11.5"
  const val CLOUDFLARE_DDNS = "docker.io/favonia/cloudflare-ddns:1.18.0"
  const val COUCHDB = "docker.io/apache/couchdb:3.5.4"
  const val COUCHDB_EXPORTER = "docker.io/gesellix/couchdb-prometheus-exporter:v30.17.0"
  const val CURL = "docker.io/curlimages/curl:8.24.0"
  const val DELUGE = "docker.io/linuxserver/deluge:2.2.0-libtorrentv1"
  const val DELUGE_EXPORTER = "docker.io/ngosang/deluge-exporter:1.0.2"
  const val ENVSUBST = "docker.io/bhgedigital/envsubst:v1.0-alpine3.6"
  const val EXTERNAL_DNS = "registry.k8s.io/external-dns/external-dns:v0.24.0"
  const val FACTURASCRIPTS = "docker.io/facturascripts/facturascripts:2026.85"
  const val GENERIC_DEVICE_PLUGIN =
      "ghcr.io/squat/generic-device-plugin:382f3461ae87b65c8a821ae65feccf346bbad792"
  const val GLUETUN = "ghcr.io/qdm12/gluetun:v3.41.4"
  const val GRAFANA = "docker.io/grafana/grafana:13.4.1"
  const val GRIMMORY = "grimmory/grimmory:v3.7.0"
  const val IMMICH_EXPORTER = "eithan1231/immich-exporter:2025-05-12-commit-241dce4"
  const val IMMICH_MACHINE_LEARNING = "ghcr.io/immich-app/immich-machine-learning:v4.0.1"
  const val IMMICH_SERVER = "ghcr.io/immich-app/immich-server:v4.0.1"
  const val INVIDIOUS = "quay.io/invidious/invidious:2.20261114.0"
  const val INVIDIOUS_COMPANION = "quay.io/invidious/invidious-companion:2026.11.27-2476628"
  const val JDOWNLOADER = "docker.io/jlesage/jdownloader-2:v26.12.2"
  const val JELLYFIN = "docker.io/jellyfin/jellyfin:10.11.11"
  const val KUBE_STATE_METRICS = "registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.21.0"
  const val LALIGA_PROXY = "ghcr.io/danielramosacosta/laliga-proxy:main-26782b7"
  const val LIDARR = "ghcr.io/hotio/lidarr:release-3.1.6.5079"
  const val LOKI = "docker.io/grafana/loki:3.7.11"
  const val MARIADB = "lscr.io/linuxserver/mariadb:11.4.12-r0-ls224"
  const val MARIADB_EXPORTER = "quay.io/prometheus/mysqld-exporter:v0.21.0"
  const val MATRIX_AUTHENTICATION_SERVICE =
      "ghcr.io/element-hq/matrix-authentication-service:1.31.1"
  const val MAUTRIX_WHATSAPP = "dock.mau.dev/mautrix/whatsapp:v0.2612.0"
  const val MINECRAFT = "docker.io/itzg/minecraft-server:java25"
  const val MINECRAFT_BACKUP = "docker.io/itzg/mc-backup:2026.12.4"
  const val MINECRAFT_EXPORTER = "docker.io/itzg/mc-monitor:1.22.0"
  const val MINECRAFT_ROUTER = "docker.io/itzg/mc-router:1.58.10"
  const val NAVIDROME = "docker.io/deluan/navidrome:0.66.0"
  const val NGINX = "docker.io/nginx:1.31.11-alpine"
  const val NODE_EXPORTER = "quay.io/prometheus/node-exporter:v1.13.1"
  const val NORZNAB = "ghcr.io/danielramosacosta/norznab:main-6508067"
  const val NUT_EXPORTER = "ghcr.io/druggeri/nut_exporter:3.3.0"
  const val POSTGRES =
      "ghcr.io/immich-app/postgres:17-vectorchord1.5.0-pgvector0.8.7@sha256:2da8a0f935d6193df18e05f55ecf56f1c2b5bb9b0e529be4e0f4bb38a5865556"
  const val POSTGRES_EXPORTER = "quay.io/prometheuscommunity/postgres-exporter:v0.21.1"
  const val PROWLARR = "ghcr.io/hotio/prowlarr:release-3.2.1.5871"
  const val RADARR = "ghcr.io/hotio/radarr:release-7.1.2.11103"
  const val RSYNC = "instrumentisto/rsync-ssh:alpine3.23-r3"
  const val RECYCLARR = "ghcr.io/recyclarr/recyclarr:9.3.0"
  const val RESTIC = "docker.io/restic/restic:0.20.0"
  const val SCRAPARR = "ghcr.io/thecfu/scraparr:3.2.1"
  const val SECURO_BACKEND = "ghcr.io/securo-finance/securo-backend:0.29.0"
  const val SECURO_FRONTEND = "ghcr.io/securo-finance/securo-frontend:0.29.0"
  const val SEERR = "ghcr.io/danielramosacosta/seerr:sha-7f5fa8d"
  const val SFTPGO = "docker.io/drakkan/sftpgo:v2.8.0-alpine"
  const val SLSKD = "slskd/slskd:0.26.2"
  const val SMARTCTL_EXPORTER = "quay.io/prometheuscommunity/smartctl-exporter:v0.15.0"
  const val SMTP_RELAY = "docker.io/foxcpp/maddy:0.9.8"
  const val SONARR = "ghcr.io/hotio/sonarr:release-4.0.20.3014"
  const val SYNAPSE = "ghcr.io/element-hq/synapse:v1.167.1"
  const val VALKEY = "valkey/valkey:9.2.2-alpine"
  const val VALKEY_EXPORTER = "docker.io/oliver006/redis_exporter:v1.100.0"
  const val VICTORIAMETRICS = "victoriametrics/victoria-metrics:v1.159.0-enterprise"
  const val WGER = "docker.io/wger/server:2.7"
}

/** Every Helm chart the NAS renders, one per line for Renovate. */
object Charts {
  val ARGO_CD = Chart("https://argoproj.github.io/argo-helm", "argo-cd", "10.20.15")
  val CROWDSEC = Chart("https://crowdsecurity.github.io/helm-charts", "crowdsec", "2.0.0-rc.1")
  val RELOADER = Chart("https://stakater.github.io/stakater-charts", "reloader", "2.2.21")
  val SEALED_SECRETS = Chart("https://bitnami.github.io/sealed-secrets", "sealed-secrets", "2.22.0")
  val TRAEFIK = Chart("https://helm.traefik.io/traefik", "traefik", "43.4.0")
}
