package tv.trakt.trakt.lint.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class ConventionsTest {
    @Test
    fun `enums used in navigation routes are kept`() {
        val routeArgumentTypes = Project.scope
            .classes()
            .filter { it.hasAnnotationWithName("Serializable") && it.containingFile.name.endsWith("Navigation") }
            .flatMap { it.primaryConstructor?.parameters.orEmpty() }
            .map { it.type.name.removeSuffix("?") }
            .toSet()

        Project.scope
            .classes()
            .filter { it.hasEnumModifier && it.name in routeArgumentTypes }
            .assertTrue { it.hasAnnotationWithName("Keep") }
    }

    @Test
    fun `cached user fields have no defaults`() {
        Project.scope
            .classes()
            .filter { it.fullyQualifiedName in CACHED_USER_TYPES }
            .flatMap { it.primaryConstructor?.parameters.orEmpty() }
            .assertFalse { it.hasDefaultValue() }
    }

    @Test
    fun `screen names are lowercase snake case`() {
        val names = Project.scope.files.flatMap { file ->
            SCREEN_NAME.findAll(file.text).map { it.groupValues[1].replace(INTERPOLATION, "x") }
        }

        assertEquals(emptyList<String>(), names.filterNot(SNAKE_CASE::matches))
    }

    @Test
    fun `feature flag ids are kebab case`() {
        val ids = Project.scope.files
            .filter { it.name == "FeatureFlag" }
            .flatMap { file -> FLAG_ID.findAll(file.text).map { it.groupValues[1] } }

        assertEquals(emptyList<String>(), ids.filterNot(KEBAB_CASE::matches))
    }

    private companion object {
        val CACHED_USER_TYPES = setOf(
            "tv.trakt.trakt.common.model.User",
            "tv.trakt.trakt.common.model.User.Settings",
        )
        val SCREEN_NAME = Regex("""screenName = "([^"]*)"""")
        val INTERPOLATION = Regex("""\$\{[^}]*}|\$\w+""")
        val SNAKE_CASE = Regex("""[a-z][a-z0-9]*(_[a-z0-9]+)*""")
        val FLAG_ID = Regex("""\bid = "([^"]*)"""")
        val KEBAB_CASE = Regex("""[a-z][a-z0-9]*(-[a-z0-9]+)*""")
    }
}
