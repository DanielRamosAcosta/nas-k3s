package namespaces.arr.recyclarr

internal val syncedApps = listOf(radarrSync, sonarrSync)

internal val recyclarrConfig =
    RecyclarrConfig(
        radarr = mapOf(radarrSync.app.name to radarrSync.instance),
        sonarr = mapOf(sonarrSync.app.name to sonarrSync.instance),
    )

internal val recyclarrSettings =
    RecyclarrSettings(syncedApps.map { ResourceProvider(it.app.name, it.formatsDir) })
