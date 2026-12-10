plugins {
    application                     // adds the java plugin, plus `run` and distributions
}

group = "com.example"               // Maven: <groupId>
version = "1.0.0"                   // Maven: <version>

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)   // Maven: <maven.compiler.release>
    }
}

repositories {
    mavenCentral()                  // Maven uses Central by default; Gradle must be told
}

dependencies {
    implementation("com.google.code.gson:gson:2.15.0")                // Maven: compile scope
    testImplementation(platform("org.junit:junit-bom:6.1.3"))         // Maven: BOM import
    testImplementation("org.junit.jupiter:junit-jupiter")             // Maven: test scope
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")     // Surefire brings its own
}

application {
    mainClass = "com.example.buildtools.BuildToolsApp"
}

tasks.test {
    useJUnitPlatform()              // run tests with JUnit Platform (Jupiter)
}
