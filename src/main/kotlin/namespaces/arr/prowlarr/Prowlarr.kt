package namespaces.arr.prowlarr

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.pod.PodScope
import dsl.pod.Volume
import namespaces.arr.Servarr
import versions.Images

object Prowlarr : Servarr("prowlarr", Images.PROWLARR, port = 9696, library = false) {
  override fun AppScope.extra(): PodScope.(config: Volume) -> Unit {
    val definitions = ConfigMap("torrentio.yml")
    return { config ->
      // Custom indexer definitions live inside Prowlarr's config directory.
      InitContainer("install-definitions", Images.BUSYBOX) {
        Command(
            "sh",
            "-c",
            "mkdir -p /config/Definitions/Custom && cp /src/torrentio.yml /config/Definitions/Custom/torrentio.yml",
        )
        Mounts {
          config at "/config"
          definitions at "/src"
        }
      }
    }
  }
}
