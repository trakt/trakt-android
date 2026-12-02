package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtStringTemplateExpression

class TimberStringTemplate(
    config: Config,
) : Rule(
        config,
        "Reports Timber messages built with string templates or concatenation instead of format arguments.",
    ) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        if (expression.receiverName != "Timber") return
        if (expression.calleeName !in LOG_METHODS) return

        val eager = expression.valueArguments.any { it.getArgumentExpression().isBuiltEagerly() }
        if (!eager) return

        report(expression, "Pass values as format arguments: Timber.d(\"user=%s\", id).")
    }

    private fun KtExpression?.isBuiltEagerly(): Boolean =
        when (this) {
            is KtStringTemplateExpression -> hasInterpolation()
            is KtBinaryExpression -> operationToken == KtTokens.PLUS
            else -> false
        }

    private companion object {
        val LOG_METHODS = setOf("v", "d", "i", "w", "e", "wtf")
    }
}
