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
        maven("https://jitpack.io") {
            content {
                includeGroup("com.github.teamnewpipe")
                includeGroup("com.github.TeamNewPipe")
            }
        }
    }
}

rootProject.name = "muzik"

include(":app")

includeBuild("kit") {
    dependencySubstitution {
        substitute(module("app.kit:theme")).using(project(":theme"))
        substitute(module("app.kit:ui")).using(project(":ui"))
        substitute(module("app.kit:update")).using(project(":update"))
    }
}
