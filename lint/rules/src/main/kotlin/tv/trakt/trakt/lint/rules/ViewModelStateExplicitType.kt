package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClassOrObject

class ViewModelStateExplicitType(
    config: Config,
) : Rule(
        config,
        "Reports ViewModel `state` properties that declare an explicit type.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        val type = classOrObject.stateProperty()?.typeReference ?: return

        report(type, "Drop the explicit type: `val state = combine(...)`.")
    }
}
