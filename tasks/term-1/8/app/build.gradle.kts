plugins {
    application
}

repositories {
    mavenCentral()
}

val dl4jVersion = "1.0.0-M2.1"
val os = System.getProperty("os.name").lowercase()
val arch = System.getProperty("os.arch")
val appleSilicon = os.contains("mac") && (arch == "aarch64" || arch == "arm64")

dependencies {
    implementation("org.deeplearning4j:deeplearning4j-nn:$dl4jVersion")
    implementation("org.deeplearning4j:deeplearning4j-datasets:$dl4jVersion")

    if (appleSilicon) {
        implementation("org.nd4j:nd4j-native:$dl4jVersion")
        runtimeOnly("org.nd4j:nd4j-native:$dl4jVersion:macosx-arm64")
        implementation("org.bytedeco:openblas:0.3.21-1.5.8")
        runtimeOnly("org.bytedeco:openblas:0.3.21-1.5.8:macosx-arm64")
        runtimeOnly("org.bytedeco:javacpp:1.5.8:macosx-arm64")
    } else {
        implementation("org.nd4j:nd4j-native-platform:$dl4jVersion")
    }
    runtimeOnly("org.slf4j:slf4j-simple:1.7.36")
}

testing {
    suites {
        val test by getting(JvmTestSuite::class) {
            useJUnitJupiter("5.12.1")
        }
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "org.example.App"
    applicationDefaultJvmArgs = listOf("-Xmx2g", "--enable-native-access=ALL-UNNAMED", "-Djava.awt.headless=true")
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}

tasks.test {
    maxHeapSize = "2g"
    jvmArgs("--enable-native-access=ALL-UNNAMED", "-Djava.awt.headless=true")
}
