plugins {
    base
    `jvm-toolchains`
    alias(libs.plugins.kotlin.jvm) apply false
}

val repoRoot: File = rootDir.parentFile
val sources = listOf("app/src", "tv/src", "wear/src", "common/src").map(repoRoot::resolve)

val detektCli = configurations.create("detektCli") {
    isCanBeConsumed = false
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE, objects.named(TargetJvmEnvironment.STANDARD_JVM))
    }
}

dependencies {
    detektCli(libs.detekt.cli)
    detektCli(project(":rules"))
}

fun JavaExec.configureDetekt() {
    group = "verification"
    mainClass.set("dev.detekt.cli.Main")
    classpath = detektCli
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(17))
        },
    )
    args(
        "--input", sources.joinToString(File.pathSeparator),
        "--config", file("detekt.yml").path,
        "--baseline", file("detekt-baseline.xml").path,
        "--base-path", repoRoot.path,
        "--analysis-mode", "light",
        "--parallel",
    )
}

tasks.register<JavaExec>("detekt") {
    description = "Checks app, tv and common sources against the project rules."
    configureDetekt()
}

tasks.register<JavaExec>("detektBaseline") {
    description = "Rewrites the baseline with every current finding."
    configureDetekt()
    args("--create-baseline")
}

tasks.named("check") {
    dependsOn("detekt", ":rules:test", ":architecture:test")
}
