package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

class ViewModelCombineIndexedCast(
    config: Config,
) : Rule(
        config,
        "Reports ViewModel `state` properties not built with the indexed-cast `combine` form.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        val state = classOrObject.stateProperty() ?: return
        val combine = state.initializer
            ?.collectDescendantsOfType<KtCallExpression> { it.calleeName == "combine" }
            ?.firstOrNull()

        if (combine == null) {
            report(state, "`state` must be built with combine(...) { state -> ... }.")
            return
        }

        val parameters = combine.lambdaArguments.firstOrNull()?.getLambdaExpression()?.valueParameters.orEmpty()
        if (parameters.size <= 1) return

        report(combine, "Use the indexed-cast form: combine(...) { state -> State(state[0] as T, ...) }.")
    }
}
