package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtCatchClause
import org.jetbrains.kotlin.psi.KtFunctionLiteral
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtTryExpression
import org.jetbrains.kotlin.psi.psiUtil.parents

class SwallowedCancellation(
    config: Config,
) : Rule(
        config,
        "Reports generic catch blocks in coroutine code that do not rethrow CancellationException.",
    ) {
    override fun visitCatchSection(catchClause: KtCatchClause) {
        super.visitCatchSection(catchClause)

        val type = catchClause.catchParameter?.typeReference?.text?.substringAfterLast('.') ?: return
        if (type !in GENERIC_TYPES) return
        if (!catchClause.isInCoroutine()) return
        if (catchClause.handlesCancellation()) return

        report(
            catchClause,
            "Catching $type here swallows CancellationException. Call rethrowCancellation or rethrow it.",
        )
    }

    private fun KtCatchClause.isInCoroutine(): Boolean {
        parents.forEach { parent ->
            when (parent) {
                is KtNamedFunction -> return parent.hasModifier(KtTokens.SUSPEND_KEYWORD)
                is KtFunctionLiteral -> if (parent.builderName() in COROUTINE_BUILDERS) return true
            }
        }
        return false
    }

    private fun KtFunctionLiteral.builderName(): String? {
        val argument = parent?.parent as? KtLambdaArgument ?: return null
        return (argument.parent as? KtCallExpression)?.calleeName
    }

    private fun KtCatchClause.handlesCancellation(): Boolean {
        val earlierClauses = (parent as? KtTryExpression)?.catchClauses.orEmpty().takeWhile { it != this }
        if (earlierClauses.any { it.catchParameter?.typeReference?.text?.endsWith("CancellationException") == true }) {
            return true
        }
        val body = catchBody?.text.orEmpty()
        return CANCELLATION_MARKERS.any(body::contains)
    }

    private companion object {
        val GENERIC_TYPES = setOf("Exception", "Throwable")
        val COROUTINE_BUILDERS = setOf(
            "launch",
            "async",
            "withContext",
            "coroutineScope",
            "supervisorScope",
            "withTimeout",
            "withTimeoutOrNull",
            "flow",
            "channelFlow",
            "callbackFlow",
            "LaunchedEffect",
        )
        val CANCELLATION_MARKERS = listOf("rethrowCancellation", "CancellationException", "ensureActive", "throw ")
    }
}
