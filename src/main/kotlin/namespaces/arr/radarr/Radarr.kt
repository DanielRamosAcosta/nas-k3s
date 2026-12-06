package namespaces.arr.radarr

import dsl.RootScope
import namespaces.arr.Servarr

context(_: RootScope)
fun Radarr(image: String) = Servarr("radarr", image, port = 7878)
