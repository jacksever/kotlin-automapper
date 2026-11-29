plugins {
    id("kotlin.automapper")
    id("kotlin.automapper.jvm")
    id("kotlin.automapper.publish")
    id("kotlin.automapper.validation")
}

automapper {
    artifact {
        id = "processor"
        name = "Kotlin AutoMapper Processor"
        description =
            "KSP processor for Kotlin AutoMapper, generating Kotlin extension functions for compile-time object mapping in Kotlin Multiplatform"
    }
}

dependencies {
    /**
     * Automapper internal dependencies
     */
    // region Automapper internal dependencies
    implementation(project(":automapper:annotation"))
    // endregion

    /**
     * Kotlinpoet dependencies
     */
    // region Kotlinpoet dependencies
    implementation(libs.com.squareup.kotlinpoet)
    implementation(libs.com.squareup.kotlinpoet.ksp)
    // endregion

    /**
     * Google KSP dependencies
     */
    // region Google KSP dependencies
    implementation(libs.google.devtools.ksp.processor.api)
    // endregion

    // region Testing dependencies
    testImplementation(kotlin("test-junit5"))
    testImplementation(libs.google.devtools.ksp.processor.runtime)
    testImplementation(libs.google.devtools.ksp.processor.common.deps)
    // endregion
}

tasks.test {
    useJUnitPlatform()
}
