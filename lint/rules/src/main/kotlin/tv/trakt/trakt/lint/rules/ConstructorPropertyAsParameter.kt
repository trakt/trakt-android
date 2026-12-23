package tv.trakt.trakt.lint.rules

import dev.detekt.api.Config
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassInitializer
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtSuperTypeCallEntry
import org.jetbrains.kotlin.psi.KtValueArgumentName
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.parents

class ConstructorPropertyAsParameter(
    config: Config,
) : Rule(
        config,
        "Reports private constructor properties that are only read while the class is initialised.",
    ) {
    override fun visitClass(klass: KtClass) {
        super.visitClass(klass)

        if (klass.isData() || klass.isValue()) return

        val candidates = klass.primaryConstructorParameters.filter { it.isPlainPrivateVal() }
        if (candidates.isEmpty()) return

        val references = klass
            .collectDescendantsOfType<KtNameReferenceExpression> { it.parent !is KtValueArgumentName }
            .groupBy { it.getReferencedName() }

        candidates
            .filter { parameter ->
                val usages = references[parameter.name].orEmpty()
                usages.isNotEmpty() && usages.all { it.isReadDuringInitOf(klass) }
            }.forEach {
                report(it, "`${it.name}` is only read during init. Drop `private val`.")
            }
    }

    private fun KtParameter.isPlainPrivateVal(): Boolean =
        hasValOrVar() &&
            !isMutable &&
            hasModifier(KtTokens.PRIVATE_KEYWORD) &&
            !hasModifier(KtTokens.OVERRIDE_KEYWORD) &&
            annotationEntries.isEmpty()

    private fun KtNameReferenceExpression.isReadDuringInitOf(klass: KtClass): Boolean {
        if (isQualifiedSelector()) return false

        // Lambdas and accessors can run after construction, so the nearest one decides.
        val owner = parents
            .takeWhile { it != klass }
            .firstOrNull { it is KtSuperTypeCallEntry || (it is KtDeclaration && !it.isLocalVariable()) }

        return when (owner) {
            is KtSuperTypeCallEntry -> true
            is KtProperty, is KtClassInitializer -> owner.parent == klass.body
            else -> false
        }
    }

    private fun KtNameReferenceExpression.isQualifiedSelector(): Boolean {
        val expression = (parent as? KtCallExpression)?.takeIf { it.calleeExpression == this } ?: this
        return (expression.parent as? KtQualifiedExpression)?.selectorExpression == expression
    }

    private fun KtDeclaration.isLocalVariable(): Boolean = this is KtProperty && isLocal
}
