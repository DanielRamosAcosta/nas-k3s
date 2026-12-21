#!/usr/bin/env bash
set -euo pipefail

echo "🏗️  Creando usuario y base de datos individual..."

# Validar variables requeridas
: "${USER_NAME:?Variable USER_NAME es requerida}"
: "${USER_PASSWORD:?Variable USER_PASSWORD es requerida}"
: "${POSTGRES_PASSWORD:?Variable POSTGRES_PASSWORD es requerida}"
: "${POSTGRES_HOST:?Variable POSTGRES_HOST es requerida}"

# Configuración de conexión (con valores por defecto)
POSTGRES_USER="${POSTGRES_USER:-postgres}"

echo "🔐 Creando role y BBDD para '$USER_NAME'..."

# Crear el usuario/role con LOGIN
PGPASSWORD="$POSTGRES_PASSWORD" psql -h "$POSTGRES_HOST" -U "$POSTGRES_USER" -v ON_ERROR_STOP=1 <<SQL
DO \$\$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '$USER_NAME') THEN
        CREATE ROLE "$USER_NAME" LOGIN PASSWORD '$USER_PASSWORD';
        RAISE NOTICE 'Role % creado exitosamente', '$USER_NAME';
    ELSE
        RAISE NOTICE 'Role % ya existe', '$USER_NAME';
    END IF;
END
\$\$;
SQL

# Por defecto el usuario tiene una sola BBDD con su nombre; DATABASES lista
# todas las suyas cuando su app reparte los datos en varias.
DATABASES="${DATABASES:-$USER_NAME}"

PSQL=(psql -h "$POSTGRES_HOST" -U "$POSTGRES_USER" -v ON_ERROR_STOP=1)
export PGPASSWORD="$POSTGRES_PASSWORD"

# Revocar acceso del usuario a la base de datos "postgres" y otras bases del sistema
echo "🚫 Revocando acceso a bases de datos del sistema para '$USER_NAME'..."
"${PSQL[@]}" <<SQL
REVOKE CONNECT ON DATABASE "postgres" FROM "$USER_NAME";
REVOKE CONNECT ON DATABASE "template0" FROM "$USER_NAME";
REVOKE CONNECT ON DATABASE "template1" FROM "$USER_NAME";
SQL

for db in $DATABASES; do
    if [ "$("${PSQL[@]}" -tAc "SELECT 1 FROM pg_database WHERE datname = '$db'")" = "1" ]; then
        echo "✅  La base de datos '$db' ya existe y está configurada. No se requiere ninguna acción."
        continue
    fi

    # Crear base de datos dedicada con el usuario como owner
    echo "📦 Creando base de datos '$db'..."
    "${PSQL[@]}" <<SQL
CREATE DATABASE "$db" OWNER "$USER_NAME" ENCODING 'UTF8' LC_COLLATE 'C' LC_CTYPE 'C' TEMPLATE template0;
SQL

    # Revocar acceso público y dar acceso exclusivo al owner
    echo "🔒 Configurando permisos exclusivos para '$db'..."
    "${PSQL[@]}" <<SQL
REVOKE CONNECT ON DATABASE "$db" FROM PUBLIC;
GRANT  CONNECT ON DATABASE "$db" TO "$USER_NAME";
SQL

    # Instalar extensiones útiles en la nueva base de datos
    echo "🔧 Instalando extensiones en la base de datos '$db'..."
    "${PSQL[@]}" -d "$db" <<'SQL'
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS vchord;
CREATE EXTENSION IF NOT EXISTS cube;
CREATE EXTENSION IF NOT EXISTS earthdistance;
SQL
done

echo "✅  Usuario '$USER_NAME' y bases de datos ($DATABASES) listos con acceso exclusivo."
