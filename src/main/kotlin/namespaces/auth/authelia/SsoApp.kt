package namespaces.auth.authelia

enum class SsoApp(val clientId: String) {
  FACTURASCRIPTS("facturascripts"),
  GRAFANA("grafana"),
  GRIMMORY("grimmory"),
  IMMICH("immich"),
  JELLYFIN("jellyfin"),
  MATRIX("matrix-authentication-service"),
  NAVIDROME("navidrome"),
  SECURO("securo"),
  SEERR("seerr"),
  SFTPGO("sftpgo"),
  WGER("wger"),
}
