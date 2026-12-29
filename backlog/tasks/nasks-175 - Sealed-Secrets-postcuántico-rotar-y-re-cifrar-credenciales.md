---
id: NASKS-175
title: Sealed Secrets postcuántico - rotar y re-cifrar credenciales
status: To Do
assignee: []
created_date: 2026-12-15 12:00
labels:
  - security
  - sealed-secrets
  - post-quantum
dependencies: []
references:
  - https://github.com/bitnami/sealed-secrets/issues/2006
  - https://github.com/bitnami/sealed-secrets/pull/2111
  - https://github.com/bitnami/sealed-secrets/blob/main/docs/developer/crypto.md
  - https://hivesecurity.gitlab.io/blog/anthropic-lattice-papers-ml-kem-margin-2026/
  - https://www.schneier.com/blog/archives/2026/11/will-ai-break-cryptography-this-week.html
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Sealed Secrets protege la clave de sesión con RSA-OAEP, que no resiste un ordenador cuántico, y nuestros textos cifrados están en un repo público. Cuando upstream publique claves híbridas RSA-OAEP + ML-KEM-768, actualizar, rotar todas las credenciales y re-cifrarlas con la clave híbrida.

## 🎯 Contexto funcional

Riesgo *harvest now, decrypt later*: cualquiera puede clonar hoy el repo (público) con los `SealedKey` de los `Secrets.kt` —y los antiguos `*.secrets.json` en el historial— y descifrarlos cuando exista un ordenador cuántico capaz de ejecutar Shor contra RSA-4096 (estimaciones ~2030–2035 o más tarde). Los artículos de Anthropic sobre retículos del 30-11-2026 (ataque cuántico teórico, no práctico con los parámetros estandarizados) han acelerado la migración en la industria (NSA, Cloudflare), aunque no cambian el riesgo de RSA, que es vulnerable a Shor desde siempre.

Re-cifrar sin más no basta: los textos cifrados viejos siguen en el historial de git. Lo que neutraliza el riesgo es **rotar los valores** para que lo filtrado deje de servir.

Gravedad baja: depende de upstream y el riesgo es lejano. Mientras tanto, rotar periódicamente los secretos críticos mitiga lo mismo.

## ⚙️ Contexto técnico

Auditoría del 15-12-2026 (comprobado con handshakes reales):

| Componente | Qué usa | ¿Postcuántico? |
|---|---|---|
| SSH al NAS (OpenSSH 10.3) | kex `mlkem768x25519-sha256` | ✅ híbrido |
| Traefik v3.6 (HTTPS público) | grupo TLS 1.3 `X25519MLKEM768` | ✅ híbrido |
| API de k3s v1.34 (`:6443`) | grupo TLS 1.3 `X25519MLKEM768` | ✅ híbrido |
| Certificados (Let's Encrypt, CA de k3s), host key SSH | ECDSA P-256 / Ed25519 | ❌ sin alternativa usable aún; no aplica HNDL |
| Clave de Securo para la API de Enable Banking (añadida el 22-12-2026) | firma JWT con RSA-4096 | ❌ sin alternativa: Enable Banking pide RSA; solo firma, no aplica HNDL |
| **Sealed Secrets** | **RSA-4096 OAEP** + AES-256-GCM | ❌ **punto débil** |

**Deuda anotada:** la clave RSA de Enable Banking la introduce Securo en su BD, fuera de git y de Sealed Secrets, así que re-cifrar los `SealedKey` no la cubre. Hay que cambiarla en Enable Banking cuando admita firmas postcuánticas.

Estado upstream (bitnami/sealed-secrets):
- `docs/developer/crypto.md` reconoce que RSA-OAEP *"is not quantum resistant"* y que sustituirlo es *"the highest priority"*. AES-256-GCM se considera seguro.
- Issue #2006 (abierta, `backlog`): ML-KEM-768 en lugar de RSA-OAEP. Un mantenedor está de acuerdo con la dirección, pero pide un esquema híbrido, compatible con lo anterior y con un combinador con separación de dominio.
- PR #2111 (abierto el 03-12-2026, sin revisiones aún): claves híbridas opcionales RSA-OAEP + ML-KEM-768 con `--key-mlkem` / `keymlkem: true` en el chart; combinador HKDF-SHA256; solo usa la librería estándar de Go (`crypto/mlkem`). No cambia las claves ni los SealedSecrets existentes.

Dónde se toca en el repo:
- Chart: `src/main/kotlin/namespaces/system/sealedsecrets` (versión en `Versions.kt`, `SEALED_SECRETS`).
- Valores cifrados: los `Secrets.kt` de cada app (enums de `SealedKey`), incluidos los de ámbito cluster-wide (contraseñas de BD compartidas con los Jobs de creación de usuario, SMTP).
- Cifrado: `scripts/encrypt-secret.sh` + `kubeseal` local (tiene que leer la clave ML-KEM del certificado).
- Rotar en origen: Postgres/MariaDB (`ALTER USER`), clientes OIDC de Authelia (incluidos los que se guardan fuera de git), SMTP, API keys de terceros, claves internas de las apps.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Seguimiento de la issue bitnami/sealed-secrets#2006 y del PR #2111 hasta que haya una versión publicada con claves híbridas RSA-OAEP + ML-KEM-768
- [ ] #2 Sealed Secrets actualizado a esa versión, con `keymlkem` activado en el chart (`namespaces/system/sealedsecrets`), una clave de sellado híbrida activa y un `kubeseal` local compatible
- [ ] #3 Todas las credenciales de los `Secrets.kt` rotadas en origen (Postgres/MariaDB, OIDC de Authelia, SMTP, API keys…), no solo re-cifradas
- [ ] #4 Todos los `SealedKey` re-cifrados con la clave híbrida y desplegados, con los servicios funcionando
- [ ] #5 La sección de Sealed Secrets de `AGENTS.md` (y `scripts/encrypt-secret.sh` si hace falta) refleja el cifrado híbrido
- [ ] #6 Comprobado si Enable Banking admite firmas postcuánticas; si las admite, la clave RSA de Securo sustituida
<!-- AC:END -->
