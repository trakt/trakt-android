package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtStringTemplateExpression

class HardcodedComposeText(
    config: Config,
) : Rule(
        config,
        "Reports Text composables that render a string literal instead of a string resource.",
    ) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        if (expression.calleeName != "Text") return
        if (expression.isInPreview()) return

        val argument = expression.argument("text")
            ?: expression.valueArguments.firstOrNull()?.takeIf { !it.isNamed() }
        val literal = argument?.getArgumentExpression() as? KtStringTemplateExpression ?: return
        val hasWords = literal.entries
            .filterIsInstance<KtLiteralStringTemplateEntry>()
            .any { entry -> entry.text.any(Char::isLetter) }
        if (!hasWords) return

        report(literal, "User-facing text must come from stringResource or pluralStringResource.")
    }
}
