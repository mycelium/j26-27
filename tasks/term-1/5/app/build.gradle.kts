plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("edu.stanford.nlp:stanford-corenlp:4.5.8")
    implementation("edu.stanford.nlp:stanford-corenlp:4.5.8:models")
    implementation("org.apache.commons:commons-csv:1.12.0")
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
    applicationDefaultJvmArgs = listOf("-Xmx4g")
}