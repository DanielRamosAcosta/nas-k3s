package platform

import dsl.pod.ContainerScope
import dsl.pod.PodScope
import dsl.pod.SupplementalGroups

const val MEDIA_GROUP = 40000

fun PodScope.ShareMedia() = SupplementalGroups(MEDIA_GROUP)

fun ContainerScope.GroupWritableCommand(command: String) =
    Command("sh", "-c", "umask 002; exec $command")
