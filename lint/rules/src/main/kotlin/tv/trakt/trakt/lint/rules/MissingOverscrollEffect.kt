package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression

class MissingOverscrollEffect(
    config: Config,
) : Rule(
        config,
        "Reports vertical scrollables that do not pass `overscrollEffect = null`.",
    ) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        val callee = expression.calleeName ?: return
        if (callee !in VERTICAL_SCROLLABLES) return
        if (expression.argument("overscrollEffect")?.getArgumentExpression()?.text == "null") return

        report(expression, "Pass `overscrollEffect = null` to $callee.")
    }

    private companion object {
        val VERTICAL_SCROLLABLES = setOf("LazyColumn", "LazyVerticalGrid", "verticalScroll")
    }
}
