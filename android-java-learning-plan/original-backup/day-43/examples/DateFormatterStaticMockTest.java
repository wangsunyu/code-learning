package com.example.day43;

import android.text.format.DateFormat;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;

/**
 * Mockito Inline 静态 Mock 示例。
 *
 * 场景：DateFormatter 内部调用了 Android SDK 的 DateFormat.format 静态方法。
 * 在 JVM 单元测试中，我们使用 mockStatic 对该静态方法进行 stub，无需引入 Robolectric。
 *
 * 重要限制：
 * 1. mockStatic 只能在标准 JVM 测试（test 源集）中运行，无法在 androidTest（ART）中运行。
 * 2. 必须使用 try-with-resources 确保 MockedStatic 在测试结束后关闭，防止跨测试污染。
 */
class DateFormatterStaticMockTest {

    @Test
    void formatToday_returnsStubbedValue() {
        try (MockedStatic<DateFormat> mocked = Mockito.mockStatic(DateFormat.class)) {
            mocked.when(() -> DateFormat.format("yyyy-MM-dd", anyLong()))
                  .thenReturn("2024-06-01");

            String result = DateFormatter.formatToday();

            assertEquals("2024-06-01", result);
        }
    }

    /**
     * 示例 DateFormatter 被测类（假设存在于主源码中）。
     */
    static class DateFormatter {
        static String formatToday() {
            return DateFormat.format("yyyy-MM-dd", System.currentTimeMillis()).toString();
        }
    }
}
