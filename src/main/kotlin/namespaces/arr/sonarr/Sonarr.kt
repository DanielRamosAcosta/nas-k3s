package namespaces.arr.sonarr

import dsl.RootScope
import dsl.networking.ServiceRef
import namespaces.arr.Servarr

context(_: RootScope)
fun Sonarr(image: String): ServiceRef = Servarr("sonarr", image, port = 8989)
