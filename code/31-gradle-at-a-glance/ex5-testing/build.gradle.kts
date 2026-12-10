import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    java
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")         // by default Gradle prints only failures
        exceptionFormat = TestExceptionFormat.FULL     // message and stack trace of failures
    }
    // ./gradlew :ex5-testing:test -PbreakTest makes one test fail, for the demo.
    systemProperty("breakTest", providers.gradleProperty("breakTest").isPresent)
}
