package com.example.day01;

import java.util.stream.IntStream;

/**
 * 演示 Stream 与手写 for 循环的对比。
 * 可在 Android Benchmark 库或桌面 JMH 中运行。
 */
public final class StreamBenchmark {

    public static long streamSum(int n) {
        return IntStream.range(0, n)
                .map(i -> i * 2)
                .sum();
    }

    public static long loopSum(int n) {
        long sum = 0;
        for (int i = 0; i < n; i++) {
            sum += i * 2;
        }
        return sum;
    }

    /** 简单自测入口，非正式基准 */
    public static void runSimpleCheck() {
        int[] sizes = {10, 1000, 100_000};
        for (int n : sizes) {
            long t1 = System.nanoTime();
            long r1 = streamSum(n);
            long t2 = System.nanoTime();
            long r2 = loopSum(n);
            long t3 = System.nanoTime();
            System.out.printf("n=%d stream=%d ns loop=%d ns equal=%b%n",
                    n, (t2 - t1), (t3 - t2), r1 == r2);
        }
    }
}
