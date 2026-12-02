package tv.trakt.trakt.lint.architecture

import org.junit.Test

class PlatformBoundariesTest {
    @Test
    fun `remote config is activated only by the manager`() {
        assertNoFiles(
            "Only RemoteConfigManager may call fetchAndActivate() or activate().",
            Project
                .filesMatching(Regex("""fetchAndActivate\(|\.activate\(\)"""))
                .filterNot { it.name == "RemoteConfigManager" },
        )
    }

    @Test
    fun `firebase analytics stays behind the analytics interface`() {
        assertNoFiles(
            "Use the Analytics interface outside common/firebase/analytics/.",
            Project.scope.files
                .filter { file -> file.imports.any { it.name.startsWith("com.google.firebase.analytics") } }
                .filterNot { "/common/firebase/analytics/" in it.path },
        )
    }

    @Test
    fun `preview feature keys are resolved by the feature flags package`() {
        assertNoFiles(
            "Resolve preview features through FeatureFlagsUseCase.",
            Project
                .filesMatching(Regex(""""[a-z_]*preview_feature_"""))
                .filterNot { "/core/featureflags/" in it.path || it.name == "FirebaseConfig" },
        )
    }

    @Test
    fun `colours come from the trakt theme`() {
        assertNoFiles(
            "Read colours from TraktTheme.colors, not MaterialTheme.colorScheme.",
            Project.filesMatching(Regex("""MaterialTheme\.colorScheme""")),
        )
    }

    @Test
    fun `the hosting activity comes from LocalActivity`() {
        assertNoFiles(
            "Use LocalActivity.current instead of casting LocalContext.current.",
            Project.filesMatching(Regex("""LocalContext\.current as""")),
        )
    }

    @Test
    fun `navigation uses typed routes`() {
        assertNoFiles(
            "Use @Serializable typed routes, not string routes.",
            Project.filesMatching(Regex("""\b(composable|navigate)\(\s*"""")),
        )
    }

    @Test
    fun `nothing is cached forever`() {
        assertNoFiles(
            "Use a TTL instead of Duration.INFINITE.",
            Project.filesMatching(Regex("""Duration\.INFINITE""")),
        )
    }
}
