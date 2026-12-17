plugins {
    application
}

repositories {
    mavenCentral()
}

val operatingSystem = System.getProperty("os.name").lowercase()
val architecture = when (val name = System.getProperty("os.arch")) {
    "aarch64", "arm64" -> "arm64"
    "amd64", "x86_64" -> "x86_64"
    else -> error("Unsupported CPU architecture for ND4J: $name")
}
val nativePlatform = when {
    operatingSystem.startsWith("mac") -> "macosx-$architecture"
    operatingSystem.startsWith("linux") -> "linux-$architecture"
    operatingSystem.startsWith("windows") && architecture == "x86_64" -> "windows-$architecture"
    else -> error("Unsupported ND4J platform: $operatingSystem/$architecture")
}

dependencies {
    implementation(libs.dl4j.nn)
    implementation(libs.dl4j.datasets) {
        // The MNIST iterator does not use DataVec's image codecs.
        exclude(group = "org.datavec", module = "datavec-data-image")
        exclude(group = "org.deeplearning4j", module = "deeplearning4j-datavec-iterators")
    }

    runtimeOnly(libs.nd4j.native)
    runtimeOnly(variantOf(libs.nd4j.native) { classifier(nativePlatform) })
    runtimeOnly(libs.openblas)
    runtimeOnly(variantOf(libs.openblas) { classifier(nativePlatform) })
    runtimeOnly(libs.slf4j.simple)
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
        languageVersion = JavaLanguageVersion.of(21)
    }
}

application {
    mainClass = "ru.khramov.App"
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}
