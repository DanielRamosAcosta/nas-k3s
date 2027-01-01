import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.declaration.KoObjectDeclaration
import com.lemonappdev.konsist.api.ext.list.withParentNamed
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import platform.AppUser

private val appUsers = 40001..49999
private val appClasses = listOf("NasApp", "Exporter", "Servarr", "MediaServarr")

private const val FIREWALL_NODE_EXPORTER = 40008
private const val FIREWALL_NUT_EXPORTER = 40010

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

  @Test
  fun `every user belongs to one app, outside the ranges the NAS allocates`() {
    val names = production.objects().withParentNamed(appClasses).mapNotNull { it.appName }
    val uids = AppUser.entries.map { it.uid }
    assertEquals(uids.distinct(), uids)
    assertEquals(emptyList<Int>(), uids.filter { it !in appUsers })
    assertEquals(emptyList<AppUser>(), AppUser.entries.filter { it.app !in names })
  }

  @Test
  fun `the firewall of the NAS knows the users of the apps on its network`() {
    assertEquals(
        mapOf(
            AppUser.NODE_EXPORTER to FIREWALL_NODE_EXPORTER,
            AppUser.NUT_EXPORTER to FIREWALL_NUT_EXPORTER,
        ),
        listOf(AppUser.NODE_EXPORTER, AppUser.NUT_EXPORTER).associateWith { it.uid },
        "The firewall picks them by number: change hosts/nas/app-users.nix of the system repo too",
    )
  }

  @Test
  fun `every app runs as its own user, unless a chart decides it`() {
    val missing =
        production
            .objects()
            .withParentNamed(appClasses)
            .filterNot { "HelmChart(" in it.text }
            .mapNotNull { it.appName }
            .filter { AppUser.of(it) == null }
    assertEquals(emptyList<String>(), missing)
  }

  private val KoObjectDeclaration.appName
    get() =
        Regex("""(?:${appClasses.joinToString("|")})\(\s*"([a-z0-9-]+)"""")
            .find(text)
            ?.groupValues
            ?.get(1)
}
