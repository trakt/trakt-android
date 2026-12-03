package tv.trakt.trakt.lint.rules

import dev.detekt.api.Rule
import dev.detekt.test.TestConfig
import org.junit.Test

class ViewModelRulesTest {
    private val canonical = """
        class HomeViewModel : ViewModel() {
            private val initialState = HomeState()
            private val itemsState = MutableStateFlow(initialState.items)

            fun reload() = Unit

            val state = combine(itemsState, loadingState) { state ->
                HomeState(items = state[0] as Items)
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = initialState,
            )

            val events: Flow<Event>
                field = MutableSharedFlow<Event>(replay = 0)
        }
    """

    private val drifted = """
        class HomeViewModel : ViewModel() {
            val itemsFlow = MutableStateFlow(emptyList<String>())

            val state: StateFlow<HomeState> = combine(itemsFlow, loadingState) { items, loading ->
                HomeState(items, loading)
            }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeState())

            fun reload() = Unit
        }
    """

    private val stateRules: List<Rule>
        get() = listOf(
            ViewModelStateLast(defaults),
            ViewModelStateExplicitType(defaults),
            ViewModelStateIn(defaults),
            ViewModelCombineIndexedCast(defaults),
            ViewModelMutableFlowVisibility(defaults),
            ViewModelMutableStateFlowNaming(defaults),
        )

    @Test
    fun `canonical view model passes every state rule`() {
        stateRules.forEach { it.assertFindings(0, canonical, fileName = "HomeViewModel.kt") }
    }

    @Test
    fun `drifted view model fails every state rule`() {
        stateRules.forEach { it.assertFindings(1, drifted, fileName = "HomeViewModel.kt") }
    }

    @Test
    fun `state rules ignore classes that are not view models`() {
        stateRules.forEach { it.assertFindings(0, drifted.replace("HomeViewModel", "HomeHolder")) }
    }

    @Test
    fun `events must be declared below state`() {
        val eventsAbove = """
            class HomeViewModel : ViewModel() {
                val events: Flow<Event>
                    field = MutableSharedFlow<Event>(replay = 0)

                val state = combine(itemsState) { state -> HomeState(items = state[0] as Items) }
            }
        """

        ViewModelStateLast(defaults).assertFindings(1, eventsAbove, fileName = "HomeViewModel.kt")
    }

    @Test
    fun `events block with a private flow passes below state`() {
        val pairBelow = """
            class HomeViewModel : ViewModel() {
                val state = combine(itemsState) { state -> HomeState(items = state[0] as Items) }

                private val eventsFlow = MutableSharedFlow<Event>(replay = 0)
                val events = eventsFlow.asSharedFlow()
            }
        """

        ViewModelStateLast(defaults).assertFindings(0, pairBelow, fileName = "HomeViewModel.kt")
    }

    @Test
    fun `events block must not be split around state`() {
        val split = """
            class HomeViewModel : ViewModel() {
                private val eventsFlow = MutableSharedFlow<Event>(replay = 0)

                val state = combine(itemsState) { state -> HomeState(items = state[0] as Items) }

                val events = eventsFlow.asSharedFlow()
            }
        """

        ViewModelStateLast(defaults).assertFindings(1, split, fileName = "HomeViewModel.kt")
    }

    @Test
    fun `stateIn must use the standard arguments`() {
        ViewModelStateIn(defaults).assertFindings(
            1,
            canonical.replace("WhileSubscribed(5_000)", "WhileSubscribed(1_000)"),
            fileName = "HomeViewModel.kt",
        )
    }

    @Test
    fun `forbidden imports apply to view model files only`() {
        val rule = ViewModelForbiddenImport(
            TestConfig("imports" to listOf("android.content.Context = Keep Android types out.")),
        )
        val code = """
            import android.content.Context
            import kotlinx.coroutines.flow.MutableStateFlow
        """

        rule.assertFindings(1, code, fileName = "HomeViewModel.kt")
        rule.assertFindings(0, code, fileName = "HomeScreen.kt")
    }

    @Test
    fun `view model size is limited`() {
        val rule = ViewModelSize(TestConfig("maxLines" to 3))
        val code = "class HomeViewModel\nclass A\nclass B\nclass C"

        rule.assertFindings(1, code, fileName = "HomeViewModel.kt")
        rule.assertFindings(0, code, fileName = "HomeScreen.kt")
        rule.assertFindings(0, "class HomeViewModel", fileName = "HomeViewModel.kt")
        rule.assertFindings(0, "class HomeViewModel\nclass A\nclass B\n\n", fileName = "HomeViewModel.kt")
    }
}
