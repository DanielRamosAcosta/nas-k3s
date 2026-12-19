package namespaces.arr.recyclarr

import namespaces.arr.recyclarr.SyncedServarr.Companion.bluray
import namespaces.arr.recyclarr.SyncedServarr.Companion.web
import namespaces.arr.sonarr.Sonarr

internal val sonarrSync =
    SyncedServarr(
        Sonarr,
        Sonarr.apiKey,
        languageId = ReleaseLanguage::sonarrId,
        junkId = JunkFormat::sonarrId,
        best = { listOf(web(it), bluray(it)) },
        // Old shows often exist in Spanish only in SD.
        standardDefinition = listOf(web("480p"), bluray("480p"), Quality("DVD"), Quality("SDTV")),
    )
