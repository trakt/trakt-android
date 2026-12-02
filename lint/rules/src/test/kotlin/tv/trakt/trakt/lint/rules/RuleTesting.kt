package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import dev.detekt.test.utils.compileContentForTest
import org.junit.Assert.assertEquals

internal val defaults: Config = TestConfig()

internal fun Rule.assertFindings(
    expected: Int,
    code: String,
    fileName: String = "Test.kt",
) {
    val findings = lint(compileContentForTest(code.trimIndent(), fileName))
    assertEquals(findings.joinToString("\n") { it.message }, expected, findings.size)
}
