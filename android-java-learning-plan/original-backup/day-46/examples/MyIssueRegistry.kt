package com.example.day46

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.detector.api.CURRENT_API

/**
 * IssueRegistry：将自定义 Lint 规则注册到 Lint 运行器中。
 *
 * 重要：该 Registry 必须通过 Java SPI 机制注册，
 * 即在 resources/META-INF/services/com.android.tools.lint.client.api.IssueRegistry
 * 文件中写入 com.example.day46.MyIssueRegistry。
 * 否则 AGP 无法发现这些规则，自定义 Lint 将静默失效。
 */
class MyIssueRegistry : IssueRegistry() {
  override val issues = listOf(DirectLogUsageDetector.ISSUE)
  override val api: Int = CURRENT_API
}
