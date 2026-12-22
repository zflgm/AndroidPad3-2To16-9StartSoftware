plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// -Pphone=true 生成手机端版本：只保留调度、游戏、战报，不做分辨率改写
val phoneBuild = (project.findProperty("phone") as String?)?.toBoolean() ?: false

android {
    namespace = "com.zflgm.lolm169"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.zflgm.lolm169"
        minSdk = 26
        targetSdk = 37
        versionCode = if (phoneBuild) 20 else 19
        versionName = if (phoneBuild) "1.7.4-phone" else "1.6.11"
        buildConfigField("boolean", "PHONE", phoneBuild.toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.19.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
