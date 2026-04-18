import java.io.ByteArrayOutputStream

/**
 * Gradle 版本注入脚本（Kotlin DSL）。
 *
 * 设计目标：
 * 1. versionCode 从 CI_RUN_NUMBER 读取，本地构建时回退到 1。
 * 2. versionName 从 Git 标签/提交读取，Git 不可用时回退到 0.0.0-local。
 * 3. 将 GIT_SHA 和 CI_RUN 注入 BuildConfig，确保任何 APK/AAB 都可追溯到源代码和构建记录。
 */

val ciRunNumber = System.getenv("CI_RUN_NUMBER")?.toIntOrNull()
val versionCode = ciRunNumber ?: 1

val versionName = try {
    val stdout = ByteArrayOutputStream()
    exec {
        commandLine("git", "describe", "--tags", "--always")
        standardOutput = stdout
    }
    stdout.toString().trim()
} catch (_: Exception) {
    "0.0.0-local"
}

fun gitSha(): String {
    return try {
        val stdout = ByteArrayOutputStream()
        exec {
            commandLine("git", "rev-parse", "HEAD")
            standardOutput = stdout
        }
        stdout.toString().trim()
    } catch (_: Exception) {
        "unknown"
    }
}

android {
    defaultConfig {
        this.versionCode = versionCode
        this.versionName = versionName

        // 注入可追溯元数据
        buildConfigField("String", "GIT_SHA", "\"${gitSha()}\"")
        buildConfigField("String", "CI_RUN", "\"${System.getenv("CI_RUN_NUMBER") ?: "local"}\"")
    }
}
