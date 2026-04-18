package com.example.day46

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.LintFix
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import org.jetbrains.uast.UCallExpression

/**
 * 自定义 Lint 规则：禁止直接使用 android.util.Log，推荐使用 Timber。
 *
 * 设计要点：
 * 1. 通过 UAST 的 UCallExpression 匹配方法调用，同时支持 Java 和 Kotlin。
 * 2. 提供 LintFix，可在 Android Studio 中一键替换为 Timber 调用。
 * 3. Issue 元数据定义了规则的 ID、严重级别、分类和说明。
 */
class DirectLogUsageDetector : Detector(), Detector.UastScanner {

  override fun getApplicableUastTypes() = listOf(UCallExpression::class.java)

  override fun createUastHandler(context: JavaContext): UElementHandler {
    return object : UElementHandler() {
      override fun visitCallExpression(node: UCallExpression) {
        val method = node.resolve() ?: return
        val containingClass = method.containingClass?.qualifiedName ?: return
        if (containingClass != "android.util.Log") return

        val msg = node.valueArguments.getOrNull(1)?.asSourceString() ?: ""
        val fix = LintFix.create()
          .replace()
          .text(node.asSourceString())
          .with("Timber.${node.methodName}(\"$msg\")")
          .build()

        context.report(
          ISSUE,
          node,
          context.getLocation(node),
          "禁止直接使用 android.util.Log，请使用 Timber。",
          fix
        )
      }
    }
  }

  companion object {
    val ISSUE = Issue.create(
      id = "DirectLogUsage",
      briefDescription = "直接使用 android.util.Log",
      explanation = """
        统一使用 Timber 管理日志输出，便于在 release 构建中全局关闭日志，
        同时避免 TAG 硬编码和日志级别管理混乱。
      """.trimIndent(),
      category = Category.CORRECTNESS,
      priority = 5,
      severity = Severity.WARNING,
      implementation = Implementation(
        DirectLogUsageDetector::class.java,
        Scope.JAVA_FILE_SCOPE
      )
    )
  }
}
