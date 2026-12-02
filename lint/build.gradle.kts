plugins {
    base
    `jvm-toolchains`
    alias(libs.plugins.kotlin.jvm) apply false
}

val repoRoot: File = rootDir.parentFile
val sources = listOf("app/src", "tv/src", "common/src").map(repoRoot::resolve)

val detektCli = configurations.create("detektCli")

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
