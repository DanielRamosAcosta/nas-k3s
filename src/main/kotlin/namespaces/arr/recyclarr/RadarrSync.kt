package namespaces.arr.recyclarr

import namespaces.arr.radarr.Radarr
import namespaces.arr.recyclarr.SyncedServarr.Companion.bluray
import namespaces.arr.recyclarr.SyncedServarr.Companion.web

internal val radarrSync =
    SyncedServarr(
        Radarr,
        Radarr.apiKey,
        languageId = ReleaseLanguage::radarrId,
        junkId = JunkFormat::radarrId,
        best = { listOf(bluray(it), web(it)) },
        // Old films often exist in Spanish only on DVD.
        standardDefinition = listOf(bluray("576p"), bluray("480p"), web("480p"), Quality("DVD")),
    )
