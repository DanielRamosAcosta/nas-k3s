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
        standardDefinition = web("480p") + bluray("480p") + "DVD" + "SDTV",
    )
