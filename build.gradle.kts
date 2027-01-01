import java.util.Properties

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
}

// ---------------------------------------------------------------------------
// 版本号管理：version.properties 是唯一来源
// 本地手动递增：./gradlew bumpVersion -PbumpPart=patch|minor|major
// GitHub Actions 在 master 分支自动调用同一任务后打包发布
// ---------------------------------------------------------------------------
val versionFile = layout.projectDirectory.file("version.properties")

fun loadVersionProps(): Properties = Properties().apply {
    versionFile.asFile.inputStream().use { load(it) }
}

tasks.register("printVersion") {
    group = "versioning"
    description = "打印当前 version.properties 中的版本名与版本号"
    doLast {
        val props = loadVersionProps()
        println("${props.getProperty("VERSION_NAME")} (versionCode ${props.getProperty("VERSION_CODE")})")
    }
}

tasks.register("bumpVersion") {
    group = "versioning"
    description = "递增 version.properties 中的版本号，例如 ./gradlew bumpVersion -PbumpPart=minor（默认 patch）"
    val bumpPart = providers.gradleProperty("bumpPart").orElse("patch")
    doLast {
        val part = bumpPart.get().trim().lowercase()
        require(part in listOf("patch", "minor", "major")) {
            "不支持的 bumpPart=$part，可选值：patch、minor、major"
        }

        val props = loadVersionProps()
        val currentName = props.getProperty("VERSION_NAME")
            ?: error("version.properties 缺少 VERSION_NAME")
        val currentCode = props.getProperty("VERSION_CODE")?.toIntOrNull()
            ?: error("version.properties 缺少有效的 VERSION_CODE")

        val parts = currentName.split(".").map {
            it.toIntOrNull() ?: error("VERSION_NAME 格式应为 MAJOR.MINOR.PATCH，当前为 $currentName")
        }
        require(parts.size == 3) { "VERSION_NAME 格式应为 MAJOR.MINOR.PATCH，当前为 $currentName" }

        val nextParts = when (part) {
            "major" -> listOf(parts[0] + 1, 0, 0)
            "minor" -> listOf(parts[0], parts[1] + 1, 0)
            else -> listOf(parts[0], parts[1], parts[2] + 1)
        }
        val newName = nextParts.joinToString(".")
        val newCode = currentCode + 1

        versionFile.asFile.writeText(
            buildString {
                appendLine("# 应用版本号唯一来源：本地构建与 GitHub Actions 共用")
                appendLine("# 遵循 Android 官方版本规范：VERSION_CODE 为正整数且每次发版必须递增（用于安装包升级判断）")
                appendLine("# VERSION_NAME 为展示给用户的版本名，采用语义化版本 MAJOR.MINOR.PATCH（当前 0.0.1）")
                appendLine("VERSION_NAME=$newName")
                appendLine("VERSION_CODE=$newCode")
            }
        )
        println("版本号已更新：$currentName ($currentCode) -> $newName ($newCode)")
    }
}
