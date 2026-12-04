plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// ---------------------------------------------------------------------------
// Configuración de OpenAI leída de <raíz>/.env (excluido de Git).
// Si .env no existe, la app compila en modo simulado (LLM_MOCK=true) sin clave.
// ---------------------------------------------------------------------------
val envFile = rootProject.file(".env")
val env: Map<String, String> = if (envFile.exists()) {
    envFile.readLines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
        .associate { line ->
            val (k, v) = line.split("=", limit = 2)
            k.trim() to v.trim().removeSurrounding("\"")
        }
} else emptyMap()

val allowedModels = setOf("gpt-4o-mini")
val openAiModel = env["OPENAI_MODEL"].takeUnless { it.isNullOrBlank() } ?: "gpt-4o-mini"
require(openAiModel in allowedModels) {
    "OPENAI_MODEL=$openAiModel no está permitido. Este proyecto solo usa: $allowedModels"
}
// Se acepta OPENAI_API_KEY u OPENAI_TOKEN (el equipo usa este último nombre en su .env).
val openAiKey = env["OPENAI_API_KEY"].takeUnless { it.isNullOrBlank() } ?: env["OPENAI_TOKEN"].orEmpty()
val openAiMaxTokens = env["OPENAI_MAX_TOKENS"]?.toIntOrNull()?.coerceIn(50, 800) ?: 400
val openAiBudget = env["OPENAI_BUDGET_USD"]?.toDoubleOrNull()?.coerceIn(0.0, 12.0) ?: 2.0
// Sin clave siempre se usa el modo simulado, para que un clon limpio compile y funcione.
val llmMock = openAiKey.isBlank() || (env["LLM_MOCK"]?.toBooleanStrictOrNull() ?: true)

fun String.asBuildConfigString() = "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "mx.ipn.escom.agendaia"
    compileSdk = 35

    defaultConfig {
        applicationId = "mx.ipn.escom.agendaia"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "OPENAI_API_KEY", openAiKey.asBuildConfigString())
        buildConfigField("String", "OPENAI_MODEL", openAiModel.asBuildConfigString())
        buildConfigField("int", "OPENAI_MAX_TOKENS", openAiMaxTokens.toString())
        buildConfigField("double", "OPENAI_BUDGET_USD", openAiBudget.toString())
        buildConfigField("boolean", "LLM_MOCK", llmMock.toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    }
    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/INDEX.LIST", "/META-INF/io.netty.versions.properties")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
