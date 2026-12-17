plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.konsist)
    testImplementation(libs.junit)
}

tasks.test {
    systemProperty("repoRoot", rootDir.parentFile.path)
    inputs.files(
        listOf("app/src", "tv/src", "wear/src", "common/src").map(rootDir.parentFile::resolve),
    )
}
