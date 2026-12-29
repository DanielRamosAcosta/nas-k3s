---
id: NASKS-114
title: Convención plantilla + envsubst (render-config)
status: Done
assignee: []
created_date: 2026-12-01 21:10
labels:
  - kotlin-migration-review
  - naming
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Una sola convención para el patrón "plantilla + envsubst" en immich, invidious, authelia, facturascripts y mautrix-whatsapp. Cada pod tiene un único init container `render-config`:
- lee cada plantilla (un ConfigMap `forFile('<f>')` con su nombre por defecto) en `/templates/<f>`;
- deja el resultado en el emptyDir `rendered` (`/output`);
- el contenedor principal monta cada fichero en su ruta final con subPath y `readOnly`.

## 🎯 Contexto funcional

Alineación para la migración a cdk8s: el DSL de Kotlin deriva este patrón por convención.

## ⚙️ Contexto técnico

- **Plantillas renombradas como el fichero final:**
  - immich: `config.json` → `immich.json` (ConfigMap `immich-json`);
  - invidious: `invidious-config.json` → `config.json` (ConfigMap `config-json`).
- **Colisión en `media`:** hoy `config-json` es de immich y pasará a ser de invidious. Se despliega en dos PRs: primero immich y las demás, luego invidious, cuando ArgoCD ya haya borrado `config-json`.
- **Riesgos revisados antes de aplicar los montajes de solo lectura:**
  - **FacturaScripts:** no escribe `config.php`. El único que lo hace es el `Installer`, y el fichero no cambia tras generarlo. Su comando de arranque hace `chmod -R o+w /var/www/html`, que fallará solo sobre `config.php` (sin `set -e`, así que no corta el arranque).
  - **mautrix-whatsapp:** escribía logs en `/data/logs` (el logging por defecto incluye un fichero). Decisión: logging solo a stdout (mismo nivel `debug` y formato `pretty-colored`); los logs ya están en Loki.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Las 5 apps siguen la convención: un init `render-config`, plantillas en ConfigMaps con nombre por defecto en `/templates`, emptyDir `rendered` en `/output` y montajes de solo lectura con subPath en la ruta final; el `env` de los init no cambia
- [x] #2 Las 5 apps arrancan y funcionan: login de Authelia, Immich con OAuth, Invidious, FacturaScripts y el puente de WhatsApp conectado a Synapse
- [x] #3 Sin restos: desaparecen los ConfigMaps `mautrix-whatsapp-config-tpl`, `mautrix-whatsapp-registration-tpl` e `invidious-config-json`
<!-- AC:END -->
