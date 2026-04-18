// Convention plugin 片段：演示懒配置和构建特性开关
// 该文件应放在 buildSrc 或独立 convention plugin 模块中

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.application")
                apply("org.jetbrains.kotlin.android")
            }

            extensions.configure<ApplicationExtension>("android") {
                compileSdk = 34

                defaultConfig {
                    minSdk = 26
                    targetSdk = 34
                    versionCode = 1
                    versionName = "1.0"
                }

                buildFeatures {
                    viewBinding = true
                    // 若未使用 BuildConfig，关闭生成以减少编译开销
                    buildConfig = false
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }
        }
    }
}
