package platform

/**
 * The user, and group of the same number, that each app runs as: one per app, so that none can
 * touch the files of another. They exist only as numbers; the range is free on the NAS, whose users
 * start at 1000 and whose subordinate ids start at 100000. Never reuse the number of a removed app:
 * its files may still be there.
 */
@Suppress("MagicNumber") // A registry of numbers.
enum class AppUser(val uid: Int) {
  AUTHELIA(40001),
  BLACKBOX_EXPORTER(40002),
  CLOUDFLARE(40003),
  EXTERNAL_DNS(40004),
  GRAFANA(40005),
  KUBE_STATE_METRICS(40006),
  LALIGA_PROXY(40007),
  NODE_EXPORTER(40008),
  NORZNAB(40009),
  NUT_EXPORTER(40010),
  RECYCLARR(40011),
  SCRAPARR(40012),
  VALKEY(40013),
  BAZARR(40014),
  BEETS(40015),
  CLEANUPARR(40016),
  DELUGE(40017),
  JDOWNLOADER(40018),
  LIDARR(40019),
  PROWLARR(40020),
  RADARR(40021),
  SLSKD(40022),
  SONARR(40023),
  FACTURASCRIPTS(40024),
  GRIMMORY(40025),
  IMMICH(40026),
  INVIDIOUS(40027),
  JELLYFIN(40028),
  MATRIX(40029),
  MINECRAFT(40030),
  NAVIDROME(40031),
  SECURO(40032),
  SEERR(40033),
  WGER(40034),
  ALLOY(40035),
  GENERIC_DEVICE_PLUGIN(40036),
  GLUETUN(40037),
  LOKI(40038),
  SFTPGO(40039),
  SMARTCTL_EXPORTER(40040),
  SMTP_RELAY(40041),
  VICTORIAMETRICS(40042),
  COUCHDB(40043),
  SQLITE(40044),
  MARIADB(40045),
  POSTGRES(40046);

  val app = name.lowercase().replace('_', '-')

  companion object {
    fun of(app: String) = entries.find { it.app == app }
  }
}
