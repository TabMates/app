plugins {
    alias(libs.plugins.tabmates.convention.cmp.library)
    alias(libs.plugins.tabmates.convention.koin)
}

kotlin {
    // Source set declarations.
    // Declaring a target automatically creates a source set with the same name. By default, the
    // Kotlin Gradle Plugin creates additional source sets that depend on each other, since it is
    // common to share sources between related targets.
    // See: https://kotlinlang.org/docs/multiplatform-hierarchy.html
    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.core.domain)
                implementation(libs.koin.core)
                implementation(libs.jetbrains.navigation3.ui)
                implementation(libs.jetbrains.lifecycle.compose)
                implementation(libs.jetbrains.compose.viewmodel)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }

        androidMain {
            dependencies {
                implementation(libs.androidx.biometric.compose)
            }
        }

        // Android and iOS use their system prompts directly. KSafe's Android artifact would need
        // MainActivity to be a FragmentActivity, so keep it out of commonMain.
        desktopMain {
            dependencies {
                implementation(libs.ksafe.biometrics)
            }
        }

        webMain {
            dependencies {
                implementation(libs.ksafe.biometrics)
            }
        }

        getByName("androidDeviceTest") {
            dependencies {
            }
        }

        iosMain {
            dependencies {
            }
        }
    }
}
