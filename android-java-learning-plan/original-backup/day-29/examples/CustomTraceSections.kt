package com.example.day29

import android.os.Trace

/**
 * 演示：在关键代码路径中插入自定义 Systrace / CPU Profiler 区间
 */

object CustomTraceSections {

    inline fun <T> traceSection(label: String, block: () -> T): T {
        Trace.beginSection(label)
        return try {
            block()
        } finally {
            Trace.endSection()
        }
    }

    fun performHeavyOperation() {
        traceSection("HeavyOperation") {
            Thread.sleep(150)
        }
    }
}
