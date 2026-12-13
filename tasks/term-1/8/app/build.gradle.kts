import java.util.Locale

plugins {
    application
}

repositories {
    mavenCentral()
}

val dl4jVersion = "1.0.0-M2.1"
val os = System.getProperty("os.name").lowercase(Locale.ROOT)
val architecture = when (val arch = System.getProperty("os.arch")) {
    "aarch64", "arm64" -> "arm64"
    "amd64", "x86_64" -> "x86_64"
    else -> error("Unsupported CPU architecture for ND4J: $arch")
}
val nativePlatform = when {
    os.startsWith("mac") -> "macosx-$architecture"
    os.startsWith("linux") -> "linux-$architecture"
    os.startsWith("windows") && architecture == "x86_64" -> "windows-x86_64"
    else -> error("Unsupported platform for ND4J: $os ($architecture)")
}

dependencies {
    implementation("org.deeplearning4j:deeplearning4j-nn:$dl4jVersion")
    implementation("org.deeplearning4j:deeplearning4j-datasets:$dl4jVersion") {
        exclude(group = "org.datavec", module = "datavec-data-image")
    }
    runtimeOnly("org.nd4j:nd4j-native:$dl4jVersion")
    runtimeOnly("org.nd4j:nd4j-native:$dl4jVersion:$nativePlatform")
    runtimeOnly("org.bytedeco:openblas:0.3.19-1.5.7:$nativePlatform")
    runtimeOnly("org.slf4j:slf4j-simple:1.7.36")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}

testing {
    suites {
        named<JvmTestSuite>("test") {
            useJUnitJupiter("5.12.1")
        }
    }
}

application {
    mainClass = "org.example.App"
    applicationDefaultJvmArgs = listOf(
        "-Xmx2g", "-Djava.awt.headless=true", "--enable-native-access=ALL-UNNAMED",
        "-Dorg.slf4j.simpleLogger.defaultLogLevel=warn"
    )
}

tasks.named<JavaExec>("run") {
    workingDir(rootDir)
}
