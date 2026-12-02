package tv.trakt.trakt.lint.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertEmpty
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class DataLayerTest {
    @Test
    fun `remote sources live in the shared remote package`() {
        Project.scope
            .classes()
            .withNameEndingWith("RemoteSource")
            .assertTrue { it.resideInPackage(REMOTE_PACKAGE) }
    }

    @Test
    fun `remote and local sources are classes without an interface`() {
        Project.scope
            .interfaces()
            .withNameEndingWith("RemoteSource", "LocalSource")
            .assertEmpty()
    }

    @Test
    fun `remote sources are bound only in the remote sources module`() {
        assertNoFiles(
            "Bind remote sources in RemoteSourcesModule.kt only.",
            Project
                .filesMatching(Regex("""::\w+RemoteSource\)|\b\w+RemoteSource\("""))
                .filterNot { it.name == "RemoteSourcesModule" }
                .filterNot { it.name.endsWith("RemoteSource") },
        )
    }

    @Test
    fun `api clients are replaced by remote sources`() {
        assertNoFiles(
            "Add endpoints to a <Feature>RemoteSource instead of an ApiClient.",
            Project.scope.files.filter { it.name.endsWith("ApiClient") },
        )
    }

    @Test
    fun `mapping lives in fromDto companions`() {
        assertNoFiles(
            "Map DTOs with a fromDto companion on the domain model, not a mapper file.",
            Project.scope.files
                .filter { it.name.endsWith("Mapper") || it.name.startsWith("mapTo") }
                .filterNot { it.name in KNOWN_MAPPER_FILES },
        )
    }

    private companion object {
        const val REMOTE_PACKAGE = "tv.trakt.trakt.common.data.remote"

        // Existing violation. Remove the entry when the file is migrated, never add to this set.
        val KNOWN_MAPPER_FILES = setOf("GifMapper")
    }
}
