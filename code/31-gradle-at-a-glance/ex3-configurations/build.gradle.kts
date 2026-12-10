plugins {
    application
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation("org.apache.commons:commons-lang3:3.22.0")   // compile + run (Maven: compile)
    implementation("org.slf4j:slf4j-api:2.0.20")                 // compile + run (Maven: compile)
    runtimeOnly("org.slf4j:slf4j-simple:2.0.20")                 // run only     (Maven: runtime)
    compileOnly("org.jspecify:jspecify:1.0.0")                   // compile only (Maven: provided)
}

application {
    mainClass = "com.example.configurations.ConfigurationsApp"
}
