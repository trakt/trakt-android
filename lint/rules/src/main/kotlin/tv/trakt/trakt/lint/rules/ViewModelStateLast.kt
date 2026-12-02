package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClassOrObject

class ViewModelStateLast(
    config: Config,
) : Rule(
        config,
        "Reports ViewModels whose `state` is not the last declaration in the class.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        val state = classOrObject.stateProperty() ?: return
        val members = classOrObject.body?.declarations.orEmpty().filterNot { it is KtClassOrObject }
        if (members.lastOrNull() == state) return

        report(state, "`state` must be the last declaration in ${classOrObject.name}.")
    }
}
