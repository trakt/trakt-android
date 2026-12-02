package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtPostfixExpression

class NonNullAssertion(
    config: Config,
) : Rule(
        config,
        "Reports `!!` outside previews. Use requireNotNull, checkNotNull or a `?:` fallback.",
    ) {
    override fun visitPostfixExpression(expression: KtPostfixExpression) {
        super.visitPostfixExpression(expression)

        if (expression.operationToken != KtTokens.EXCLEXCL) return
        if (expression.isInPreview()) return

        report(expression, "`!!` is only allowed in previews. Use requireNotNull, checkNotNull or `?:`.")
    }
}
