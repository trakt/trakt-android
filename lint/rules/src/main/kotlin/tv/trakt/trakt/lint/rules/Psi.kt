package tv.trakt.trakt.lint.rules

import com.intellij.psi.PsiElement
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.psiUtil.parents

internal fun Rule.report(
    element: PsiElement,
    message: String,
) = report(Finding(Entity.from(element), message))

internal fun PsiElement.isInPreview(): Boolean =
    parents
        .filterIsInstance<KtNamedFunction>()
        .any { function ->
            function.annotationEntries.any { it.shortName?.asString()?.contains("Preview") == true }
        }

internal val KtCallExpression.calleeName: String?
    get() = calleeExpression?.text

internal val KtCallExpression.receiverName: String?
    get() {
        val qualified = parent as? KtQualifiedExpression ?: return null
        if (qualified.selectorExpression != this) return null
        return qualified.receiverExpression.text.substringAfterLast('.')
    }

internal fun KtCallExpression.argument(name: String): KtValueArgument? =
    valueArguments.firstOrNull { it.getArgumentName()?.asName?.asString() == name }

internal fun KtFile.isViewModelFile(): Boolean = name.endsWith("ViewModel.kt")

internal fun KtClassOrObject.isViewModel(): Boolean = name?.endsWith("ViewModel") == true

internal fun KtClassOrObject.stateProperty(): KtProperty? {
    if (!isViewModel()) return null
    return body?.properties?.firstOrNull { it.name == "state" }
}

internal fun KtClassOrObject.mutableFlowProperties(vararg builders: String): List<KtProperty> {
    if (!isViewModel()) return emptyList()
    return body?.properties.orEmpty().filter { property ->
        (property.initializer as? KtCallExpression)?.calleeName in builders
    }
}

internal fun parseReasons(entries: List<String>): Map<String, String> =
    entries.associate { entry ->
        entry.substringBefore(" = ").trim() to entry.substringAfter(" = ", "").trim()
    }
