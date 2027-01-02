package namespaces.arr.sonarr

import dsl.AppScope
import dsl.networking.Reaches
import dsl.pod.Gi
import dsl.pod.PodScope
import namespaces.arr.MediaServarr
import namespaces.arr.deluge.Deluge
import namespaces.arr.norznab.Norznab
import namespaces.arr.prowlarr.Prowlarr
import namespaces.databases.postgres.PostgresUser
import versions.Images

object Sonarr :
    MediaServarr(
        "sonarr",
        Images.SONARR,
        port = 8989,
        PostgresUser.SONARR,
        library = "tv",
        SonarrSecret.API_KEY,
        maxMemory = 2.Gi,
    ) {
  // The indexers and the download client are set in its settings, which live in its database.
  override fun AppScope.extra(): PodScope.() -> Unit = {
    Reaches(Prowlarr.api, Norznab.api, Deluge.api)
  }
}
