package namespaces.arr.radarr

import dsl.RootScope
import dsl.networking.ServiceRef
import namespaces.arr.Servarr

context(_: RootScope)
fun Radarr(image: String): ServiceRef = Servarr("radarr", image, port = 7878)
