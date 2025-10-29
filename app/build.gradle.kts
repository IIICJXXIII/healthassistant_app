import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// 读取 local.properties 文件
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.reader().use { reader ->
        localProperties.load(reader)
    }
}

android {
    namespace = "com.example.healthassistant"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.healthassistant"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 【修改】读取新的密钥名称 DOUBAO_API_KEY
        buildConfigField(
            "String",
            "DOUBAO_API_KEY",
            "\"${localProperties.getProperty("DOUBAO_API_KEY")}\""
        )
    }

    // ... 其他部分保持不变 ...
    buildTypes {
        release {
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
}

// ... dependencies 保持不变 ...
dependencies {
    // 默认和核心库
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.swiperefreshlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // 网络请求库 (已整合重复项)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.3")

    // 图片加载库 (【关键修改】使用 annotationProcessor)
    implementation("com.github.bumptech.glide:glide:4.15.1")
    annotationProcessor("com.github.bumptech.glide:compiler:4.15.1") // 纯Java项目使用这个

    // 本地数据库库
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1") // Room的注解处理器，已正确配置

    // Material Design组件库
    implementation("com.google.android.material:material:1.12.0")

    // CameraX库
    val camerax_version = "1.3.3"
    implementation("androidx.camera:camera-core:${camerax_version}")
    implementation("androidx.camera:camera-camera2:${camerax_version}")
    implementation("androidx.camera:camera-lifecycle:${camerax_version}")
    implementation("androidx.camera:camera-view:${camerax_version}")
    //Retrofit - 核心库
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    // Retrofit 的 Gson 转换器，用于JSON和Java对象的自动转换
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    // OkHttp - Retrofit的底层网络引擎，通常会被自动引入，但显式声明更好
    implementation("com.squareup.okhttp3:okhttp:4.10.0")
    // OkHttp 的日志拦截器，用于在Logcat中打印详细的网络请求和响应信息，调试神器！
    implementation("com.squareup.okhttp3:logging-interceptor:4.10.0")
    // 图表库
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // 【已移除】删除了所有重复的依赖和错误的 kapt 指令
}