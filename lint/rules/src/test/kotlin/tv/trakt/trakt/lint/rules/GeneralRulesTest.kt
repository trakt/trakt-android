package tv.trakt.trakt.lint.rules

import dev.detekt.test.TestConfig
import org.junit.Test

class GeneralRulesTest {
    private val forbiddenCall = ForbiddenCall(
        TestConfig("calls" to listOf("Instant.now = Use nowUtcInstant().", "RuntimeException = Use error().")),
    )

    @Test
    fun `forbidden call matches receiver and bare names`() {
        forbiddenCall.assertFindings(
            3,
            """
            fun test() {
                val a = Instant.now()
                val b = java.time.Instant.now()
                throw RuntimeException("x")
            }
            """,
        )
    }

    @Test
    fun `forbidden call ignores other receivers`() {
        forbiddenCall.assertFindings(
            0,
            """
            fun test() {
                val a = Clock.now()
                val b = nowUtcInstant()
            }
            """,
        )
    }

    @Test
    fun `non-null assertion is reported outside previews only`() {
        NonNullAssertion(defaults).assertFindings(
            1,
            """
            fun production(value: String?) = value!!.length

            @PreviewTraktLightDark
            fun Preview(value: String?) = value!!.length
            """,
        )
    }

    @Test
    fun `timber templates and concatenation are reported`() {
        TimberStringTemplate(defaults).assertFindings(
            2,
            """
            fun test(id: Int) {
                Timber.d("user=${'$'}id")
                Timber.w("user=" + id)
                Timber.d("user=%s", id)
                Timber.e(error, "Failed")
            }
            """,
        )
    }

    @Test
    fun `generic catch in coroutine code must rethrow cancellation`() {
        SwallowedCancellation(defaults).assertFindings(
            2,
            """
            suspend fun load() {
                try { fetch() } catch (error: Exception) { log(error) }
            }

            fun start() {
                scope.launch {
                    try { fetch() } catch (error: Throwable) { log(error) }
                }
            }
            """,
        )
    }

    @Test
    fun `handled cancellation and blocking code are not reported`() {
        SwallowedCancellation(defaults).assertFindings(
            0,
            """
            suspend fun load() {
                try { fetch() } catch (error: Exception) { error.rethrowCancellation { log(error) } }
                try { fetch() } catch (error: CancellationException) { throw error } catch (error: Exception) { log(error) }
                try { fetch() } catch (error: IOException) { log(error) }
            }

            fun blocking() {
                try { read() } catch (error: Exception) { log(error) }
            }
            """,
        )
    }

    @Test
    fun `em and en dashes are reported`() {
        DashCharacter(defaults).assertFindings(
            2,
            """
            // first — second
            val range = "1–2"
            val plain = "1-2"
            """,
        )
    }

    @Test
    fun `koin lambda with only get arguments is reported`() {
        KoinConstructorDsl(defaults).assertFindings(
            2,
            """
            val module = module {
                single { Repository(get(), get()) }
                factory {
                    UseCase(
                        remoteSource = get(),
                    )
                }
                viewModel { (id: Long) -> DetailsViewModel(id, get()) }
                single { Store(dataStore = get(named("x"))) }
                single<Api> { ApiImpl(get()) }
                singleOf(::Other)
                viewModel { Large(${List(23) { "get()" }.joinToString()}) }
            }
            """,
        )
    }

    @Test
    fun `fromDto must stay pure`() {
        FromDtoPurity(defaults).assertFindings(
            2,
            """
            class Movie {
                companion object {
                    suspend fun fromDto(dto: MovieDto): Movie {
                        Timber.d("mapping")
                        return Movie()
                    }
                }
            }
            """,
        )
    }

    @Test
    fun `state classes must hold immutable collections`() {
        UnstableStateCollection(defaults).assertFindings(
            2,
            """
            data class HomeState(
                val items: List<String> = emptyList(),
                val ids: Set<Int>? = null,
                val stable: ImmutableList<String> = persistentListOf(),
            )
            """,
            fileName = "HomeState.kt",
        )
    }

    @Test
    fun `private constructor property read only during init is reported`() {
        ConstructorPropertyAsParameter(defaults).assertFindings(
            3,
            """
            class HomeViewModel(
                private val provider: Provider,
                private val analytics: Analytics,
                private val scope: Scope,
            ) : Base(scope) {
                init {
                    val name = analytics.name
                    provider.launchIn(name)
                }

                val state = combine(provider.stateFlow) { state -> HomeState(state[0]) }
            }
            """,
        )
    }

    @Test
    fun `constructor property read after init is not reported`() {
        ConstructorPropertyAsParameter(defaults).assertFindings(
            0,
            """
            class HomeViewModel(
                private val inFunction: Provider,
                private val inLambda: Provider,
                private val inGetter: Provider,
                private val inObject: Provider,
                private val throughThis: Provider,
            ) {
                private val lazyValue by lazy { inLambda.value }
                private val getterValue get() = inGetter.value
                private val listener = object : Listener { val value = inObject.value }
                private val direct = this.throughThis

                init { inFunction.start() }

                fun load() = inFunction.load()
            }
            """,
        )
    }

    @Test
    fun `constructor properties that must stay properties are not reported`() {
        ConstructorPropertyAsParameter(defaults).assertFindings(
            0,
            """
            data class Item(private val id: Int) { val key = id }

            @JvmInline
            value class Id(private val raw: Int) { init { check(raw > 0) } }

            class Holder(
                val visible: Int,
                parameter: Int,
                private val unused: Int,
                @Keep private val annotated: Int,
            ) {
                val sum = visible + parameter + annotated
            }
            """,
        )
    }
}
