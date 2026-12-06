plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    val dl4jVersion = "1.0.0-M2.1"
    implementation("org.deeplearning4j:deeplearning4j-nn:$dl4jVersion")
    implementation("org.deeplearning4j:deeplearning4j-datasets:$dl4jVersion") {
        exclude(group = "org.datavec", module = "datavec-data-image")
    }
    runtimeOnly("org.nd4j:nd4j-native:$dl4jVersion")
    runtimeOnly("org.nd4j:nd4j-native:$dl4jVersion:windows-x86_64")
    runtimeOnly("org.bytedeco:openblas:0.3.19-1.5.7:windows-x86_64")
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
        languageVersion = JavaLanguageVersion.of(23)
    }
}

application {
    mainClass = "org.example.App"
    applicationDefaultJvmArgs = listOf("-Xmx2g", "-Djava.awt.headless=true", "-Dorg.slf4j.simpleLogger.defaultLogLevel=warn")
}

tasks.named<JavaExec>("run") {
    workingDir(rootDir)
}
