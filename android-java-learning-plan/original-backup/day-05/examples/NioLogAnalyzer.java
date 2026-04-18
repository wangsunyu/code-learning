package com.example.day05;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;

/**
 * 使用 FileChannel + MappedByteBuffer 实现大日志文件的分片读取与关键字统计。
 * 适用于 Android 上的大文件低内存占用场景。
 */
public final class NioLogAnalyzer {

    public static int countErrors(File file) throws IOException {
        int count = 0;
        try (RandomAccessFile raf = new RandomAccessFile(file, "r");
             FileChannel channel = raf.getChannel()) {
            long size = channel.size();
            long position = 0;
            byte[] needle = "ERROR".getBytes(StandardCharsets.UTF_8);
            while (position < size) {
                long remaining = size - position;
                long mapSize = Math.min(remaining, 1024L * 1024L); // 每片 1MB
                MappedByteBuffer buffer = channel.map(FileChannel.MapMode.READ_ONLY, position, mapSize);
                count += countOccurrences(buffer, needle);
                position += mapSize;
            }
        }
        return count;
    }

    private static int countOccurrences(MappedByteBuffer buffer, byte[] needle) {
        int count = 0;
        outer:
        for (int i = 0; i <= buffer.limit() - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (buffer.get(i + j) != needle[j]) {
                    continue outer;
                }
            }
            count++;
        }
        return count;
    }
}
