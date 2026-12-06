package namespaces.arr.sonarr

import dsl.RootScope
import namespaces.arr.Servarr

context(_: RootScope)
fun Sonarr(image: String) = Servarr("sonarr", image, port = 8989)
