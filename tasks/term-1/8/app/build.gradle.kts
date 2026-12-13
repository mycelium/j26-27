plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.dl4j.core)

    implementation("org.nd4j:nd4j-native:1.0.0-M2.1")
    runtimeOnly("org.nd4j:nd4j-native:1.0.0-M2.1:macosx-arm64")
    runtimeOnly("org.bytedeco:openblas:0.3.21-1.5.8:macosx-arm64")
    runtimeOnly("org.bytedeco:javacpp:1.5.8:macosx-arm64")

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
        languageVersion = JavaLanguageVersion.of(23)
    }
}

application {
    mainClass = "org.example.App"
    applicationDefaultJvmArgs = listOf("-Xmx2g")
}
