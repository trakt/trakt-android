package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

class FromDtoPurity(
    config: Config,
) : Rule(
        config,
        "Reports `fromDto` mappers that suspend, log or block. Mapping must stay pure.",
    ) {
    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)

        if (function.name != "fromDto") return

        if (function.hasModifier(KtTokens.SUSPEND_KEYWORD)) {
            report(function, "`fromDto` must not be a suspend function.")
        }

        function
            .collectDescendantsOfType<KtCallExpression> {
                it.receiverName == "Timber" || it.calleeName == "runBlocking"
            }
            .forEach { report(it, "`fromDto` must stay pure: no logging and no blocking calls.") }
    }
}
