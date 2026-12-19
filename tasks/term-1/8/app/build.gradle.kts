plugins {
    application
}

repositories {
    mavenCentral()
}

val platform = when {
    System.getProperty("os.name").startsWith("Windows") -> "windows-x86_64"
    System.getProperty("os.name").startsWith("Mac") -> "macosx-x86_64"
    else -> "linux-x86_64"
}

dependencies {
    implementation(libs.dl4j)
    runtimeOnly(libs.nd4j)
    runtimeOnly("org.nd4j:nd4j-native:${libs.versions.dl4j.get()}:$platform")
    runtimeOnly("org.bytedeco:openblas:${libs.versions.openblas.get()}:$platform")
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
    mainClass = "org.example.App"
    applicationDefaultJvmArgs = listOf("-Xmx2g")
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
    environment("OMP_NUM_THREADS", "3")
    environment("OPENBLAS_NUM_THREADS", "1")
}

tasks.test {
    workingDir = rootProject.projectDir
    inputs.files("../mnist/configuration.json", "../mnist/coefficients.bin", "../data/example.png", "../data/t10k-images-idx3-ubyte.gz", "../data/t10k-labels-idx1-ubyte.gz")
}
