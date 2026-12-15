plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.deeplearning4j:deeplearning4j-nn:1.0.0-M2.1")
    implementation("org.deeplearning4j:deeplearning4j-datasets:1.0.0-M2.1") {
        exclude(group = "org.datavec", module = "datavec-data-image")
    }
    implementation("org.nd4j:nd4j-native:1.0.0-M2.1")
    runtimeOnly("org.nd4j:nd4j-native:1.0.0-M2.1:linux-x86_64")
    runtimeOnly("org.bytedeco:openblas:0.3.19-1.5.7:linux-x86_64")
    runtimeOnly("org.bytedeco:javacpp:1.5.7:linux-x86_64")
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
}

tasks.named<JavaExec>("run") {
    environment("OMP_NUM_THREADS", "3")
    environment("OPENBLAS_NUM_THREADS", "3")
}