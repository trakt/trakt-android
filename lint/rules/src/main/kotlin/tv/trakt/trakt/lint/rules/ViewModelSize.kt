package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtFile

class ViewModelSize(
    config: Config,
) : Rule(
        config,
        "Reports ViewModel files longer than the allowed number of lines.",
    ) {
    private val maxLines: Int by config(600)

    override fun visit(root: KtFile) {
        super.visit(root)

        if (!root.isViewModelFile()) return

        val lines = root.text.removeSuffix("\n").lines().size
        if (lines <= maxLines) return

        report(
            Finding(
                Entity.atPackageOrFirstDecl(root),
                "${root.name} has $lines lines, the limit is $maxLines. Split it by concern.",
            ),
        )
    }
}
