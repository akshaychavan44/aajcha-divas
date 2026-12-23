plugins {
    id("com.android.application") version "8.13.0" apply false
    id("org.jetbrains.kotlin.android") version "2.2.20" apply false
}

// OneDrive locks files while syncing, which breaks Gradle builds, so build output lives outside it.
if (rootDir.path.contains("OneDrive")) {
    val out = File(System.getProperty("user.home"), ".aajcha-divas-build")
    allprojects { layout.buildDirectory.set(File(out, if (this == rootProject) "root" else name)) }
}
