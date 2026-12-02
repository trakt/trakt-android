package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtValueArgument

class AccessibilitySemantics(
    config: Config,
) : Rule(
        config,
        "Reports content descriptions and semantics modifiers, which are added only on explicit request.",
    ) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        if (expression.calleeName !in SEMANTICS_MODIFIERS) return
        if (expression.isInPreview()) return

        report(expression, "Add semantics only when explicitly requested, then suppress this rule.")
    }

    override fun visitArgument(argument: KtValueArgument) {
        super.visitArgument(argument)

        if (argument.getArgumentName()?.asName?.asString() != "contentDescription") return
        if (argument.getArgumentExpression()?.text == "null") return
        if (argument.isInPreview()) return

        report(argument, "Use `contentDescription = null` unless a description was explicitly requested.")
    }

    private companion object {
        val SEMANTICS_MODIFIERS = setOf("semantics", "clearAndSetSemantics")
    }
}
