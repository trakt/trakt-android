package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtValueArgument

class InlineTextStyle(
    config: Config,
) : Rule(
        config,
        "Reports text styles and font sizes declared inline instead of TraktTheme.typography tokens.",
    ) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        if (expression.calleeName != "TextStyle") return
        if (expression.isInPreview()) return

        report(expression, "Use a TraktTheme.typography style instead of an inline TextStyle.")
    }

    override fun visitArgument(argument: KtValueArgument) {
        super.visitArgument(argument)

        if (argument.getArgumentName()?.asName?.asString() != "fontSize") return
        if (!FONT_SIZE_LITERAL.matches(argument.getArgumentExpression()?.text.orEmpty())) return
        if (argument.isInPreview()) return

        report(argument, "Use a TraktTheme.typography style instead of a literal font size.")
    }

    private companion object {
        val FONT_SIZE_LITERAL = Regex("""\d+(\.\d+)?\.sp""")
    }
}
