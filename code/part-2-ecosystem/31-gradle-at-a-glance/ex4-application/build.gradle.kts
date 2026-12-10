plugins {
    application        // run, installDist, distZip, distTar, startScripts
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation("org.apache.commons:commons-lang3:3.22.0")
}

application {
    mainClass = "com.example.application.Greeter"
    applicationName = "greeter"                       // name of the start script
    applicationDefaultJvmArgs = listOf("-Dgreeting=Hi")
}
