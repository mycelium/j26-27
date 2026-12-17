plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.corenlp)
    runtimeOnly("edu.stanford.nlp:stanford-corenlp:${libs.versions.corenlp.get()}:models")
    implementation(libs.csv)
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
    applicationDefaultJvmArgs = listOf("-Xmx3g")
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}

tasks.test {
    maxHeapSize = "2g"
}
