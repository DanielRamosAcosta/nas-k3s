---
id: NASKS-217
title: User namespace propio por defecto en todos los pods
status: Done
assignee: []
created_date: '2027-01-02T11:44:34Z'
updated_date: '2027-01-02T12:46:39Z'
field_updated_at:
  status: '2027-01-02T12:46:39.839Z'
  content: '2027-01-02T12:46:25.072Z'
labels:
  - security
  - dsl
dependencies:
  - NASKS-216
references:
  - https://kubernetes.io/docs/concepts/workloads/pods/user-namespaces/
priority: medium
ordinal: 106000
workflow_history:
  - at: '2027-01-02T11:44:35Z'
    status: To Do
  - at: '2027-01-02T12:17:01Z'
    from: To Do
    status: In Progress
    checked: {ac: [1, 2]}
  - at: '2027-01-02T12:28:11Z'
    checked: {ac: [3]}
  - at: '2027-01-02T12:46:39Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Que todo pod corra en su propio user namespace sin declararlo, y que lo que haya que escribir sea la excepción.

## 🎯 Contexto funcional

Hoy, quien se escape de un contenedor tiene en el NAS el uid de esa app, o root en las que corren como root. En su propio user namespace sería un uid sin dueño de nada. Encaja con el principio de "seguro por defecto": una app nueva nace protegida.

## ⚙️ Contexto técnico

- Los uids de las apps (40001-40046) y el grupo `media` (40000) caben en el rango de 65536 de cada pod: no hay que cambiar dueños en disco.
- Excepciones seguras: node-exporter y nut-exporter, porque Kubernetes no lo permite con `hostNetwork` o `hostPID`.
- Excepción muy probable: smartctl-exporter, que necesita `SYS_ADMIN` real.
- Por probar, porque usan dispositivos de `/dev`: Gluetun, generic-device-plugin y las apps con GPU.
- Los charts (Traefik, Argo CD, Reloader, Sealed Secrets) lo ponen por sus valores. CrowdSec ya lo tiene.
- Fuera del alcance: los pods que pone k3s (CoreDNS, metrics-server, local-path-provisioner, svclb).
- Al desplegar se reinician todos los pods, también las bases de datos.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Todo pod del DSL y de los charts lo tiene sin declararlo; quedarse fuera se declara en el código
- [x] #2 synth o los tests fallan si un pod se queda fuera sin declararlo
- [x] #3 Cada excepción tiene su motivo en el commit
- [ ] #4 Las apps con dispositivos (GPU, VPN, discos) siguen funcionando
- [ ] #5 Todas las apps quedan sanas y sin errores de permisos en Loki, con copia previa de las bases de datos
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Política `OwnUserNamespace` en `NasPolicies`, también para los charts; `HostUsers()` para quedarse fuera.
2. `RequireOwnUserNamespace` en synth, con tests.
3. Copia de Postgres, MariaDB, CouchDB y SQLite, y desplegar.
4. Comprobar todos los pods, los dispositivos (Jellyfin, Gluetun, discos), los Jobs y Loki.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Excepciones: node-exporter y nut-exporter (red o procesos del host), gluetun y generic-device-plugin (montan `/dev`, que es devtmpfs) y smartctl-exporter (`SYS_ADMIN` real).
- Golden master: el único cambio es `hostUsers`, y 27 Jobs cambian de nombre por su huella.

- #706 (`7b1b8775`), desplegado el 2027-01-02. Sin copia previa manual, por decisión del usuario; la última es la nocturna de ese día.
- Todos los pods sanos en unos 3 minutos y los 28 Jobs nuevos completados. Sin errores de permisos atribuibles al cambio en Loki. Jellyfin abre la GPU, Gluetun sale por la VPN y smartctl lee los 6 discos.
- Grafana perdió el plugin de Loki: Postgres se reinició mientras validaba su firma. Resuelto recreando el pod.
- La Application de CrowdSec se queda en Unknown: el Job de su chart lleva un nombre que no cambia con `hostUsers`, y un Job es inmutable. Arreglo en la rama `fix/chart-job-names`: los Jobs de los charts también llevan la huella de su contenido.
- Falta: desplegar ese arreglo, transcodificar en Jellyfin y mirar Loki unas horas después.

- #707 (`358297b9`) desplegado: CrowdSec vuelve a estar Synced y su Job se completó. Las 52 Applications, Synced y Healthy.
- Falta: transcodificar en Jellyfin y mirar Loki unas horas después.

- Cerrada por decisión del usuario el 2027-01-02, con los criterios sin marcar pendientes de comprobar con el uso.
<!-- SECTION:NOTES:END -->
