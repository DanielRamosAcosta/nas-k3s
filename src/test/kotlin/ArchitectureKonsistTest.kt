import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.ext.list.withParentNamed
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class ArchitectureKonsistTest {
  private val production = Konsist.scopeFromProduction()
  private val apps = production.objects().withParentNamed("NasApp")

  @Test
  fun `the DSL knows nothing about the NAS, and the platform nothing about its apps`() {
    production.assertArchitecture(allowFilesOutsideLayers = true) {
      val dsl = Layer("DSL", "dsl..")
      val versions = Layer("Versions", "versions..")
      val platform = Layer("Platform", "platform..")
      val apps = Layer("Apps", "namespaces..")

      dsl.dependsOnNothing()
      versions.dependsOn(dsl)
      platform.dependsOn(dsl, versions)
      apps.dependsOn(dsl, platform, versions)
    }
  }

  @Test
  fun `every app is rendered`() {
    val main = production.files.single { it.name == "Main" }.text
    apps.assertTrue { Regex("""\b${it.name},""").containsMatchIn(main) }
  }

  @Test
  fun `every app lives in its own package, in a file named after it`() {
    apps.assertTrue {
      it.containingFile.name == it.name &&
          it.packagee?.name?.matches(Regex("""namespaces\.[a-z]+\.[a-z]+""")) == true
    }
  }

  @Test
  fun `Secrets files hold only sealed values`() {
    production.files
        .filter { it.name == "Secrets" }
        .assertTrue { file ->
          file.objects().isEmpty() &&
              file.interfaces().isEmpty() &&
              file.classes().all { it.hasEnumModifier && it.hasParentWithName("SealedKey") }
        }
  }
}
