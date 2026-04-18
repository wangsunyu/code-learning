package com.example.day47

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import io.flutter.embedding.android.FlutterFragment

/**
 * Day 47 示例 3：混合项目中的返回键与路由同步
 * 演示如何在原生 Activity 中嵌入 FlutterFragment 并正确转发返回键
 */
class FlutterHostActivity : AppCompatActivity() {

    private var flutterFragment: FlutterFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 这里假设使用 FrameLayout 作为容器
        // setContentView(R.layout.activity_flutter_host)

        flutterFragment = supportFragmentManager
            .findFragmentByTag("flutter_detail") as? FlutterFragment

        if (flutterFragment == null) {
            flutterFragment = FlutterFragment.createDefault()
            supportFragmentManager
                .beginTransaction()
                .replace(
                    android.R.id.content,
                    flutterFragment!!,
                    "flutter_detail"
                )
                .commit()
        }
    }

    override fun onBackPressed() {
        val consumed = flutterFragment?.onBackPressed() ?: false
        if (consumed) {
            return
        }
        super.onBackPressed()
    }

    override fun onDestroy() {
        super.onDestroy()
        // 如果 Engine 是临时创建的，需要在此释放
        // 如果是从缓存中获取的，通常不在这里销毁
    }
}
