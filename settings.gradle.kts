pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven {
            name = "artifactory"
            url = uri("https://artifactory-use-prod.cicd.spglobal.com/artifactory/Maven-virtual")
            credentials(PasswordCredentials::class)
        }
        maven {
            name = "artifactoryPlugins"
            url = uri("https://artifactory-use-prod.cicd.spglobal.com/artifactory/plugins-release")
            credentials {
                username = providers.gradleProperty("artifactoryUsername").orNull
                password = providers.gradleProperty("artifactoryPassword").orNull
            }
        }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven {
            name = "artifactory"
            url = uri("https://artifactory-use-prod.cicd.spglobal.com/artifactory/Maven-virtual")
            credentials(PasswordCredentials::class)
        }
        maven {
            name = "artifactoryPlugins"
            url = uri("https://artifactory-use-prod.cicd.spglobal.com/artifactory/plugins-release")
            credentials {
                username = providers.gradleProperty("artifactoryUsername").orNull
                password = providers.gradleProperty("artifactoryPassword").orNull
            }
        }
    }
}

rootProject.name = "DualCalculator"
include(":app")
