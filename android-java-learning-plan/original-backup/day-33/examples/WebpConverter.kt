package com.example.day33

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

/**
 * WebP 批量转换工具示例。
 * 演示如何将 assets 中的 PNG 图片批量转换为 WebP（有损/无损），
 * 并对比转换前后的文件大小。
 */
object WebpConverter {

    /**
     * 将输入的 PNG 文件转换为 WebP 并写入输出目录。
     *
     * @param inputFile  原始 PNG 文件
     * @param outputDir  输出目录
     * @param quality    有损压缩质量（0-100），传 null 表示无损
     * @return 转换后的 WebP 文件
     */
    fun convertPngToWebp(
        inputFile: File,
        outputDir: File,
        quality: Int? = 85
    ): File {
        val bitmap = BitmapFactory.decodeFile(inputFile.absolutePath)
        val outFile = File(outputDir, inputFile.nameWithoutExtension + ".webp")
        FileOutputStream(outFile).use { fos ->
            if (quality != null) {
                bitmap.compress(Bitmap.CompressFormat.WEBP, quality, fos)
            } else {
                // API 30+ 支持 WEBP_LOSSLESS
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, fos)
                } else {
                    bitmap.compress(Bitmap.CompressFormat.WEBP, 100, fos)
                }
            }
        }
        return outFile
    }

    /**
     * 批量转换目录下所有 PNG 文件，并打印体积对比报告。
     */
    fun batchConvertAndReport(inputDir: File, outputDir: File, quality: Int? = 85) {
        if (!outputDir.exists()) outputDir.mkdirs()
        val pngFiles = inputDir.listFiles { _, name -> name.endsWith(".png", ignoreCase = true) } ?: return

        var totalOriginal = 0L
        var totalConverted = 0L

        pngFiles.forEach { png ->
            val webp = convertPngToWebp(png, outputDir, quality)
            totalOriginal += png.length()
            totalConverted += webp.length()
            println("[${png.name}] ${png.length()} bytes → ${webp.length()} bytes")
        }

        val saved = totalOriginal - totalConverted
        val ratio = if (totalOriginal > 0) (saved * 100 / totalOriginal) else 0
        println("总计：原始 $totalOriginal bytes，转换后 $totalConverted bytes，节省 $ratio%")
    }
}
