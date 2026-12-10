plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    val dl4jVersion = "1.0.0-M2.1"
    val osName = System.getProperty("os.name").lowercase()
    val architecture = System.getProperty("os.arch").lowercase()
    val nativeClassifier = when {
        osName.contains("mac") && (architecture == "aarch64" || architecture == "arm64") -> "macosx-arm64"
        osName.contains("mac") -> "macosx-x86_64"
        osName.contains("win") -> "windows-x86_64"
        osName.contains("linux") && (architecture == "aarch64" || architecture == "arm64") -> "linux-arm64"
        else -> "linux-x86_64"
    }
    val bytedecoPlatformModules = listOf(
        "ffmpeg-platform",
        "hdf5-platform",
        "leptonica-platform",
        "opencv-platform",
        "openblas-platform",
        "javacpp-platform"
    )

    implementation("org.deeplearning4j:deeplearning4j-core:$dl4jVersion") {
        bytedecoPlatformModules.forEach { exclude(group = "org.bytedeco", module = it) }
    }
    implementation("org.deeplearning4j:deeplearning4j-datasets:$dl4jVersion") {
        bytedecoPlatformModules.forEach { exclude(group = "org.bytedeco", module = it) }
    }
    implementation("org.bytedeco:javacpp:1.5.7:$nativeClassifier")
    implementation("org.bytedeco:openblas:0.3.19-1.5.7:$nativeClassifier")
    implementation("org.nd4j:nd4j-native:$dl4jVersion")
    implementation("org.nd4j:nd4j-native:$dl4jVersion:$nativeClassifier")
    runtimeOnly("org.slf4j:slf4j-simple:1.7.24")
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.1")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

application {
    mainClass = "org.example.App"
}

tasks.test {
    useJUnitPlatform()
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}
