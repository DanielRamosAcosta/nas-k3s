package namespaces.arr.prowlarr

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.pod.PodScope
import namespaces.arr.Servarr
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import versions.Images

object Prowlarr :
    Servarr(
        "prowlarr",
        Images.PROWLARR,
        port = 9696,
        PostgresUser.PROWLARR,
        ProwlarrSecret.API_KEY,
    ) {
  override fun AppScope.extra(): PodScope.() -> Unit {
    val definitions = ConfigMap("torrentio.yml")
    return {
      // Custom indexer definitions live inside Prowlarr's config directory.
      InitContainer("install-definitions", Images.BUSYBOX) {
        Command(
            "sh",
            "-c",
            "mkdir -p /config/Definitions/Custom && cp /src/torrentio.yml /config/Definitions/Custom/torrentio.yml",
        )
        Mounts {
          AppData() at "/config"
          definitions at "/src"
        }
      }
    }
  }
}
