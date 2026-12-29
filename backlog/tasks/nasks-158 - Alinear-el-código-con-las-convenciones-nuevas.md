---
id: NASKS-158
title: Alinear el código con las convenciones nuevas
status: Done
assignee: []
created_date: 2026-12-13 19:30
labels:
  - cleanup
dependencies: []
references:
  - NASKS-155
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Alinear varios módulos con la convención del código nuevo. Casi todo es cosmético; solo Matrix y Minecraft tienen efecto funcional, porque renombran workloads.

## 🎯 Contexto funcional

- Renombrar los workloads de Matrix (`matrix-synapse`, `matrix-mautrix-whatsapp`) y de Minecraft (`minecraft-router`, `minecraft-squaremap`) cambia sus Services: hay que actualizar las URLs internas entre Synapse y el bridge.

## ⚙️ Contexto técnico

1. ServiceAccounts: `serviceAccountName` en Alloy y VictoriaMetrics; sin `automountServiceAccountToken: true` en kube-state-metrics.
2. VictoriaMetrics: `regex: "true"` entre comillas.
3. Volúmenes: Loki `[data, configuration]`, VictoriaMetrics `[data, configuration, sealedSecretLicense]`.
4. envsubst: `${VAR}` en `immich.config.json` e `invidious.config.json`.
5. CronJobs: sin `successfulJobsHistoryLimit: 3` en FacturaScripts y minecraft-backup; contenedor `myfiles-backup` en FacturaScripts.
6. wger: un ConfigMap por fichero con `u.configMap.forFile` y `u.volumeMount.fromFile`.
7. Matrix: renombrados Deployment, Service e IngressRoute; `homeserver.yaml` con `forFile`/`fromFile`; `registration.yaml` con el patrón `render-config` + emptyDir `rendered`.
8. Minecraft: renombrados mc-router y squaremap; nginx de squaremap con `forFile`/`fromFile`; sin `runAsNonRoot` a nivel de pod en el StatefulSet.
9. Argo CD: destino `kube-system` para las Applications de reloader y sealed-secrets.
10. Authelia: clientes OIDC en el orden Immich, SFTPGo, Jellyfin, Grimmory, Seerr, Grafana, FacturaScripts, wger, Synapse, ArgoCD, ArgoCD CLI.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El diff del `tk export` solo contiene los cambios pedidos
- [x] #2 Todas las Applications afectadas quedan `Synced`/`Healthy` y sin recursos huérfanos con los nombres antiguos
- [x] #3 Matrix: Synapse responde y el bridge de WhatsApp conecta con Synapse
- [x] #4 Minecraft: mc-router enruta al servidor y el mapa de squaremap carga
- [x] #5 wger, Loki, VictoriaMetrics, Alloy, immich e invidious siguen sanos
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #481 (`ae91966`).

- **Diff del `tk export`**: solo los cambios pedidos. Las Applications de reloader y sealed-secrets cambian solo el destino, y todos sus recursos namespaced ya declaraban `kube-system`, así que no se mueve nada.
- **wger**: los ConfigMaps pasan a `default-conf`, `login-html`, `custom-py` y `wger-sso-adapter-py`; no chocan con otros del namespace `business`.
- **Matrix**: los ConfigMaps pasan a `homeserver-yaml` y `registration-yaml`, sin nombres propios como en el resto de plantillas. Los SealedSecrets no se renombran, porque en ámbito strict están ligados a su nombre.
- **Despliegue**: Argo CD creó los workloads nuevos y podó los antiguos en el mismo sync; no queda ningún recurso con los nombres antiguos. Hubo unos segundos de solape entre el pod viejo y el nuevo de Synapse y del bridge, sin consecuencias visibles.
- **Matrix verificado**: `/_matrix/client/versions` responde 200; `/config/homeserver.yaml` y `/appservice/registration.yaml` montados, la segunda con la URL nueva del bridge. El bridge registró "Homeserver -> appservice connection works" y volvió a conectar con WhatsApp.
- **Minecraft**: el Service `minecraft-router` (LoadBalancer) tiene la misma IP externa y el router resuelve el backend `minecraft`; el servidor estaba dormido (0 réplicas). En el login de prueba el router lo despertó y Paper respondió; el cliente cortó con "Invalid session", que es su sesión de Mojang caducada, no el servidor. Se dio por bueno. El mapa (`mcmap`) responde 200. Los `Failed to read packet ... EOF` cada 10 s son la probe TCP y ya salían antes (480 en la hora previa).
- **Resto**: wger (`/api/v2/version/` 200), Loki, VictoriaMetrics, Alloy, immich e invidious reiniciados y sanos. El agente de crowdsec cayó dos veces mientras Loki se reiniciaba ("loki is not ready") y se recuperó solo.
- Login OIDC verificado en Immich por el usuario con el orden nuevo de clientes.
<!-- SECTION:NOTES:END -->
