package com.example.day32

import android.os.Bundle
import android.window.SplashScreen
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 演示：Android 12+ 系统 SplashScreen API 的正确使用
 */
class SplashScreenActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = SplashScreen.installSplashScreen(this)
        super.onCreate(savedInstanceState)

        val isReady = AtomicBoolean(false)
        splashScreen.setKeepOnScreenCondition { !isReady.get() }

        // 模拟异步初始化完成后关闭启动画面
        StartupOptimizer().apply {
            addTask(object : StartupOptimizer.Task("main_router", emptyList(), false) {
                override fun run() {
                    Thread.sleep(400)
                }
            })
            start()
            isReady.set(true)
        }

        setContentView(R.layout.activity_main)
    }
}
