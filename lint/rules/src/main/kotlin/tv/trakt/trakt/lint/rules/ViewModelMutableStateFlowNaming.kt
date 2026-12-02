package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClassOrObject

class ViewModelMutableStateFlowNaming(
    config: Config,
) : Rule(
        config,
        "Reports MutableStateFlow properties in ViewModels that are not named `<field>State`.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        classOrObject
            .mutableFlowProperties("MutableStateFlow")
            .filterNot { it.name.orEmpty().endsWith("State") }
            .forEach { report(it, "Name this flow `<field>State`, for example `itemsState`.") }
    }
}
