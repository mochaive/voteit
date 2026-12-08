import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun localString(name: String, default: String = ""): String = "\"" + localProperties.getProperty(name, default)
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")
    .replace("\n", "\\n")
    .replace("\r", "\\r") + "\""

android {
    namespace = "com.mochaive.voteit"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.mochaive.voteit"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SUPABASE_URL", localString("supabase.url"))
        buildConfigField("String", "SUPABASE_ANON_KEY", localString("supabase.anonKey"))
        buildConfigField("String", "VOTEIT_REAL", localString("voteit.real", "auth,feed,result,question,opinion,profile"))
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

val integrationTests = providers.gradleProperty("voteit.integration").isPresent

tasks.withType<Test>().configureEach {
    if (integrationTests) {
        include("com/mochaive/voteit/integration/**")
        systemProperty("voteit.supabase.url", providers.environmentVariable("SUPABASE_TEST_URL").getOrElse(""))
        systemProperty("voteit.supabase.anonKey", providers.environmentVariable("SUPABASE_TEST_ANON_KEY").getOrElse(""))
        outputs.upToDateWhen { false }
    } else {
        exclude("com/mochaive/voteit/integration/**")
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.core.splashscreen)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.navigation3)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    implementation(libs.serialization.json)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
