package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtCallExpression

class ForbiddenCall(
    config: Config,
) : Rule(
        config,
        "Reports calls that the project rules replace with a helper or ban outright.",
    ) {
    private val calls: Map<String, String> by config(emptyList<String>()) { parseReasons(it) }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        val callee = expression.calleeName ?: return
        val qualified = expression.receiverName?.let { "$it.$callee" }
        val match = listOfNotNull(qualified, callee).firstOrNull(calls::containsKey) ?: return

        report(expression, "`$match` is not allowed. ${calls.getValue(match)}")
    }
}
