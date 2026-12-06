package namespaces.arr.lidarr

import dsl.RootScope
import dsl.networking.ServiceRef
import namespaces.arr.Servarr

context(_: RootScope)
fun Lidarr(image: String): ServiceRef = Servarr("lidarr", image, port = 8686)
