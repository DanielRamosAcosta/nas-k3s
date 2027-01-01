package namespaces.arr.radarr

import dsl.AppScope
import dsl.networking.Reaches
import dsl.pod.PodScope
import namespaces.arr.MediaServarr
import namespaces.arr.deluge.Deluge
import namespaces.arr.norznab.Norznab
import namespaces.arr.prowlarr.Prowlarr
import namespaces.databases.postgres.PostgresUser
import versions.Images

object Radarr :
    MediaServarr(
        "radarr",
        Images.RADARR,
        port = 7878,
        PostgresUser.RADARR,
        library = "movies",
        RadarrSecret.API_KEY,
    ) {
  // The indexers and the download client are set in its settings, which live in its database.
  override fun AppScope.extra(): PodScope.() -> Unit = {
    Reaches(Prowlarr.api, Norznab.api, Deluge.api)
  }
}
