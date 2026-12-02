package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.psiUtil.anyDescendantOfType
import org.jetbrains.kotlin.psi.psiUtil.parentsWithSelf

class UnrememberedViewModelKey(
    config: Config,
) : Rule(
        config,
        "Reports koinViewModel keys generated inline, which create a new ViewModel on every recomposition.",
    ) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        if (expression.calleeName != "koinViewModel") return

        val key = expression.argument("key")?.getArgumentExpression() ?: return
        val generated = key.anyDescendantOfType<KtCallExpression> { it.calleeName in GENERATORS && !it.isRemembered() }
        if (!generated) return

        report(key, "Remember the key first: val viewModelKey = remember(item) { nextInt().toString() }.")
    }

    private fun KtCallExpression.isRemembered(): Boolean =
        parentsWithSelf
            .filterIsInstance<KtCallExpression>()
            .any { it.calleeName in REMEMBER }

    private companion object {
        val REMEMBER = setOf("remember", "rememberSaveable")
        val GENERATORS = setOf("nextInt", "nextLong", "randomUUID", "currentTimeMillis", "nanoTime")
    }
}
