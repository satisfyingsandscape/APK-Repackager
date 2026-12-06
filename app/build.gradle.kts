import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val apktoolAar = layout.buildDirectory.file("apktool/apktool-android-1.0.0.aar")
val downloadApktoolAndroid by tasks.registering {
    outputs.file(apktoolAar)
    doLast {
        val target = apktoolAar.get().asFile
        target.parentFile.mkdirs()
        val url = uri("https://github.com/anirudhmalik/apktool-android/releases/download/v1.0.0/apktool-android-1.0.0.aar").toURL()
        url.openStream().use { input -> target.outputStream().use { output -> input.copyTo(output) } }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(target.readBytes())
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        check(digest == "2efdad9e46570c12db0228949f6ebb42ca25d546c0f2ffbdaa62ebf863e1d4be") {
            "The downloaded Apktool Android runtime did not match its published SHA-256 checksum."
        }
    }
}
val extractApktoolNatives by tasks.registering(Copy::class) {
    dependsOn(downloadApktoolAndroid)
    from({ zipTree(apktoolAar.get().asFile) }) {
        include("jni/**")
        eachFile { path = path.removePrefix("jni/") }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("generated/apktool/jniLibs"))
}
android {
    namespace = "dev.apkrepackager"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.apkrepackager"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "0.2.2"
    }
    sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/apktool/jniLibs"))
    packaging { jniLibs { useLegacyPackaging = true } }
    androidResources { noCompress += "apk" }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
tasks.named("preBuild").configure { dependsOn(extractApktoolNatives) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.apktool:apktool-lib:3.0.3")
    implementation("com.android.tools.build:apksig:8.7.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
