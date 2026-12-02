package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtClassOrObject

class ViewModelMutableFlowVisibility(
    config: Config,
) : Rule(
        config,
        "Reports MutableStateFlow and MutableSharedFlow properties in ViewModels that are not private.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        classOrObject
            .mutableFlowProperties("MutableStateFlow", "MutableSharedFlow")
            .filterNot { it.hasModifier(KtTokens.PRIVATE_KEYWORD) }
            .forEach { report(it, "`${it.name}` must be private. Expose a read-only flow instead.") }
    }
}
