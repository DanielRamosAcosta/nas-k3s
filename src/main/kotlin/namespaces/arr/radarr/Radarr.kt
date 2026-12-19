package namespaces.arr.radarr

import namespaces.arr.Servarr
import versions.Images

object Radarr : Servarr("radarr", Images.RADARR, port = 7878, library = "movies") {
  val apiKey = sharedApiKey(RadarrSecret.API_KEY)
}
