plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    // DeepLearning4j: neural network API, MNIST iterator, model serialization
    implementation(libs.dl4j.core)
    // ND4J CPU backend (all platforms)
    implementation(libs.nd4j.native)
    // Simple console logging (training score output)
    implementation(libs.slf4j.simple)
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
    // DL4J keeps most data off-heap, so give the JVM some room
    applicationDefaultJvmArgs = listOf("-Xmx4g")
}

tasks.test {
    maxHeapSize = "2g"
}
