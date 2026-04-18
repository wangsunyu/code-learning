import org.sonarqube.gradle.SonarQubeTask

// SonarQube Gradle 配置示例，适用于 Android 应用模块。
// 在 app/build.gradle.kts 中通过 apply(from = "sonar.gradle.kts") 引入。

sonarqube {
  properties {
    property("sonar.projectKey", System.getenv("SONAR_PROJECT_KEY") ?: "com.example.news")
    property("sonar.host.url", System.getenv("SONAR_HOST_URL") ?: "http://localhost:9000")
    property("sonar.token", System.getenv("SONAR_TOKEN") ?: "")

    // 源码与测试源码路径
    property("sonar.sources", "src/main/java,src/main/res")
    property("sonar.tests", "src/test/java,src/androidTest/java")

    // 编译后的字节码路径，SonarQube 需要它进行高级分析
    property("sonar.java.binaries", "build/intermediates/javac/debug/classes")

    // Android Lint 报告导入
    property("sonar.android.lint.report", "build/reports/lint-results-debug.xml")

    // JaCoCo 覆盖率报告导入
    property(
      "sonar.coverage.jacoco.xmlReportPaths",
      "build/reports/jacoco/jacocoDebugReport/jacocoDebugReport.xml"
    )
  }
}

// 确保 SonarQube 分析前，Lint 和覆盖率报告已生成
tasks.withType<SonarQubeTask>().configureEach {
  dependsOn("lintDebug", "jacocoDebugReport")
}
