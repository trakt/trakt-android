package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClass

class UnstableStateCollection(
    config: Config,
) : Rule(
        config,
        "Reports screen state classes that hold plain collections, which are unstable to Compose.",
    ) {
    override fun visitClass(klass: KtClass) {
        super.visitClass(klass)

        if (!klass.containingKtFile.name.endsWith("State.kt")) return
        if (!klass.isData()) return

        klass.primaryConstructorParameters
            .filter { parameter -> UNSTABLE.containsMatchIn(parameter.typeReference?.text.orEmpty()) }
            .forEach { report(it, "Use ImmutableList, ImmutableSet or ImmutableMap for `${it.name}`.") }
    }

    private companion object {
        val UNSTABLE = Regex("""^(Mutable)?(List|Set|Map|Collection)<""")
    }
}
