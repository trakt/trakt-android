package tv.trakt.trakt.lint.rules

import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

class TraktRuleSetProvider : RuleSetProvider {
    override val ruleSetId = RuleSetId("trakt")

    override fun instance(): RuleSet =
        RuleSet(
            ruleSetId,
            listOf(
                ::AccessibilitySemantics,
                ::ConstructorPropertyAsParameter,
                ::DashCharacter,
                ::ForbiddenCall,
                ::FromDtoPurity,
                ::HardcodedComposeText,
                ::InlineTextStyle,
                ::KoinConstructorDsl,
                ::MissingOverscrollEffect,
                ::NonNullAssertion,
                ::PreviewThemeWrapper,
                ::SwallowedCancellation,
                ::TimberStringTemplate,
                ::UnrememberedViewModelKey,
                ::UnstableStateCollection,
                ::ViewModelCombineIndexedCast,
                ::ViewModelForbiddenImport,
                ::ViewModelMutableFlowVisibility,
                ::ViewModelMutableStateFlowNaming,
                ::ViewModelSize,
                ::ViewModelStateExplicitType,
                ::ViewModelStateIn,
                ::ViewModelStateLast,
            ),
        )
}
