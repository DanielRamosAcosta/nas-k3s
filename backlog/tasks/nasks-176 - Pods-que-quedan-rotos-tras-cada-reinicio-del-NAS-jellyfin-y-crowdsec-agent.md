---
id: NASKS-176
title: Pods que quedan rotos tras cada reinicio del NAS (jellyfin y crowdsec-agent)
status: Done
assignee: []
created_date: 2026-12-19 18:15
labels:
  - reliability
  - crowdsec
  - jellyfin
dependencies: []
references:
  - src/main/kotlin/namespaces/system/crowdsec/Crowdsec.kt
  - src/main/kotlin/namespaces/system/genericdeviceplugin/GenericDevicePlugin.kt
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Cada vez que el NAS se reinicia, dos pods quedan rotos: el de jellyfin (`UnexpectedAdmissionError`) y el del agente de CrowdSec (`Unknown`, con el init en bucle). El de jellyfin es solo ruido; el de CrowdSec deja el agente caído indefinidamente hasta que alguien borra el pod a mano.

## 🎯 Contexto funcional

Se ha reproducido en los dos últimos reinicios (2026-12-16 y dos el 2026-12-19, durante la migración del NAS a NixOS 26.05 / k3s 1.35.10). Tras el del día 16, el agente de CrowdSec estuvo **3,5 días caído** (23.430 back-offs del init) sin que nadie se enterase: durante ese tiempo CrowdSec no analizó ningún log ni generó decisiones. Como el NAS se ha estado reiniciando solo cada pocos días (ver post-mortem de reinicios en el repo `system`, doc-31), el agente pasa una parte importante del tiempo caído.

### jellyfin — `UnexpectedAdmissionError` (inofensivo)

- Mensaje: `Pod was rejected: Allocate failed due to no healthy devices present; cannot allocate unhealthy devices squat.ai/dri, which is unexpected`.
- Al arrancar, el kubelet re-admite los pods que ya tenía asignados **antes** de que `generic-device-plugin` haya vuelto a registrar el recurso `squat.ai/dri` (la GPU, `/dev/dri/renderD128`). El pod de jellyfin pide `limits: squat.ai/dri: 1`, la asignación falla y el kubelet lo marca `Failed`.
- El ReplicaSet crea un pod nuevo en cuanto el plugin está listo y ese arranca bien, así que **el servicio no se ve afectado**. El pod `Failed` se queda en el listado porque ni el ReplicaSet ni Argo borran pods terminados, y el PodGC del `kube-controller-manager` solo actúa al superar `terminated-pod-gc-threshold` (12.500 por defecto), que en un nodo único nunca se alcanza.

### crowdsec-agent — init en bucle infinito (fallo real)

- Error del init `wait-for-lapi-and-register`: `cscli lapi register: api client register: api register (http://crowdsec-service.system:8080/) http 403 Forbidden: API error: user 'crowdsec-agent-xxxxx' already exist`.
- El chart (`crowdsec` 0.24.3, el último publicado; appVersion v1.8.2) registra el agente con auto-registration usando como nombre de máquina el **nombre del pod** (`USERNAME` = `metadata.name`), y copia las credenciales a `/tmp_config` (emptyDir).
- Tras un reinicio del nodo el pod **no se recrea**: es el mismo objeto con el mismo nombre, y se vuelven a ejecutar sus init containers. El init intenta registrar otra vez una máquina que ya existe en la LAPI → 403 → el init falla → back-off para siempre.
- Al borrar el pod a mano, el DaemonSet crea uno con nombre nuevo, que se registra sin problema. Es lo que se hizo el 2026-12-19 para desatascarlo.

## ⚙️ Contexto técnico

- El init viene de `templates/agent-daemonSet.yaml` del chart y no es configurable por values (solo cambia si se activa TLS con `tls.agent.tlsClientAuth`).
- Opciones para CrowdSec, de menos a más invasiva:
  1. **Init idempotente**: post-procesar el DaemonSet renderizado en `Crowdsec.kt` (el bloque `HelmChart { ... }` ya admite `Without`/`Renders`) para que, si `/tmp_config/local_api_credentials.yaml` ya existe, se salte el `cscli lapi register`. El emptyDir vive en disco (`/var/lib/kubelet/pods/<uid>/volumes`), así que sobrevive al reinicio del mismo pod. Hay que comprobar que las credenciales siguen siendo válidas tras el reinicio.
  2. Nombre de máquina único por arranque (`$USERNAME-<sufijo>`) + `db_config.flush.agents_autodelete` en la LAPI para purgar las máquinas huérfanas. Deja registros basura entre purgas.
  3. Autenticación por TLS con cert-manager (`tls.enabled` + `tls.agent.tlsClientAuth`), que elimina el registro por token. Más piezas móviles para un solo nodo.
- Para jellyfin no hay arreglo limpio en el lado de Kubernetes (es la carrera kubelet ↔ device plugin). Opciones: aceptarlo, o limpiar pods `Failed` automáticamente (bajar `terminated-pod-gc-threshold` en la config de k3s del repo `system`, que también borraría pods `Completed` antiguos de los CronJobs, o un CronJob que borre los `Failed`/`UnexpectedAdmissionError`).
- Merece la pena una alerta si el DaemonSet `crowdsec-agent` tiene 0 pods listos durante más de unos minutos (con kube-state-metrics: `kube_daemonset_status_number_ready`), para no volver a pasar días sin agente.
- Prueba: reiniciar el NAS (o `systemctl restart k3s` no basta: hay que reiniciar el nodo para que el pod se re-ejecute con el mismo nombre) y comprobar que ambos pods vuelven solos.

### Decisión (22-12-2026): migrar al chart 2.0.0-rc.1

Es un bug conocido del chart ([helm-charts#252](https://github.com/crowdsecurity/helm-charts/issues/252)), arreglado en la 2.0.0: el agente guarda sus credenciales en un `emptyDir` y las reutiliza. Se descartan el parche del init (opción 1), porque la reescritura del chart lo haría inútil, y la opción 2, porque `agents_autodelete` no borra máquinas con alertas.

El agente también estuvo caído unas 16 h y media tras el reinicio del 21-12.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Tras un reinicio del NAS, el agente de CrowdSec vuelve a estar Running sin intervención manual
- [x] #2 Hay una alerta si el agente de CrowdSec lleva varios minutos sin pods listos
- [x] #3 Decidido qué hacer con los pods `UnexpectedAdmissionError` de jellyfin (aceptarlos o limpiarlos automáticamente) y aplicado
- [x] #4 Verificado con un reinicio real del NAS que no queda ningún pod roto
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
### Fase 1: CrowdSec al chart 2.0.0-rc.1

1. Traducir los valores a la v2 y pasar los controles del CI y `scripts/golden-master.sh`: solo deben cambiar `crowdsec`, `couchdb` e `immich`.
2. Backup de Postgres con la skill `postgres-create-backup`.
3. **Desplegar**: fusionar la PR y esperar a que la rama `manifests` se actualice.
4. Los selectores son inmutables y los nombres no cambian, así que ArgoCD no podrá actualizar los workloads. Borrarlos para que los recree:
   ```bash
   kubectl -n system delete daemonset/crowdsec-agent deployment/crowdsec-lapi
   ```
   Hasta que la LAPI vuelva, el bouncer responde 403 en Immich y CouchDB (aceptado: ventana de mantenimiento).
5. Checkpoint: LAPI y agente `Running`, `cscli console status` sigue `enrolled`, el escenario de CouchDB y la whitelist de Seerr están cargados, el bouncer consulta `crowdsec-lapi` e Immich y CouchDB responden. Si el bouncer sigue llamando a `crowdsec-service`, reiniciar Traefik.
6. Borrar con `cscli machines delete` las máquinas antiguas que `agents_autodelete` no elimine.

### Fase 2: alerta si el agente no tiene pods listos

### Fase 3: pods `UnexpectedAdmissionError` de jellyfin

Se aceptan como ruido (ver notas).

### Fase 4: reinicio real del NAS y comprobar que no queda ningún pod roto
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **CrowdSec**: migrado al chart 2.0.0-rc.1 (PR #558). Hubo que reiniciar Traefik: el bouncer seguía llamando a `crowdsec-service`.
- **Reinicio real del NAS (22-12-2026, 09:11 UTC)**: el agente volvió solo con el mismo pod (`is still registered… reusing its credentials`). Se reinició una vez más porque Loki aún no estaba listo, y se recuperó sin intervención.
- **Alerta**: `CrowdSec Agent Down`, creada en Grafana (carpeta NAS Alerts, grupo Infrastructure). Salta tras 5 minutos sin pods listos o sin métrica. La alerta `Pod Not Ready` no cubría este caso porque no mira los init containers.
- **Jellyfin**: el servicio vuelve solo con un pod nuevo. Los pods `UnexpectedAdmissionError` que quedan en el listado se aceptan como ruido. Si molestan, se limpian solos bajando `terminated-pod-gc-threshold` en la configuración de k3s (repo `system`).
- **Máquinas antiguas**: el chart da de baja las que llevan más de 2 h sin conectar. Sus alertas siguen en Postgres, pero `cscli alerts list` deja de mostrarlas.
<!-- SECTION:NOTES:END -->
