pluginManagement {
    repositories {
        // 阿里云镜像只给国内本地开发用：GitHub Actions 等 CI 环境访问该镜像是不稳定 / 502，直接走官方仓库
        if (System.getenv("CI").isNullOrBlank() && System.getenv("GITHUB_ACTIONS").isNullOrBlank()) {
            maven("https://maven.aliyun.com/repository/gradle-plugin")
        }
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (System.getenv("CI").isNullOrBlank() && System.getenv("GITHUB_ACTIONS").isNullOrBlank()) {
            maven("https://maven.aliyun.com/repository/public")
            maven("https://maven.aliyun.com/repository/google")
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "TabletMusicPlayer"
include(":app")
