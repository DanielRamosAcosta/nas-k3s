package namespaces.arr.prowlarr

import dsl.RootScope
import dsl.pod.Volume
import namespaces.arr.Servarr

context(_: RootScope)
fun Prowlarr(image: String, busyboxImage: String) =
    Servarr("prowlarr", image, port = 9696, library = false) { config ->
      // Custom indexer definitions live inside Prowlarr's config directory.
      InitContainer("install-definitions", busyboxImage) {
        Command(
            "sh",
            "-c",
            "mkdir -p /config/Definitions/Custom && cp /src/torrentio.yml /config/Definitions/Custom/torrentio.yml",
        )
        Mounts {
          Volume(config, at = "/config")
          File("torrentio.yml", "/src")
        }
      }
    }
