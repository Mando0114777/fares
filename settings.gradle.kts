pluginManagement {
    repositories {
        maven { url = uri("file:///home/hatch/workspace/.apktools/local-maven") }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("file:///home/hatch/workspace/.apktools/local-maven") }
    }
}
rootProject.name = "ZadAlMumin"
include(":app")
