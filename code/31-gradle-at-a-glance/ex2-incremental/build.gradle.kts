plugins {
    java
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// A task with a declared input (a property) and a declared output (a file).
// Gradle skips it as UP-TO-DATE when neither has changed since the last run.
tasks.register("writeMessage") {
    val message = providers.gradleProperty("message").orElse("hello")   // -Pmessage=...
    val target = layout.buildDirectory.file("message.txt")
    inputs.property("message", message)
    outputs.file(target)
    doLast {
        val file = target.get().asFile
        file.writeText(message.get().uppercase())
        println("wrote ${file.name}: ${file.readText()}")
    }
}
