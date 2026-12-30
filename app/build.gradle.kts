import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.maisha.game"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.maisha.game"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "1.2.1"
        // Hosted policy for Play Store and in-app Settings (see docs/PRIVACY_POLICY.md).
        buildConfigField(
            "String",
            "PRIVACY_POLICY_URL",
            "\"https://github.com/Dr-Rank1/Life-simulator/blob/main/docs/PRIVACY_POLICY.md\""
        )
        resourceConfigurations += listOf(
            "en", "sw", "fr", "pt", "es", "hi", "ar", "de", "in", "id", "ja", "fil"
        )
    }

    signingConfigs {
        if (keystorePropsFile.exists() && keystoreProps.getProperty("storeFile")?.isNotBlank() == true) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            isPseudoLocalesEnabled = true
            val unityGameId = (project.findProperty("UNITY_GAME_ID") as String?)?.takeIf { it.isNotBlank() }
                ?: "6237472"
            val interstitial = (project.findProperty("UNITY_INTERSTITIAL") as String?)?.takeIf { it.isNotBlank() }
                ?: "Interstitial_Android"
            val rewarded = (project.findProperty("UNITY_REWARDED") as String?)?.takeIf { it.isNotBlank() }
                ?: "Rewarded_Android"
            val banner = (project.findProperty("UNITY_BANNER") as String?)?.takeIf { it.isNotBlank() }
                ?: "Banner_Android"
            buildConfigField("Boolean", "USE_TEST_ADS", "true")
            buildConfigField("String", "UNITY_GAME_ID", "\"$unityGameId\"")
            buildConfigField("String", "AD_INTERSTITIAL", "\"$interstitial\"")
            buildConfigField("String", "AD_REWARDED", "\"$rewarded\"")
            buildConfigField("String", "AD_BANNER", "\"$banner\"")
            manifestPlaceholders["playGamesAppId"] = "000000000000"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk {
                debugSymbolLevel = "FULL"
            }
            signingConfigs.findByName("release")?.let { signingConfig = it }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Unity Ads project Game ID and Android Ad Unit IDs (overridable via gradle.properties).
            val unityGameId = (project.findProperty("UNITY_GAME_ID") as String?)?.takeIf { it.isNotBlank() }
                ?: "6237472"
            val interstitial = (project.findProperty("UNITY_INTERSTITIAL") as String?)?.takeIf { it.isNotBlank() }
                ?: "Interstitial_Android"
            val rewarded = (project.findProperty("UNITY_REWARDED") as String?)?.takeIf { it.isNotBlank() }
                ?: "Rewarded_Android"
            val banner = (project.findProperty("UNITY_BANNER") as String?)?.takeIf { it.isNotBlank() }
                ?: "Banner_Android"
            val playGamesAppId = (project.findProperty("PLAY_GAMES_APP_ID") as String?)?.takeIf { it.isNotBlank() }
                ?: "000000000000"
            buildConfigField("Boolean", "USE_TEST_ADS", "false")
            buildConfigField("String", "UNITY_GAME_ID", "\"$unityGameId\"")
            buildConfigField("String", "AD_INTERSTITIAL", "\"$interstitial\"")
            buildConfigField("String", "AD_REWARDED", "\"$rewarded\"")
            buildConfigField("String", "AD_BANNER", "\"$banner\"")
            manifestPlaceholders["playGamesAppId"] = playGamesAppId
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        // Locales are intentionally partial; English resources are the fallback.
        // Keep this visible as a warning so missing copy stays trackable.
        warning += "MissingTranslation"
    }

    bundle {
        language {
            enableSplit = true
        }
        density {
            enableSplit = true
        }
        abi {
            enableSplit = true
        }
    }
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
    metricsDestination = layout.buildDirectory.dir("compose_compiler")
    stabilityConfigurationFile = layout.projectDirectory.file("compose_compiler_config.conf")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)

    implementation(libs.unity.ads)
    implementation(libs.play.services.games)
    implementation(libs.play.billing)
    implementation(libs.play.review)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.tracing)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.coil.compose)
    implementation(libs.haze)
    implementation(libs.haze.materials)
    implementation(libs.compose.shimmer)
    implementation(libs.konfetti.compose)
    implementation(libs.lottie.compose)
    implementation(libs.material.kolor)

    testImplementation("junit:junit:4.13.2")
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation("org.robolectric:robolectric:${libs.versions.robolectric.get()}")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.coroutinesTest.get()}")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation(libs.leakcanary.android)
}

afterEvaluate {
    tasks.findByName("testDebugUnitTest")?.let { unitTestTask ->
        val debugTest = unitTestTask as org.gradle.api.tasks.testing.Test
        tasks.register<org.gradle.api.tasks.testing.Test>("lintEvents") {
            group = "verification"
            description = "Runs the Schema 2.0 event content linter and content safety audit across all JSON packs."
            testClassesDirs = debugTest.testClassesDirs
            classpath = debugTest.classpath
            dependsOn(debugTest.taskDependencies)
            filter {
                includeTestsMatching("com.maisha.game.data.events.EventContentLintTest")
                includeTestsMatching("com.maisha.game.domain.ContentSafetyAuditTest")
            }
        }
        tasks.register<org.gradle.api.tasks.testing.Test>("runBalanceHarness") {
            group = "verification"
            description = "Runs the 5,000-life-per-country JVM balance harness and generates docs/BALANCE_REPORT.md and CSVs."
            testClassesDirs = debugTest.testClassesDirs
            classpath = debugTest.classpath
            dependsOn(debugTest.taskDependencies)
            systemProperty("maisha.runBalanceReport", "true")
            filter {
                includeTestsMatching("com.maisha.game.domain.BalanceReportGeneratorTest")
            }
        }
        tasks.register<org.gradle.api.tasks.testing.Test>("runCareerBalanceHarness") {
            group = "verification"
            description = "Runs the 6-policy Career 2.0 balance harness and generates docs/CAREER_BALANCE_REPORT.md, CSVs, and docs/BALANCE_CHANGELOG.md."
            testClassesDirs = debugTest.testClassesDirs
            classpath = debugTest.classpath
            dependsOn(debugTest.taskDependencies)
            systemProperty("maisha.runCareerBalanceReport", "true")
            System.getProperty("maisha.careerLivesPerCell")?.let {
                systemProperty("maisha.careerLivesPerCell", it)
            }
            filter {
                includeTestsMatching("com.maisha.game.domain.CareerBalanceReportGeneratorTest")
            }
        }
    }
}
