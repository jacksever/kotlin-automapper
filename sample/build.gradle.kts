import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("kotlin.automapper.ksp")
    id("kotlin.automapper.multiplatform")
}

kotlin {
    applyDefaultHierarchyTemplate()

    js {
        browser {
            testTask {
                enabled = false
            }
        }
    }

    jvm {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        mainRun {
            mainClass.set("io.github.jacksever.automapper.sample.MainKt")
        }
    }

    macosArm64 {
        binaries.executable {
            entryPoint = "io.github.jacksever.automapper.sample.main"
        }
    }

    sourceSets {
        commonMain {
            // Compile integration fixtures as shared sample inputs for one KSP generation pass
            kotlin.srcDir("src/testFixtures/kotlin")

            // Share metadata-generated mappers and preserve their producer task dependency
            @OptIn(ExperimentalKotlinGradlePluginApi::class)
            generatedKotlin.srcDir(
                files(layout.buildDirectory.dir("generated/ksp/metadata/commonMain/kotlin"))
                    .builtBy("kspCommonMainKotlinMetadata")
            )

            dependencies {
                implementation(project(":automapper:annotation"))
            }
        }

        val integrationTest = create("integrationTest") {
            dependsOn(commonTest.get())

            dependencies {
                implementation(kotlin("test"))
            }
        }

        jvmTest {
            dependsOn(integrationTest)

            dependencies {
                implementation(kotlin("test-junit5"))
            }
        }

        jsTest {
            dependsOn(integrationTest)
        }

        iosTest {
            dependsOn(integrationTest)
        }

        macosArm64Test {
            dependsOn(integrationTest)
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", project(":automapper:processor"))
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }

// Verify that calls to generated mappers are valid in shared metadata
tasks.named("check") {
    dependsOn("compileCommonMainKotlinMetadata")
}
