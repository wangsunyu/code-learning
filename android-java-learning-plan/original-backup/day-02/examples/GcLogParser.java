package com.example.day02;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 演示如何解析 ART GC 日志并提取关键指标。
 * 输入示例：
 * I art     : Concurrent partial GC freed 1042KB, 35% free, 12MB/18MB, paused 1.234ms total 45.678ms
 */
public final class GcLogParser {

    private static final Pattern PATTERN = Pattern.compile(
            "Concurrent partial GC freed ([^,]+), ([^,]+) free, ([^/]+)/([^,]+), paused ([^ ]+) total ([^ ]+)"
    );

    public static void parse(String logLine) {
        Matcher m = PATTERN.matcher(logLine);
        if (m.find()) {
            String freed = m.group(1);
            String freePercent = m.group(2);
            String used = m.group(3);
            String total = m.group(4);
            String paused = m.group(5);
            String totalTime = m.group(6);

            System.out.println("GC 释放: " + freed);
            System.out.println("空闲比例: " + freePercent);
            System.out.println("已用/总堆: " + used + " / " + total);
            System.out.println("暂停时间: " + paused);
            System.out.println("总耗时: " + totalTime);

            double pauseMs = Double.parseDouble(paused.replace("ms", ""));
            if (pauseMs > 16.0) {
                System.out.println("警告：暂停时间超过 16ms，可能导致掉帧！");
            }
        } else {
            System.out.println("无法解析日志行");
        }
    }

    public static void main(String[] args) {
        String sample = "I art     : Concurrent partial GC freed 1042KB, 35% free, 12MB/18MB, paused 1.234ms total 45.678ms";
        parse(sample);
    }
}
