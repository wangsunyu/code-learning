package com.example.day35

import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 启动器框架示例：对无依赖的初始化任务进行异步并行执行，
 * 对有依赖的任务按拓扑顺序串行执行。
 */
class TaskDispatcher {

    private val tasks = mutableListOf<Task>()

    fun addTask(task: Task): TaskDispatcher {
        tasks.add(task)
        return this
    }

    fun start() {
        val sorted = topologicalSort()
        val groups = sorted.groupBy { it.priority }
        val sortedPriorities = groups.keys.sorted()

        for (priority in sortedPriorities) {
            val groupTasks = groups[priority] ?: continue
            if (groupTasks.size == 1 && groupTasks[0].runOnMainThread) {
                groupTasks[0].execute()
            } else {
                val latch = CountDownLatch(groupTasks.size)
                groupTasks.forEach { task ->
                    val executor = if (task.runOnMainThread) Dispatchers.Main else Dispatchers.IO
                    CoroutineScope(executor).launch {
                        task.execute()
                        latch.countDown()
                    }
                }
                latch.await(5, TimeUnit.SECONDS)
            }
        }
    }

    private fun topologicalSort(): List<Task> {
        // 简化实现：按 priority 排序，实际项目中应构建 DAG 图
        return tasks.sortedBy { it.priority }
    }

    abstract class Task(
        val name: String,
        val priority: Int = 0,
        val runOnMainThread: Boolean = false
    ) {
        abstract fun execute()
    }
}
