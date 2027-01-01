package tv.trakt.trakt.lint.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertEquals

internal object Project {
    private val root = requireNotNull(System.getProperty("repoRoot")) { "The repoRoot system property is missing." }

    val scope: KoScope by lazy {
        listOf("app/src", "tv/src", "wear/src", "common/src")
            .map { Konsist.scopeFromExternalDirectory("$root/$it") }
            .reduce(KoScope::plus)
    }

    fun filesMatching(pattern: Regex): List<KoFileDeclaration> = scope.files.filter { pattern.containsMatchIn(it.text) }
}

internal fun assertNoFiles(
    rule: String,
    files: List<KoFileDeclaration>,
) = assertEquals(rule, emptyList<String>(), files.map { it.path })
