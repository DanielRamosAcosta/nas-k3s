package versions

import dsl.helm.Chart

object Images {
  const val ALLOY =
      "docker.io/grafana/alloy:v1.23.0@sha256:b209f37fad4426ba7ce4bc9911a5b4db3d369502543558845c7d3699fd48fb74"
  const val AUTHELIA =
      "ghcr.io/authelia/authelia:4.39.28@sha256:bd97cff4fcbf715b5ff1f9ae286afbe6033afce385302520b0368122d43a6f54"
  const val BEETS =
      "lscr.io/linuxserver/beets:2.15.0-ls367@sha256:5f276c6d1622ee0e07c2d232afc0ab28705ae949700b95ffa4b94ef80506da2a"
  const val BLACKBOX_EXPORTER =
      "quay.io/prometheus/blackbox-exporter:v0.30.0@sha256:d3ba6493692667093eba46635d7ab4ea31bc462825572990faac0bb824bdbd95"
  const val BAZARR =
      "ghcr.io/hotio/bazarr:release-1.6.3@sha256:26ce6ff55d57246edf047e1e767d84153dff0c47c349e557314a84780d54045c"
  const val BUSYBOX =
      "busybox:1.38.0@sha256:fd8d9aa63ba2f0982b5304e1ee8d3b90a210bc1ffb5314d980eb6962f1a9715d"
  const val CLEANUPARR =
      "ghcr.io/cleanuparr/cleanuparr:2.11.5@sha256:0280612b25c544389bd48e9c2ee638f5c64b4ee64d9670c43dc4f83b398c7cb8"
  const val CLOUDFLARE_DDNS =
      "docker.io/favonia/cloudflare-ddns:1.18.0@sha256:345b41895a8846d74c62d30bd27e61101a754f8ab8da10c68115823883803afb"
  const val COUCHDB =
      "docker.io/apache/couchdb:3.5.4@sha256:6cb63898552342c82e4d15f2cd9a567bb79f6c45c12154959aad881766c71dc5"
  const val COUCHDB_EXPORTER =
      "docker.io/gesellix/couchdb-prometheus-exporter:v30.17.0@sha256:c052e8f29fe420544cb535161777dc05e38aa661e0a299946cdedad628180557"
  const val CURL =
      "docker.io/curlimages/curl:8.24.0@sha256:7e4453d5b75226300a567e6b7b865d8c0da503d1550bbf5cd57849d69c8d9d4c"
  const val DELUGE =
      "docker.io/linuxserver/deluge:2.2.0-libtorrentv1@sha256:a4ebfdf6aefa4975c3d615a214f7d24255cd1fe3d62134281e50e807b421b5d6"
  const val DELUGE_EXPORTER =
      "docker.io/ngosang/deluge-exporter:1.0.2@sha256:cf4f28424ff921bd86ef4729f2d505ebe077b7701389316ee54f0e3523f50599"
  const val EXTERNAL_DNS =
      "registry.k8s.io/external-dns/external-dns:v0.24.0@sha256:a80a146d2540fa138565e404f0625157271071a06093021f27ae19d8316d10f9"
  const val FACTURASCRIPTS =
      "docker.io/facturascripts/facturascripts:2026.85@sha256:45ecea3db0ad9a706ca0224d2b409c70e0fe0ac8942e4344ab3285591fc8f4dd"
  const val GENERIC_DEVICE_PLUGIN =
      "ghcr.io/squat/generic-device-plugin:0.3.0@sha256:6c3365006b4319e95ee76fd3bf0fab3230262843d4b6643575533b407756c598"
  const val GLUETUN =
      "ghcr.io/qdm12/gluetun:v3.41.4@sha256:b395fc6795b153dbbbee49e30a44b3684dc111e924d4ccdf0b48d9c42a40a3f6"
  const val GRAFANA =
      "docker.io/grafana/grafana:13.4.1@sha256:5733544633c2af3000acf7cb689848aaa9a87f8562d15e3f27b3f0f1341263a7"
  const val GRIMMORY =
      "grimmory/grimmory:v3.7.0@sha256:aab055e8fe7ab34d5821b7ab3ad7b2b118f9aa8dfdd7e74764f9ea3aa35cc241"
  const val IMMICH_EXPORTER =
      "eithan1231/immich-exporter:2025-05-12-commit-241dce4@sha256:4f4857b21fbaa8512f39c20491750d9a9b645abf9ea1cc23266b8efe7c1850dd"
  const val IMMICH_MACHINE_LEARNING =
      "ghcr.io/immich-app/immich-machine-learning:v4.0.1@sha256:0d8d2f2fcb6da353f4b1ed033300f96748b4a22153bea0d7c47f95053637ccc5"
  const val IMMICH_SERVER =
      "ghcr.io/immich-app/immich-server:v4.0.1@sha256:f77527b0defb6cb2a031913d654664096258383d80888cae77c15661b9593907"
  const val INVIDIOUS =
      "quay.io/invidious/invidious:2.20261114.0@sha256:59c5548ec6028d453fead25ad2839bb630f706aed6be3fe6fe0720bd641a483c"
  const val INVIDIOUS_COMPANION =
      "quay.io/invidious/invidious-companion:2026.11.27-2476628@sha256:1af9181595a226338ee3133cce04b34af4fd6491de12928496ec4df3067a181a"
  const val JDOWNLOADER =
      "docker.io/jlesage/jdownloader-2:v26.12.2@sha256:77052c3f0523ca7f2401ba63761cb7cc12f4a9816a75af543f0f967af36523d2"
  const val JELLYFIN =
      "docker.io/jellyfin/jellyfin:12.4@sha256:fea863d0cd9ec445985d9c75fc6ed64e38a1d2766cf0c250a33d553f4fc1b771"
  const val KUBE_STATE_METRICS =
      "registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.21.0@sha256:f087de8d12aa88c73469aaec9e72371c299bab95ee662144ba7a31ce848b0b47"
  const val LALIGA_PROXY =
      "ghcr.io/danielramosacosta/laliga-proxy:main-26782b7@sha256:83d6bb3b37ba5b47c394da0c7ee0dfebd28d3f659760c636069bd3f648bba076"
  const val LIDARR =
      "ghcr.io/hotio/lidarr:release-3.1.6.5079@sha256:b42de4fad70771133180518c34e80bd0372d7c763a2d369df4c32c309c4d14df"
  const val LOKI =
      "docker.io/grafana/loki:3.7.11@sha256:4c86f2ad5003304c8da84d29da2279b04eb999d716f8089c88e4fa4a44b0781e"
  const val MARIADB =
      "lscr.io/linuxserver/mariadb:11.8.10-r0-ls246@sha256:b08af57f55bc978acbbe211f82c6b343aaa4756a21caaea454efa9694b8dfa0d"
  const val MARIADB_EXPORTER =
      "quay.io/prometheus/mysqld-exporter:v0.21.0@sha256:afad0c59a154fea24ca5ea0e6f95f2b0b168601b111266963dc8a347715b5318"
  const val MATRIX_AUTHENTICATION_SERVICE =
      "ghcr.io/element-hq/matrix-authentication-service:1.31.1@sha256:35d46757d2f2848c648c497ad0ad1a3bbb34e21034d6fd49a8e75046e63c6255"
  const val MAUTRIX_WHATSAPP =
      "dock.mau.dev/mautrix/whatsapp:v0.2612.0@sha256:c67e6a70c020a17a5802befbddf3dd86d7a76741e4ee0a3d7b76aed834e812d8"
  const val MINECRAFT =
      "docker.io/itzg/minecraft-server:java25@sha256:3b2a8e7e59baa266f1b3622efcefbbdff11999c42c303d7951c66b8e32513135"
  const val MINECRAFT_BACKUP =
      "docker.io/itzg/mc-backup:2026.12.4@sha256:afd3af84dc7a9b7095687d2403898837088601f737323bbf10e0864ea3aa12b3"
  const val MINECRAFT_EXPORTER =
      "docker.io/itzg/mc-monitor:1.22.0@sha256:29ddb820b944a606aabc2dc73bcff52e9870c4d245f4ff58448cd4032f1d06dc"
  const val MINECRAFT_ROUTER =
      "docker.io/itzg/mc-router:1.58.10@sha256:a337437f92718ec91e2707ca91182135500b17de0b125751e647957df57845ca"
  const val NAVIDROME =
      "docker.io/deluan/navidrome:0.66.0@sha256:3df0fca81d2b81d3ccff31ab654dff091f87925aaf88ff1724fc4a6baed2e04f"
  const val NGINX =
      "docker.io/nginx:1.31.11-alpine@sha256:05bbdd396baa23e1a0d84ea5d8794b5fc2ff3f1039570159041fd859d7fec96e"
  const val NODE_EXPORTER =
      "quay.io/prometheus/node-exporter:v1.13.1@sha256:011e2d12c5bff759b90804bda642664775d7b4b127bf5148539bb82d3f590bb7"
  const val NORZNAB =
      "ghcr.io/danielramosacosta/norznab:main-6508067@sha256:f2fc8406d19d7562b1a7c499308cb8078f033cd2e85afe75e506194e486aa2f8"
  const val NUT_EXPORTER =
      "ghcr.io/druggeri/nut_exporter:3.3.0@sha256:276460d141c732772f8b1fcd785a7de272473e6d39fd85c32b163efc2999cb9a"
  const val POSTGRES =
      "ghcr.io/immich-app/postgres:17-vectorchord1.5.0-pgvector0.8.7@sha256:2da8a0f935d6193df18e05f55ecf56f1c2b5bb9b0e529be4e0f4bb38a5865556"
  const val POSTGRES_EXPORTER =
      "quay.io/prometheuscommunity/postgres-exporter:v0.21.1@sha256:a88794758ad461c75f3825b51cde4bde730bdff04b3b24d00efe14217e41f615"
  const val PROWLARR =
      "ghcr.io/hotio/prowlarr:release-3.2.1.5871@sha256:765ab0a24e7d8751758f31b53ee1930017a744b31fca4fc28ef1888ae569df3f"
  const val RADARR =
      "ghcr.io/hotio/radarr:release-7.1.2.11103@sha256:046c4bd676454fdca55d3f92dc905d5ef19008afe15bac76ef079ccff266287f"
  const val RSYNC =
      "instrumentisto/rsync-ssh:alpine3.23-r3@sha256:6cbad37c2fbdca4ac7ad9d1c1bb8990af9efd4dc76321b349935876cbb1e9e4a"
  const val RECYCLARR =
      "ghcr.io/recyclarr/recyclarr:9.4.0@sha256:0e9c10b044b092ec5e00bd0fc6b0a31e7b9db6c3d107865cb11cd4564d9a8b6d"
  const val RESTIC =
      "docker.io/restic/restic:0.20.0@sha256:93999df80d4ac6cb148e82d2ef1fe6a81996f17ff535e772723538211b31555a"
  const val SCRAPARR =
      "ghcr.io/thecfu/scraparr:3.2.1@sha256:eb351ea056f3e97e47c738f0f3942d0c5e5510207fc61d989dd3458180cbaf8d"
  const val SECURO_BACKEND =
      "ghcr.io/securo-finance/securo-backend:0.29.0@sha256:17f8778c0a28a6f0af4510d495115af6fe444de4ea84407dbc731860c617793d"
  const val SECURO_FRONTEND =
      "ghcr.io/securo-finance/securo-frontend:0.29.0@sha256:71216d5f185c940724069b6713e80a65701f2a85e0ce719fe451edd776a3d8cc"
  const val SEERR =
      "ghcr.io/danielramosacosta/seerr:sha-7f5fa8d@sha256:961d7c66b7d0521c71f71ca3a1cd70197a27f9a94e210acc2f76c280f6c981fe"
  const val SFTPGO =
      "docker.io/drakkan/sftpgo:v2.8.0-alpine@sha256:56feb64d0d037a343668c340f8d3a6fb87e9f773ac98e103ecbcaa06635365bd"
  const val SLSKD =
      "slskd/slskd:0.26.2@sha256:d0963a3e5b16facd295bf4f2156dad0182f246b1b21a032cae12f5494c694843"
  const val SMARTCTL_EXPORTER =
      "quay.io/prometheuscommunity/smartctl-exporter:v0.15.0@sha256:a76e08dbf5db4781fefd1ed81c65ad46ae8d2849dae6b6d3acebcde2fc4e59d6"
  const val SMTP_RELAY =
      "docker.io/foxcpp/maddy:0.9.8@sha256:f2396d08bad7cc3e2ec76422530a6310644ac03d435093991150486a791b08a2"
  const val SONARR =
      "ghcr.io/hotio/sonarr:release-4.0.20.3014@sha256:c878b7f6fcb8bf297a6a2a0947b0dfbe133f69218e89cd863fac7835a3767710"
  const val SYNAPSE =
      "ghcr.io/element-hq/synapse:v1.167.1@sha256:7349ce7195d8154b9aa1ba683cbae695d94b8eae172819bd3b372b94f2eb0550"
  const val VALKEY =
      "valkey/valkey:9.2.2-alpine@sha256:ae04a5023e8dcdcf6aee74542ca38e1e55769bad888e7b2fb99c232b6a63b21a"
  const val VALKEY_EXPORTER =
      "docker.io/oliver006/redis_exporter:v1.100.0@sha256:726d1dfe7f19aba7118541081a4991e367f6e6fda012756ab3cea3a3a9852ea9"
  const val VICTORIAMETRICS =
      "victoriametrics/victoria-metrics:v1.159.0-enterprise@sha256:830198bfce4ca3fce651fcfb045f4251002e5bdb111605a1dff6035d08cdb7b6"
  const val WGER =
      "docker.io/wger/server:2.7@sha256:1c5789b93bfe5eed0b7287255782d9177027b255de2b22b59f511a693a48db04"
}

object Charts {
  val ARGO_CD = Chart("https://argoproj.github.io/argo-helm", "argo-cd", "10.20.15")
  val CROWDSEC = Chart("https://crowdsecurity.github.io/helm-charts", "crowdsec", "2.0.0-rc.1")
  val RELOADER = Chart("https://stakater.github.io/stakater-charts", "reloader", "2.2.21")
  val SEALED_SECRETS = Chart("https://bitnami.github.io/sealed-secrets", "sealed-secrets", "2.22.0")
  val TRAEFIK = Chart("https://helm.traefik.io/traefik", "traefik", "43.4.0")
}
