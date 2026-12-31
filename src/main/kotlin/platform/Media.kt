package platform

import dsl.pod.ContainerScope
import dsl.pod.PodScope

/**
 * Group of the NAS (`media`) that owns the media library and the downloads. The apps that write
 * there join it, and so does the user, who can manage the files without being any of them.
 */
const val MEDIA_GROUP = 40000

/** Joins the [MEDIA_GROUP]; its containers must also leave their files writable by it. */
fun PodScope.ShareMedia() = SupplementalGroups(MEDIA_GROUP)

/**
 * Runs [command] leaving its files writable by their group. For images whose entrypoint sets the
 * umask and the user as root: this takes its place.
 */
fun ContainerScope.GroupWritableCommand(command: String) =
    Command("sh", "-c", "umask 002; exec $command")
