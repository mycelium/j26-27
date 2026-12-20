plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.corenlp)
    implementation(libs.commons.csv)
    runtimeOnly(libs.slf4j.nop)

    val localModels = rootProject.file("sentiment-models.jar")
    if (localModels.isFile) {
        runtimeOnly(files(localModels))
    } else {
        runtimeOnly(variantOf(libs.corenlp) { classifier("models") })
    }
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
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}
