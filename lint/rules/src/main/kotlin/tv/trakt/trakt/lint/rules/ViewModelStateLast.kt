package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtProperty

class ViewModelStateLast(
    config: Config,
) : Rule(
        config,
        "Reports ViewModels that do not end with `state`, followed only by the events block.",
    ) {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)

        val state = classOrObject.stateProperty() ?: return
        val members = classOrObject.body?.declarations.orEmpty().filterNot { it is KtClassOrObject }
        val eventsBlock = members.filter { it is KtProperty && it.name in EVENTS_BLOCK }
        val belowState = members.dropWhile { it != state }.drop(1)

        if (belowState.any { it !in eventsBlock }) {
            report(
                state,
                "`state` must be the last declaration in ${classOrObject.name}. " +
                    "Only the events block (`eventsFlow`, `events`) may follow it.",
            )
        }

        val misplaced = eventsBlock.filterNot { it in belowState }
        if (misplaced.isEmpty()) return

        report(
            eventsBlock.firstOrNull { it.name == "events" } ?: misplaced.first(),
            "The events block (`eventsFlow`, `events`) must be declared together below `state` " +
                "in ${classOrObject.name}.",
        )
    }

    private companion object {
        val EVENTS_BLOCK = setOf("eventsFlow", "events")
    }
}
