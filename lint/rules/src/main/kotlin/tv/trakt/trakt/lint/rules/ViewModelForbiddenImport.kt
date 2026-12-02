package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtImportDirective

class ViewModelForbiddenImport(
    config: Config,
) : Rule(
        config,
        "Reports imports a ViewModel must not depend on, such as Context, Compose UI or data sources.",
    ) {
    private val imports: Map<String, String> by config(emptyList<String>()) { parseReasons(it) }

    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)

        if (!importDirective.containingKtFile.isViewModelFile()) return

        val name = importDirective.importedFqName?.asString() ?: return
        val prefix = imports.keys.firstOrNull(name::startsWith) ?: return

        report(importDirective, "A ViewModel must not import `$name`. ${imports.getValue(prefix)}")
    }
}
