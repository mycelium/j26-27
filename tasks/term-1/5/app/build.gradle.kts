plugins {
    application
}

repositories {
    mavenCentral()
}

val corenlpVersion = "4.5.10"

dependencies {
    implementation(libs.guava)

    // Stanford CoreNLP + its English models (the "models" classifier jar is required for parse/sentiment)
    implementation("edu.stanford.nlp:stanford-corenlp:$corenlpVersion")
    implementation("edu.stanford.nlp:stanford-corenlp:$corenlpVersion:models")

    // CSV parsing (reviews contain commas, quotes and line breaks)
    implementation("org.apache.commons:commons-csv:1.12.0")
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
        // Matches the JDK 11 installed locally (CoreNLP 4.5.x needs Java 8+)
        languageVersion = JavaLanguageVersion.of(11)
    }
}

application {
    mainClass = "org.example.App"
    // The parser + sentiment models need quite some memory
    applicationDefaultJvmArgs = listOf("-Xmx4g", "-Dfile.encoding=UTF-8")
}
