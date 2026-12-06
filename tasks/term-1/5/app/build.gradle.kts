plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("edu.stanford.nlp:stanford-corenlp:4.6.0")
    runtimeOnly("edu.stanford.nlp:stanford-corenlp:4.6.0:models")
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
    maxHeapSize = "8g"
}
