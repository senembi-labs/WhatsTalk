plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Versão: o CI injeta VERSION_CODE (número do run) e VERSION_NAME.
val ciVersionCode = System.getenv("VERSION_CODE")?.toIntOrNull()
val ciVersionName = System.getenv("VERSION_NAME")

/** Valor de configuração: -Pprop, variável de ambiente (vars do GitHub) ou padrão. */
fun cfg(prop: String, env: String, def: String): String =
    (project.findProperty(prop) as String?) ?: System.getenv(env)?.takeIf { it.isNotBlank() } ?: def

// AdMob. IDs de anúncio NÃO são segredo (vão dentro do app). Enquanto o app "WhatsTalk" e os blocos
// não existirem na conta AdMob Senembi (pub-7098003064981524), ficam os IDs de TESTE do Google.
// Para trocar: editar os padrões abaixo ou criar as variáveis ADMOB_* no repositório (Settings > Variables).
val admobAppId = cfg("admobAppId", "ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")
val admobBanner = cfg("admobBanner", "ADMOB_BANNER", "ca-app-pub-3940256099942544/9214589741")
val admobInterstitial = cfg("admobInterstitial", "ADMOB_INTERSTITIAL", "ca-app-pub-3940256099942544/1033173712")
val privacyUrl = cfg("privacyUrl", "PRIVACY_URL", "https://senembi.com.br/senembi-t-apps/whatstalk-privacidade/")

android {
    namespace = "com.senembi.whatstalk"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.senembi.whatstalk"
        // 26 como os outros apps Senembi; o reconhecimento 100% no aparelho exige Android 12+ (API 31),
        // abaixo disso o app pede ao reconhecedor padrão que prefira o modo offline.
        minSdk = 26
        targetSdk = 36
        versionCode = ciVersionCode ?: 1
        versionName = ciVersionName ?: "0.1.0-local"
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_BANNER", "\"$admobBanner\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL", "\"$admobInterstitial\"")
        buildConfigField("boolean", "ADMOB_TEST_IDS", (admobAppId.startsWith("ca-app-pub-3940256099942544")).toString())
        buildConfigField("String", "PRIVACY_URL", "\"$privacyUrl\"")
    }

    buildTypes {
        release {
            // Sem R8 por enquanto: o app é pequeno e evita regras de keep para serialização/AdMob.
            isMinifyEnabled = false
            // Sem signingConfig: o .aab sai sem assinatura e é assinado com a chave de upload
            // pelo workflow "WhatsTalk - assinar .aab da Play" do 3Drawn-App (onde estão os secrets).
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    // Áudios Opus dos pacotes ficam sem compressão no APK (o MediaPlayer lê direto do asset).
    androidResources {
        noCompress += listOf("opus", "ogg")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":engine"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    // O AdMob/UMP puxa um androidx.fragment antigo (< 1.3.0); o registerForActivityResult do
    // microfone exige 1.3.0+ (lint InvalidFragmentVersionForActivityResult no release).
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)
    debugImplementation(libs.androidx.ui.tooling)
}
