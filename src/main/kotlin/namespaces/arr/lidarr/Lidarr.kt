package namespaces.arr.lidarr

import dsl.RootScope
import namespaces.arr.Servarr

context(_: RootScope)
fun Lidarr(image: String) = Servarr("lidarr", image, port = 8686)
