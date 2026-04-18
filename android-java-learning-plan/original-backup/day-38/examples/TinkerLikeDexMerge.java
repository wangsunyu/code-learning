package com.example.day38;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 演示 Tinker 风格的 DEX 合并思路：
 * 将补丁 DEX 中的类文件与原 APK 的 classes.dex 合并为一个新的 classes.dex，
 * 然后替换应用 ClassLoader 中的 dexElements。
 *
 * 注意：本示例仅用于教学演示，真实的 DEX 合并需要使用 dx/d8 工具处理字节码和索引。
 */
public class TinkerLikeDexMerge {

    /**
     * 将 patchDex 中的内容合并到 baseDex 中，输出到 outputDex。
     * 教学简化版：仅做 ZIP 级别的文件合并，未处理 DEX 索引。
     */
    public static void mergeDex(File baseDex, File patchDex, File outputDex) throws Exception {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outputDex))) {
            // 先写入 baseDex 的内容
            copyZipEntries(baseDex, zos);
            // 再写入 patchDex 的内容（同名文件覆盖 baseDex）
            copyZipEntries(patchDex, zos);
        }
    }

    private static void copyZipEntries(File input, ZipOutputStream zos) throws Exception {
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(input))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                zos.putNextEntry(new ZipEntry(entry.getName()));
                byte[] buffer = new byte[4096];
                int len;
                while ((len = zis.read(buffer)) > 0) {
                    zos.write(buffer, 0, len);
                }
                zos.closeEntry();
            }
        }
    }
}
