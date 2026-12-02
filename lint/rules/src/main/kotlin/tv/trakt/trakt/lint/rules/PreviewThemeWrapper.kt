package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

class PreviewThemeWrapper(
    config: Config,
) : Rule(
        config,
        "Reports @PreviewTraktLightDark previews wrapped in a theme that ignores the preview palette.",
    ) {
    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)

        val lightDark = function.annotationEntries.any { it.shortName?.asString() == "PreviewTraktLightDark" }
        if (!lightDark) return

        function
            .collectDescendantsOfType<KtCallExpression> { it.calleeName in WRONG_WRAPPERS }
            .forEach { report(it, "Wrap @PreviewTraktLightDark content in TraktThemePreview { }.") }
    }

    private companion object {
        val WRONG_WRAPPERS = setOf("TraktTheme", "TraktThemeLight", "TraktThemeLightDark")
    }
}
