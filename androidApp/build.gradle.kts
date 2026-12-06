import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

ktlint {
    version = libs.versions.ktlintCli.get()
    filter {
        val buildPath = layout.buildDirectory.get().asFile.path
        exclude { it.file.path.startsWith(buildPath) }
    }
}

detekt {
    source.setFrom("src")
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutinesCore)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.testCore)
    testImplementation(libs.compose.uiTestJunit4)
}

android {
    namespace = "dev.yuyuyuyuyu.locationremover"
    compileSdk {
        version = release(providers.gradleProperty("sdk.compile").get().toInt()) {
            minorApiLevel = providers.gradleProperty("sdk.compile.minor").get().toInt()
        }
    }

    defaultConfig {
        applicationId = "dev.yuyuyuyuyu.locationremover"
        minSdk = providers.gradleProperty("sdk.min").get().toInt()
        targetSdk = providers.gradleProperty("sdk.target").get().toInt()
        versionCode = providers.gradleProperty("app.versionCode").orElse("1").get().toInt()
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    val uploadKeystoreFile = providers.gradleProperty("uploadKeystoreFile").orNull
    signingConfigs {
        if (uploadKeystoreFile != null) {
            create("upload") {
                storeFile = file(uploadKeystoreFile)
                storePassword = providers.gradleProperty("uploadKeystorePassword").get()
                keyAlias = providers.gradleProperty("uploadKeyAlias").get()
                keyPassword = providers.gradleProperty("uploadKeyPassword").get()
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}