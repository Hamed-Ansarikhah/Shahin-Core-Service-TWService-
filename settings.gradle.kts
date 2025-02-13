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

//pluginManagement {
//    repositories {
//        maven{
//            url = uri("http://192.168.190.120:8081/repository/android/")
//            isAllowInsecureProtocol = true
//
//        }
//    }
//}
//dependencyResolutionManagement {
//    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
//    repositories {
//        maven{
//            url = uri("http://192.168.190.120:8081/repository/android/")
//            isAllowInsecureProtocol = true
//        }
//    }
//}

rootProject.name = "TWServiceLowerAPI2"
include(":app")
 