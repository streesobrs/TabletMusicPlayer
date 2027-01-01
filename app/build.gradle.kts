import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// ---------------------------------------------------------------------------
// 版本号：读取根目录 version.properties（可用 -PversionName= / -PversionCode= 或同名环境变量临时覆盖）
// ---------------------------------------------------------------------------
val versionProps = Properties().apply {
    val file = rootProject.file("version.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun versionOverride(name: String): String? =
    (findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }

val appVersionName: String = versionOverride("versionName") ?: versionProps.getProperty("VERSION_NAME") ?: "1.0.0"
val appVersionCode: Int = (versionOverride("versionCode") ?: versionProps.getProperty("VERSION_CODE"))?.toIntOrNull() ?: 1

// ---------------------------------------------------------------------------
// 发布签名：优先级从高到低
// 1. CI Secrets / 环境变量提供的私有 keystore（SIGNING_KEYSTORE_PATH + 密码环境变量）
// 2. 仓库内置默认发布证书 signing/tabletmusicplayer-release.jks（密码见 README，保证每次自动打包签名一致，
//    否则不同机器 / 不同 CI 运行生成的 debug 证书不同，应用内更新会因签名不一致而无法覆盖安装）
// 3. 以上都没有时回退 debug 证书
// ---------------------------------------------------------------------------
val providedKeystorePath: String? = System.getenv("SIGNING_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val providedKeystore: File? = providedKeystorePath?.let { file(it) }?.takeIf { it.exists() }
val bundledKeystore: File = rootProject.file("signing/tabletmusicplayer-release.jks")
val releaseKeystore: File? = providedKeystore ?: bundledKeystore.takeIf { it.exists() }

// 仓库内置默认证书的固定凭据（与 signing/tabletmusicplayer-release.jks 对应）
val bundledStorePassword = "tabletmusicplayer"
val bundledKeyAlias = "tabletmusicplayer"

android {
    namespace = "com.streesobrs.tabletmusicplayer"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.streesobrs.tabletmusicplayer"
        minSdk = 29
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            when {
                releaseKeystore == null -> {
                    initWith(getByName("debug"))
                }
                providedKeystore != null -> {
                    storeFile = providedKeystore
                    storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                    keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                    keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
                }
                else -> {
                    storeFile = bundledKeystore
                    storePassword = bundledStorePassword
                    keyAlias = bundledKeyAlias
                    keyPassword = bundledStorePassword
                }
            }
        }
    }

    buildTypes {
        debug {
            // Debug 与 Release 共用同一签名证书：
            // 1) CI 每次生成的默认 debug 证书都不同，会导致应用内更新下载的 debug 包无法覆盖安装；
            // 2) 正式版与测试版同包名同签名，设置页切换更新渠道后可以直接互相覆盖安装。
            signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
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
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    // Jetpack Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Media3 - 音频播放核心库
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
