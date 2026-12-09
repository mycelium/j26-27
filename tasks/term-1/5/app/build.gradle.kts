plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    val coreNlp = "edu.stanford.nlp:stanford-corenlp:4.5.8"
    implementation(coreNlp)
    runtimeOnly("$coreNlp:models")
    runtimeOnly("org.slf4j:slf4j-simple:1.7.36")
    implementation("org.apache.commons:commons-csv:1.10.0")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}

testing {
    suites {
        named<JvmTestSuite>("test") {
            useJUnitJupiter("5.12.1")
            targets.all {
                testTask.configure {
                    maxHeapSize = "2g"
                }
            }
        }
    }
}

application {
    applicationName = "sentiments"
    mainClass = "org.example.SentimentAnalysis"
    applicationDefaultJvmArgs = listOf("-Xmx3g", "-Dorg.slf4j.simpleLogger.defaultLogLevel=warn")
}

tasks.named<JavaExec>("run") {
    workingDir(rootDir)
}
