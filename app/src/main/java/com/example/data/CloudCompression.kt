package com.example.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class CompressedSnapshotStats(
    val gzipBase64: String,
    val rawBytes: Int,
    val compressedBytes: Int,
    val savedPercent: Int
)

object CloudCompression {
    fun compressUtf8ToGzipBase64(rawText: String): CompressedSnapshotStats {
        val rawBytes = rawText.toByteArray(Charsets.UTF_8)
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { gzip ->
            gzip.write(rawBytes)
        }
        val gzBytes = bos.toByteArray()
        val encoded = Base64.getEncoder().encodeToString(gzBytes)
        val rawLen = rawBytes.size.coerceAtLeast(1)
        val saved = (((rawLen - encoded.length).toDouble() / rawLen.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 99)
        return CompressedSnapshotStats(
            gzipBase64 = encoded,
            rawBytes = rawBytes.size,
            compressedBytes = encoded.length,
            savedPercent = saved
        )
    }

    fun decompressGzipBase64(gzipBase64: String): String {
        val decoded = Base64.getDecoder().decode(gzipBase64)
        GZIPInputStream(ByteArrayInputStream(decoded)).use { gzip ->
            return gzip.readBytes().toString(Charsets.UTF_8)
        }
    }
}
