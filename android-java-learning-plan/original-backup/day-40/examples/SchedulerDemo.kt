package com.example.day40

import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers

/**
 * 演示 subscribeOn 与 observeOn 的线程切换效果。
 * 输出各操作符执行时的线程名称，验证第一个 subscribeOn 生效、
 * observeOn 切换下游线程的原理。
 */
fun main() {
    Observable.just("A")
        .map {
            println("[map1] ${Thread.currentThread().name}: $it")
            it + "1"
        }
        .subscribeOn(Schedulers.io())
        .observeOn(Schedulers.computation())
        .map {
            println("[map2] ${Thread.currentThread().name}: $it")
            it + "2"
        }
        .observeOn(Schedulers.single())
        .subscribe {
            println("[subscribe] ${Thread.currentThread().name}: $it")
        }

    Thread.sleep(500)
}
