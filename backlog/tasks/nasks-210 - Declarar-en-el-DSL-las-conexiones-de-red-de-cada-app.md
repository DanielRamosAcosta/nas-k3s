---
id: NASKS-210
title: Declarar en el DSL las conexiones de red de cada app
status: Done
assignee: []
created_date: '2027-01-01T17:58:52Z'
updated_date: '2027-01-01T22:50:56Z'
field_updated_at:
  content: '2027-01-01T22:50:56.352Z'
  status: '2027-01-01T22:50:56.352Z'
labels: []
dependencies: []
references:
  - src/main/kotlin/platform/NasApp.kt
priority: high
type: feature
ordinal: 99000
workflow_history:
  - at: '2027-01-01T17:58:52Z'
    status: In Progress
  - at: '2027-01-01T22:21:22Z'
    checked: {ac: [1, 2, 3, 4, 5]}
  - at: '2027-01-01T22:50:56Z'
    from: In Progress
    status: Done
    checked: {ac: [6]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Cada app declara en el DSL las conexiones que inicia, y de ahí salen las NetworkPolicies. Lo que no se declara queda cerrado.

## 🎯 Contexto funcional

Una app solo debe ver lo que usa, igual que ya ocurre con sus ficheros, su usuario y sus bases de datos. Declarar cada conexión deja además escrito de qué depende cada app.

## ⚙️ Contexto técnico

- k3s ya incluye un controlador de NetworkPolicy; no hace falta cambiar de CNI.
- `Reaches(...)` se escribe en el pod que inicia la conexión y genera la salida del cliente y la entrada del servidor.
- `IngressRoute`, `MetricsPort`/`Scrape` y `ClusterAccess`/`NamespaceAccess` ya son explícitos y cuentan como permiso.
- `Unrestricted()` marca las apps sin migrar; la lista se vacía por grupos y al final un test la prohíbe.
- Si un manifiesto nombra el Service de otra app sin su `Reaches`, `synth` falla.
- Los Jobs necesitan una etiqueta estable, así que se ejecutan de nuevo una vez.
- Cada paso es una PR reversible, con prueba manual de los servicios afectados antes de la siguiente.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Un pod que no declara nada no tiene entrada, ni salida, ni DNS
- [x] #2 Cada conexión se declara una sola vez, en quien la inicia
- [x] #3 synth falla si una app nombra el Service de otra sin declararlo
- [x] #4 Todas las apps están migradas y un test impide usar Unrestricted()
- [x] #5 kube-system tiene políticas y el DNS del clúster sigue funcionando
- [x] #6 Tras cada PR, el usuario ha probado a mano los servicios afectados antes de seguir
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Mecanismo en el DSL, con todas las apps en `Unrestricted()`. Los Jobs reciben la etiqueta `name` y se ejecutan otra vez.
2. Piloto con una app pequeña.
3. Resto de apps, por grupos, con prueba manual entre una PR y la siguiente.
4. Charts de Helm y `kube-system`.
5. Denegación por defecto en cada namespace y test contra `Unrestricted()`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Hecho en las PR #671 a #682, por grupos y con prueba manual entre uno y el siguiente.

- `Reaches`, `ReachableFromAnywhere` y el acceso a la API generan las dos partes de cada política, también en los charts de Helm.
- Criterio 4: en vez de un test que prohíba `Unrestricted()`, se ha eliminado la función. No queda forma de dejar una app sin políticas.
- Los pods que despliega k3s se declaran en `platform/K3sNetwork.kt`, junto con la denegación por defecto de cada namespace.
- Comprobado en cada grupo midiendo desde cada pod las conexiones que deben abrir y las que no, antes y después de desplegar.
- Un pod nuevo tarda un par de segundos en entrar en las políticas: lo que conecta nada más arrancar puede fallar una vez y reiniciarse.

Cierre (PR #683 y repo `system`):

- Los dos exporters que usan la red del host se limitan en el cortafuegos del NAS, por el número de su usuario; un test fija esos números.
- Cierre aprobado por el usuario. Tras el último cambio, todas las conexiones medidas (536) son las esperadas, las webs responden y todas las Applications están sanas.
- Sin comprobar con uso real: el envío de facturas por correo desde FacturaScripts (la conexión sí está comprobada) y los trabajos nocturnos del 02-01-2027.
<!-- SECTION:NOTES:END -->
