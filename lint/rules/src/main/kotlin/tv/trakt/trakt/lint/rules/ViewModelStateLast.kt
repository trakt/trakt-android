package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtProperty

class ViewModelStateLast(
    config: Config,
) : Rule(
        config,
        "Reports ViewModels that do not end with `state`, followed only by `events`.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        val state = classOrObject.stateProperty() ?: return
        val members = classOrObject.body?.declarations.orEmpty().filterNot { it is KtClassOrObject }
        val events = members.firstOrNull { it is KtProperty && it.name == "events" }
        val belowState = members.dropWhile { it != state }.drop(1)

        if (belowState.any { it != events }) {
            report(
                state,
                "`state` must be the last declaration in ${classOrObject.name}. Only `events` may follow it.",
            )
        }
        if (events != null && events !in belowState) {
            report(events, "`events` must be declared below `state` in ${classOrObject.name}.")
        }
    }
}
