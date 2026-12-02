package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtFile

class DashCharacter(
    config: Config,
) : Rule(
        config,
        "Reports em and en dashes in source files. Use a plain hyphen.",
    ) {
    override fun visit(root: KtFile) {
        super.visit(root)

        DASHES.findAll(root.text).forEach { match ->
            val element = root.findElementAt(match.range.first) ?: return@forEach
            report(element, "Em and en dashes are not allowed. Use \"-\".")
        }
    }

    private companion object {
        val DASHES = Regex("[–—]")
    }
}
