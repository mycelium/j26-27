plugins {
    application
}

repositories {
    mavenCentral()
}

// Загружаем нативные библиотеки только для текущей системы.
val os = when (System.getProperty("os.name").substringBefore(' ')) {
    "Mac" -> "macosx"
    "Windows" -> "windows"
    "Linux" -> "linux"
    else -> error("ОС не поддерживается")
}
val arch = when (val name = System.getProperty("os.arch")) {
    "amd64" -> "x86_64"
    "aarch64" -> "arm64"
    else -> name
}
val platform = "$os-$arch"

dependencies {
    implementation(libs.dl4j.nn)
    implementation(libs.dl4j.datasets) {
        exclude(group = "org.datavec", module = "datavec-data-image")
    }
    runtimeOnly(libs.nd4j.native)
    runtimeOnly(variantOf(libs.nd4j.native) { classifier(platform) })
    runtimeOnly(variantOf(libs.openblas) { classifier(platform) })
    runtimeOnly("org.slf4j:slf4j-nop:1.7.36")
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
        languageVersion = JavaLanguageVersion.of(23)
    }
}

application {
    mainClass = "org.demakov.App"
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
    systemProperty("org.deeplearning4j.resources.directory", rootProject.file("data/mnist"))
    environment("OMP_NUM_THREADS", "4")
    environment("OPENBLAS_NUM_THREADS", "4")
}
