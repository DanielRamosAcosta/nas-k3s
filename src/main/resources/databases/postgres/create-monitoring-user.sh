#!/usr/bin/env bash
set -euo pipefail

echo "🏗️  Creando rol de monitoring y BBDD 'monitoring'..."

# Validar variables requeridas
: "${USER_PASSWORD:?Variable USER_PASSWORD es requerida}"
: "${POSTGRES_PASSWORD:?Variable POSTGRES_PASSWORD es requerida}"
: "${POSTGRES_HOST:?Variable POSTGRES_HOST es requerida}"

# Configuración de conexión (con valores por defecto)
POSTGRES_USER="${POSTGRES_USER:-postgres}"

echo "🔐 Creando rol 'monitoring' y aplicando GRANT pg_monitor..."

# Rol de solo-monitoring (pg_monitor da acceso a las vistas pg_stat_* sin más privilegios).
PGPASSWORD="$POSTGRES_PASSWORD" psql -h "$POSTGRES_HOST" -U "$POSTGRES_USER" -v ON_ERROR_STOP=1 <<SQL
DO \$\$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'monitoring') THEN
        CREATE ROLE monitoring LOGIN PASSWORD '$USER_PASSWORD';
        RAISE NOTICE 'Rol monitoring creado exitosamente';
    ELSE
        RAISE NOTICE 'Rol monitoring ya existe';
    END IF;
END
\$\$;
GRANT pg_monitor TO monitoring;
SQL

# CREATE DATABASE no puede ir dentro de un bloque DO/transacción: usar \gexec.
echo "📦 Creando BBDD 'monitoring' (owner monitoring) si no existe..."
PGPASSWORD="$POSTGRES_PASSWORD" psql -h "$POSTGRES_HOST" -U "$POSTGRES_USER" -v ON_ERROR_STOP=1 <<SQL
SELECT 'CREATE DATABASE monitoring OWNER monitoring'
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = 'monitoring')\gexec
SQL

echo "✅  Rol 'monitoring' y BBDD 'monitoring' listos."
