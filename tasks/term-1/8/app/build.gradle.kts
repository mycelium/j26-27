plugins {
    application
}

repositories {
    mavenCentral()
}

val dl4jVersion = "1.0.0-M2.1"

dependencies {
    implementation("org.deeplearning4j:deeplearning4j-nn:$dl4jVersion")
    implementation("org.deeplearning4j:deeplearning4j-datasets:$dl4jVersion")

    implementation("org.nd4j:nd4j-native:$dl4jVersion")
    runtimeOnly("org.nd4j:nd4j-native:$dl4jVersion:windows-x86_64")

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
        languageVersion = JavaLanguageVersion.of(21)
    }
}

application {
    mainClass = "org.example.App"

    applicationDefaultJvmArgs = listOf(
        "-Xms256m",
        "-Xmx1536m",
        "-Dorg.bytedeco.javacpp.maxbytes=2G",
        "-Dorg.bytedeco.javacpp.maxphysicalbytes=4G"
    )
}