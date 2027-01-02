import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val image = Regex("""const val (\w+) =\s+"([^"]+)"""")
private val pinned = Regex(""".+:[^:@]+@sha256:[0-9a-f]{64}""")

class PinnedImagesTest {
  @Test
  fun `every image is pinned by digest`() {
    val images = image.findAll(File("src/main/kotlin/versions/Versions.kt").readText()).toList()

    assertTrue(images.isNotEmpty())
    assertEquals(
        emptyList<String>(),
        images.filterNot { pinned.matches(it.groupValues[2]) }.map { it.groupValues[1] },
    )
  }
}
