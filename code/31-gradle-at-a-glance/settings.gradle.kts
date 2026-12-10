// The exercises form one multi-project build that shares this folder's wrapper.
// maven-version/ and gradle-version/ are not listed: they are separate builds.
rootProject.name = "gradle-exercises"

include("ex1-tasks", "ex2-incremental", "ex3-configurations",
        "ex4-application", "ex5-testing", "ex6-groovy-dsl")

// One place to say where every project gets its dependencies from.
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
