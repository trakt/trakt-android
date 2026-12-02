package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtQualifiedExpression

class ViewModelStateIn(
    config: Config,
) : Rule(
        config,
        "Reports ViewModel `state` properties that do not end with the standard `stateIn` call.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        val state = classOrObject.stateProperty() ?: return
        val problem = state.stateInProblem() ?: return

        report(state, "$problem Expected: $EXPECTED")
    }

    private fun KtProperty.stateInProblem(): String? {
        val call = (initializer as? KtQualifiedExpression)?.selectorExpression as? KtCallExpression
        if (call?.calleeName != "stateIn") return "`state` must end with stateIn."

        val scope = call.argument("scope")?.getArgumentExpression()?.text
        val started = call.argument("started")?.getArgumentExpression()?.text
        val initialValue = call.argument("initialValue")?.getArgumentExpression()?.text

        if (scope == null || started == null || initialValue == null) return "stateIn must use named arguments."
        if (scope != "viewModelScope") return "stateIn must share in viewModelScope."
        if (!STARTED.matches(started)) return "stateIn must start with WhileSubscribed(5_000)."
        if (initialValue != "initialState") return "stateIn must use initialState as the initial value."

        return null
    }

    private companion object {
        val STARTED = Regex("""(SharingStarted\.)?WhileSubscribed\(5_?000\)""")
        const val EXPECTED =
            "stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), " +
                "initialValue = initialState)."
    }
}
