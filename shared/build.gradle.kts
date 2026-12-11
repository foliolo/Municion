import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.buildkonfig)
    alias(libs.plugins.ktlint.jlleitschuh)
    alias(libs.plugins.mokkery)
}

val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }

fun localProperty(name: String): String = localProperties.getProperty(name) ?: ""

kotlin {
    compilerOptions {
        // Room generates an `actual object` for @ConstructedBy; silences the KT-61573 beta note.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
        iosTarget.compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    // Required by GitLive Firebase, Room/Native and purchases-kmp iOS bindings.
                    optIn.add("kotlinx.cinterop.ExperimentalForeignApi")
                }
            }
        }
    }

    android {
        namespace = "al.ahgitdevelopment.municion.shared"
        compileSdk =
            libs.versions.android.compileSdk
                .get()
                .toInt()
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()

        // GitLive and kotlin.uuid publish bytecode built at JVM 17.
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        androidResources {
            // MANDATORY: without this, Compose resources in this KMP library are not
            // packaged into the consuming :androidApp APK under AGP 9 (CMP-9547).
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        // Keep rules for :shared code travel with the library to the app's R8 (specs/r8-release).
        optimization {
            consumerKeepRules.apply {
                publish = true
                file("consumer-rules.pro")
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            // Navigation
            implementation(libs.androidx.navigation.compose)

            // Kotlinx
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            // DI (Koin)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.compose.viewmodel.navigation)

            // Room runtime (annotation processors wired separately via KSP)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)

            // Settings (KMP key-value store)
            implementation(libs.multiplatform.settings.noArg)
            implementation(libs.multiplatform.settings.coroutines)

            // Images
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.ktor.client.core)

            // Gallery/file picker (Android + iOS, no cinterop)
            implementation(libs.filekit.dialogs.compose)

            // Firebase (multiplatform via GitLive) — Munición uses Realtime Database
            implementation(libs.firebase.gitlive.common)
            // Internal GitLive API for RtdbBooleanSerializer (see libs.versions.toml)
            implementation(libs.firebase.gitlive.common.internal)
            implementation(libs.firebase.gitlive.auth)
            implementation(libs.firebase.gitlive.database)
            implementation(libs.firebase.gitlive.storage)
            implementation(libs.firebase.gitlive.analytics)
            implementation(libs.firebase.gitlive.crashlytics)

            // RevenueCat (common API; iOS native dep handled by Gradle, no SPM/cocoapods)
            implementation(libs.purchases.kmp.core)
            implementation(libs.purchases.kmp.result)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.koin.test)
            implementation(libs.turbine)
            implementation(libs.mokkery.runtime)
            implementation(libs.multiplatform.settings.test)
        }

        getByName("androidHostTest").dependencies {
            // Room migration tests on the host JVM (no device). The Android artifact of sqlite-bundled only
            // ships device .so files, and room-testing's Android helper reads schemas from instrumentation
            // assets, so the tests use the JVM natives and read the exported schemas themselves.
            implementation(libs.androidx.sqlite.bundled.jvm)
            // GitLive's RTDB decoder (GuiaDtoCompatTest) comes from commonMain's firebase-gitlive-common-internal.
            // ScreenRoutesTest lists Route's sealed subclasses (needs full reflection on the JVM).
            implementation(libs.kotlin.reflect)
        }

        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services.auth)
            implementation(libs.googleid)

            // Coroutines Android dispatcher
            implementation(libs.kotlinx.coroutines.android)

            // Ktor engine (Coil network on Android)
            implementation(libs.ktor.client.okhttp)

            // Koin Android
            implementation(libs.koin.android)

            // Background sync (WorkManager) + EXIF image rotation
            implementation(libs.androidx.work.runtime)
            implementation(libs.androidx.exifinterface)

            // Native Firebase Android (App Check provider factories + FCM — not in GitLive)
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.appcheck.playintegrity)
            implementation(libs.firebase.messaging)

            // AdMob
            implementation(libs.play.services.ads)
            implementation(libs.user.messaging.platform)
        }

        iosMain.dependencies {
            // Ktor engine (Coil network on iOS)
            implementation(libs.ktor.client.darwin)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "al.ahgitdevelopment.municion.resources"
    generateResClass = always
}

room {
    schemaDirectory("$projectDir/schemas")
}

// Room KSP per target. App Check Debug provider is wired in :androidApp (debug only).
dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
    androidRuntimeClasspath(libs.compose.uiTooling)
}

buildConfig {
    // Own namespace (matches the module's `namespace` above) so this generated class does not
    // collide with :androidApp's AGP-generated al.ahgitdevelopment.municion.BuildConfig at dex
    // merge time (release fails with "defined multiple times"; debug tolerates it silently).
    packageName("al.ahgitdevelopment.municion.shared")
    useKotlinOutput { internalVisibility = false }

    // iOS only. The Xcode Run Script Phase injects -PappBuildType=release for the Release
    // configuration. The live/test choice for the iOS AdMob units is made HERE, at build time, so
    // the App Store binary contains only the live unit ids and no runtime branch (App Review has
    // flagged build-type switches compiled into the binary before). Android does NOT use this:
    // AdUnitIds.android keys off the APK's own FLAG_DEBUGGABLE. Defaults to "debug" so a bare
    // `./gradlew` never requests live ads.
    val isIosRelease = (project.findProperty("appBuildType") as String?) == "release"

    // AdMob — per-platform unit ids (banner + native advanced). BuildConfig is common; the
    // per-platform selector lives in AdUnitIds (expect/actual). Field names mirror local.properties.
    buildConfigField("ADMOB_APPLICATION_ID", localProperty("ADMOB_APPLICATION_ID"))
    buildConfigField("ADMOB_BOTTOM_BANNER_ID_ANDROID", localProperty("ADMOB_BOTTOM_BANNER_ID_ANDROID"))
    buildConfigField("ADMOB_NATIVE_ADVANCED_ID_ANDROID", localProperty("ADMOB_NATIVE_ADVANCED_ID_ANDROID"))
    buildConfigField("ADMOB_APPLICATION_ID_IOS", localProperty("ADMOB_APPLICATION_ID_IOS"))
    // Non-release iOS builds get Google's official iOS test units (AdMob invalid-traffic policy).
    buildConfigField(
        "ADMOB_BOTTOM_BANNER_ID_IOS",
        if (isIosRelease) localProperty("ADMOB_BOTTOM_BANNER_ID_IOS") else "ca-app-pub-3940256099942544/2934735716",
    )
    buildConfigField(
        "ADMOB_NATIVE_ADVANCED_ID_IOS",
        if (isIosRelease) localProperty("ADMOB_NATIVE_ADVANCED_ID_IOS") else "ca-app-pub-3940256099942544/3986624511",
    )

    // RevenueCat SDK keys (remove-ads entitlement).
    buildConfigField("REVENUECAT_PLAY_SDK_KEY", localProperty("REVENUECAT_PLAY_SDK_KEY"))
    buildConfigField("REVENUECAT_PLAY_SDK_KEY_TEST", localProperty("REVENUECAT_PLAY_SDK_KEY_TEST"))
    buildConfigField("REVENUECAT_APPSTORE_SDK_KEY", localProperty("REVENUECAT_APPSTORE_SDK_KEY"))

    // Firebase Auth social providers.
    buildConfigField("GOOGLE_WEB_CLIENT_ID", localProperty("GOOGLE_WEB_CLIENT_ID"))
}

ktlint {
    android.set(false)
    outputToConsole.set(true)
    ignoreFailures.set(false)
    filter {
        exclude("**/build/**")
        exclude("**/generated/**")
        exclude { element ->
            element.file.path.contains("${File.separator}build${File.separator}generated${File.separator}")
        }
        include("**/kotlin/**")
    }
}
