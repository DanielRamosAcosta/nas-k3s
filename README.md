# nas-k3s

[![Validate](https://github.com/DanielRamosAcosta/nas-k3s/actions/workflows/validate.yml/badge.svg)](https://github.com/DanielRamosAcosta/nas-k3s/actions/workflows/validate.yml)

K3s homelab infrastructure-as-code for a personal NAS: 45 self-hosted apps (media, downloads, databases, monitoring, authentication and system infrastructure), declared in **Kotlin** and deployed by **Argo CD** through GitOps.

## Architecture

```mermaid
graph LR
    A[Push to main] --> B[GitHub Actions CI]
    B --> C{./gradlew synth}
    C -->|pass| D[manifests branch]
    D -->|polled| E[Argo CD]
    E -->|auto-sync + prune| F[K3s cluster]
```

No YAML is written by hand. Every app is a Kotlin object that declares its Kubernetes resources through a small typed DSL on top of the [fabric8](https://github.com/fabric8io/kubernetes-client) models; `./gradlew synth` renders them to `dist/<app>/<Kind>-<name>.yaml`.

- **Kotlin DSL** — workloads, Services, ConfigMaps, SealedSecrets, IngressRoutes… with the NAS conventions (names, labels, storage, probes) derived instead of repeated
- **Helm charts** (Traefik, Argo CD, Sealed Secrets, Reloader, CrowdSec) — rendered with `helm template` during the synth
- **Argo CD** — one Application per app, with auto-sync, self-heal and pruning
- **Traefik** — ingress with IngressRoute CRDs and Let's Encrypt TLS
- **Authelia** — SSO/OIDC provider and forward-auth
- **Sealed Secrets** — encrypted secrets, safe to commit

## GitOps flow

1. **Pull request** — CI checks it (below) and comments the diff of the manifests: which apps change and how, field by field
2. **Merge to `main`** — CI publishes `dist/` to the `manifests` branch
3. **Argo CD** notices within 3 minutes and syncs the changed apps

Nothing is applied to the cluster by hand: the `manifests` branch is what runs.

## Checks

| Check | Tool |
|-------|------|
| Formatting | ktfmt (Spotless) |
| Static analysis | detekt (`config/detekt.yml`, findings to pay down in `config/detekt-baseline.xml`) |
| Architecture rules | Konsist tests (`src/test/kotlin`) |
| No plain `Secret` reaches the public `manifests` branch | grep on `dist/` |
| Manifests valid against the Kubernetes and CRD schemas | kubeconform |
| Security misconfigurations (HIGH and CRITICAL) | Trivy, with the accepted ones in `.trivyignore.yaml` |
| Deprecated Kubernetes APIs | Pluto |
| Leaked secrets in the files and in the pull request's commits | gitleaks (`.gitleaks.toml`) |
| Workflow security | zizmor |
| Code scanning | CodeQL (Kotlin and Actions) |

## Golden master

`scripts/golden-master.sh` synthesizes the manifests and diffs them, app by app, against the `manifests` branch — that is, against what is deployed:

```bash
scripts/golden-master.sh              # every app
scripts/golden-master.sh immich       # only the given apps
```

A refactor must leave every app ✅. An intended change shows up as the diff of exactly the apps it touches.

## Apps

| Namespace | Apps |
|-----------|------|
| `media` | Jellyfin, Immich, Navidrome, Invidious, Grimmory, Beets, Seerr, SFTPGo |
| `arr` | Sonarr, Radarr, Lidarr, Prowlarr, Deluge, slskd, JDownloader, Norznab, laliga-proxy |
| `databases` | PostgreSQL, MariaDB, Valkey, CouchDB |
| `monitoring` | VictoriaMetrics, Grafana, Loki, Alloy, node/smartctl/NUT/blackbox exporters, kube-state-metrics, Scraparr |
| `system` | Traefik, CrowdSec, Gluetun, Cloudflare DDNS, SMTP relay, generic-device-plugin |
| `kube-system` | Sealed Secrets, Reloader |
| `auth` | Authelia |
| `argocd` | Argo CD |
| `business` | FacturaScripts, wger |
| `communications` | Matrix (Synapse + bridges) |
| `games` | Minecraft |

## Layout

```
nas-k3s/
├── src/main/kotlin/
│   ├── Main.kt                  # The list of apps that make up the NAS
│   ├── dsl/                     # Generic DSL: workloads, pods, config, Helm, Traefik, SealedSecrets…
│   ├── platform/                # NAS conventions: NasApp, namespaces, storage, hosts, policies
│   ├── namespaces/<ns>/<app>/   # One package per app: <App>.kt + Secrets.kt
│   └── versions/Versions.kt     # Every image and chart version (updated by Renovate)
├── src/main/resources/          # Files shipped verbatim: scripts, dashboards, configs
├── scripts/
│   ├── golden-master.sh         # Diff the synthesized manifests against the deployed ones
│   └── encrypt-secret.sh        # Seal a secret with kubeseal
├── backlog/                     # Backlog.md: tasks, guides and runbooks
└── .github/workflows/validate.yml
```

## Adding an app

1. **Declare it** in `src/main/kotlin/namespaces/<namespace>/<app>/<App>.kt`:

```kotlin
object Navidrome : NasApp("navidrome", Namespace.MEDIA) {
  private val host = PublicHost("music")
  private val api = service(4533)

  override fun AppScope.declare(cluster: Cluster) {
    val navidrome = Deployment {
      Container(Images.NAVIDROME) {
        Port(4533)
        Env {
          Variables("ND_BASEURL" to host.url)
          SealedSecret(NavidromeSecret.entries)
        }
        Mounts {
          Mount(MediaLibrary("music/library"), at = "/library", readOnly = true)
          AppData("data") at "/data"
        }
        StandardProbes(http("/ping"))
      }
    }
    Service(api, exposing = navidrome)
    IngressRoute(api, at = host)
  }
}
```

2. **Pin its image** in `versions/Versions.kt`.
3. **Register it** in `Main.kt`. Argo CD gets an Application for it automatically.
4. **Check** it with `./gradlew synth` and push.

## Secrets

All secrets are [Sealed Secrets](https://sealed-secrets.netlify.app): only the controller in the cluster can decrypt them, so the ciphertext lives in the repo, as enums next to each app:

```kotlin
// namespaces/media/navidrome/Secrets.kt
internal enum class NavidromeSecret(override val ciphertext: String) : SealedKey {
  ND_LASTFM_APIKEY("AgA98g35…"),
}
```

```bash
# Strict scope (bound to a namespace + SealedSecret name)
echo -n 'value' | ./scripts/encrypt-secret.sh <namespace> <sealed-secret-name>

# Cluster-wide scope (shared between namespaces, e.g. database passwords)
echo -n 'value' | ./scripts/encrypt-secret.sh --cluster-wide
```

## Storage

Volumes are `hostPath` mounts on the single node:

- **`/data/<app>`** (`AppData`) — app state, on the SSD; created on the first deploy
- **`/cold-data/<app>`** (`ColdData`), **`/cold-data/media`** (`MediaLibrary`) and **`/cold-data/<folder>`** (`SharedFolder`) — bulky files, the shared media library and the user's own folders that apps also write to, on the HDDs; they must already exist

## License

Private infrastructure repository.
