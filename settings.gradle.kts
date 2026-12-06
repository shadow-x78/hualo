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

rootProject.name = "Hualo"

include(":cleanroom-core")
include(":cleanroom-fcm")
include(":store-stub")
include(":relay-sender")
include(":relay-protocol")
include(":relay-tls")
include(":notification-shell")
include(":secure-prefs")
include(":security-probe-app")
include(":core-contracts")
include(":gmscore-fcm")
include(":transport-fcm")
include(":transport-hms")
include(":control-app")
include(":fcm-test-app")
include(":test-app")
