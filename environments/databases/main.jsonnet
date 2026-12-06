local couchdbExporter = import 'databases/couchdb/couchdb-exporter.libsonnet';
local couchdb = import 'databases/couchdb/couchdb.libsonnet';
local mariadbExporter = import 'databases/mariadb/mariadb-exporter.libsonnet';
local mariadb = import 'databases/mariadb/mariadb.libsonnet';
local postgresExporter = import 'databases/postgres/postgres-exporter.libsonnet';
local postgres = import 'databases/postgres/postgres.libsonnet';
local valkeyExporter = import 'databases/valkey/valkey-exporter.libsonnet';
local valkey = import 'databases/valkey/valkey.libsonnet';
local u = import 'utils.libsonnet';

u.Environment({
  postgres: {
    postgres: postgres.new(),
    postgresExporter: postgresExporter.new(),
  },
  valkey: {
    valkey: valkey.new(),
    valkeyExporter: valkeyExporter.new(),
  },
  mariadb: {
    mariadb: mariadb.new(),
    mariadbExporter: mariadbExporter.new(),
  },
  couchdb: {
    couchdb: couchdb.new(),
    couchdbExporter: couchdbExporter.new(),
  },
})
