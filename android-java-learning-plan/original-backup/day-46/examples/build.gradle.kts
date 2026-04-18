plugins {
  `java-library`
  kotlin("jvm") version "1.9.20"
}

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
  // Lint API 是 compile-only，因为 AGP 在运行 Lint 时会在 classpath 上提供它们
  compileOnly("com.android.tools.lint:lint-api:31.2.0")
  compileOnly("com.android.tools.lint:lint-checks:31.2.0")

  // 测试依赖：lint-tests 用于编写自定义规则的单元测试
  testImplementation("com.android.tools.lint:lint:31.2.0")
  testImplementation("com.android.tools.lint:lint-tests:31.2.0")
  testImplementation("junit:junit:4.13.2")
}
