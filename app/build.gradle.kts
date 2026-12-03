plugins { id("com.android.application") }

android {
    namespace = "io.github.zilinhero.zilinvchat"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.zilinhero.zilinvchat"
        minSdk = 29
        targetSdk = 35
        versionCode = 49
        versionName = "3.0.0"
    }

    buildTypes {
        release { isMinifyEnabled = false }
        debug { isMinifyEnabled = false }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging { resources { merges += "META-INF/xposed/*" } }
}

dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
}
