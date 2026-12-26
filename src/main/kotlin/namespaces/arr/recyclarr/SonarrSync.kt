package namespaces.arr.recyclarr

import namespaces.arr.recyclarr.SyncedServarr.Companion.bluray
import namespaces.arr.recyclarr.SyncedServarr.Companion.web
import namespaces.arr.sonarr.Sonarr

internal val sonarrSync =
    SyncedServarr(
        Sonarr,
        languageId = ReleaseLanguage::sonarrId,
        junkId = JunkFormat::sonarrId,
        sources = { web(it) + bluray(it) },
        // Old shows often exist in Spanish only in SD.
        standardDefinition = web("480p") + bluray("480p") + "DVD" + "SDTV",
    )
