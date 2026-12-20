plugins {
    application
}

repositories {
    mavenCentral()
}

val os = System.getProperty("os.name").lowercase()
val arch = when (val cpu = System.getProperty("os.arch")) {
    "aarch64", "arm64" -> "arm64"
    "amd64", "x86_64" -> "x86_64"
    else -> error("Неподдерживаемая архитектура процессора $cpu")
}
val platform = when {
    os.startsWith("mac") -> "macosx-$arch"
    os.startsWith("linux") -> "linux-$arch"
    os.startsWith("windows") && arch == "x86_64" -> "windows-x86_64"
    else -> error("Неподдерживаемая платформа $os $arch")
}

dependencies {
    implementation(libs.dl4j.nn)
    implementation(libs.dl4j.datasets) {
        exclude(group = "org.datavec", module = "datavec-data-image")
        exclude(group = "org.deeplearning4j", module = "deeplearning4j-datavec-iterators")
    }
    runtimeOnly(libs.nd4j.native)
    runtimeOnly(variantOf(libs.nd4j.native) { classifier(platform) })
    runtimeOnly(libs.openblas)
    runtimeOnly(variantOf(libs.openblas) { classifier(platform) })
    runtimeOnly(libs.slf4j.nop)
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
    mainClass = "org.example.App"
    applicationDefaultJvmArgs = listOf("-Xmx2g", "-Djava.awt.headless=true")
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
    environment("OPENBLAS_NUM_THREADS", "4")
    environment("OMP_NUM_THREADS", "4")
}
