rootProject.name = "kotlin-commons"

pluginManagement {
    // A própria biblioteca é verificada com o plugin que ela publica.
    includeBuild("gradle-plugin")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories { mavenCentral() }
}

include("money", "service-starter")
