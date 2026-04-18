package com.example.day30

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import leakcanary.DetectLeaksAfterTestSuccess
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 演示：LeakCanary Instrumentation 集成，测试结束后自动检测内存泄漏
 */
@RunWith(AndroidJUnit4::class)
class LeakCanaryInstrumentationTest {

    @get:Rule
    val rule = DetectLeaksAfterTestSuccess()

    @Test
    fun activityFinishesWithoutLeak() {
        ActivityScenario.launch(ExampleActivity::class.java).use { scenario ->
            scenario.onActivity { it.finish() }
        }
        // DetectLeaksAfterTestSuccess 会在此处触发堆转储和分析
    }
}

class ExampleActivity : androidx.appcompat.app.AppCompatActivity()
