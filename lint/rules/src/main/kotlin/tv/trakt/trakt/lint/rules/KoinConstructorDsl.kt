package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression

class KoinConstructorDsl(
    config: Config,
) : Rule(
        config,
        "Reports Koin lambda definitions that only call a constructor with `get()` arguments.",
    ) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        val definition = expression.calleeName ?: return
        if (definition !in DEFINITIONS) return
        if (expression.valueArgumentList != null || expression.typeArgumentList != null) return

        val lambda = expression.lambdaArguments.singleOrNull()?.getLambdaExpression() ?: return
        if (lambda.valueParameters.isNotEmpty()) return

        val constructor = lambda.bodyExpression?.statements?.singleOrNull() as? KtCallExpression ?: return
        val type = constructor.calleeName?.takeIf { it.first().isUpperCase() } ?: return
        if (constructor.lambdaArguments.isNotEmpty()) return
        if (constructor.valueArguments.size > MAX_OF_PARAMETERS) return
        if (!constructor.valueArguments.all { it.getArgumentExpression()?.text == "get()" }) return

        report(expression, "Use ${definition}Of(::$type) instead of the lambda form.")
    }

    private companion object {
        val DEFINITIONS = setOf("single", "factory", "viewModel", "worker", "scoped")

        // Koin declares its constructor-reference overloads for up to 22 parameters.
        const val MAX_OF_PARAMETERS = 22
    }
}
