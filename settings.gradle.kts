pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Sarathi"

include(
    ":app",
    ":core-agent",
    ":core-common",
    ":core-data",
    ":core-designsystem",
    ":core-model",
    ":core-network",
    ":feature-avatar",
    ":feature-chat",
    ":feature-live",
    ":feature-memory",
    ":feature-onboarding",
    ":feature-overlay",
    ":feature-settings",
    ":service-accessibility",
    ":service-capture",
    ":service-live",
    ":service-scheduler",
)
