package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.GZIPInputStream

object FullSourceExporter {
    const val FULL_SOURCE_ASSET_GZ = "nexora_full_source.md.gz"
    private const val EXPORT_SUBDIR = "exports"
    private const val BUFFER_SIZE = 16 * 1024

    fun decompressGzipStreamTo(inputStream: InputStream, outputStream: OutputStream): Long {
        var totalBytes = 0L
        GZIPInputStream(inputStream).use { gzip ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = gzip.read(buffer)
                if (read <= 0) break
                outputStream.write(buffer, 0, read)
                totalBytes += read
            }
            outputStream.flush()
        }
        return totalBytes
    }

    fun decompressGzipBytes(compressed: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        ByteArrayInputStream(compressed).use { input ->
            decompressGzipStreamTo(input, out)
        }
        return out.toByteArray()
    }

    fun writeFullSourceToOutputStream(context: Context, outputStream: OutputStream): Result<Long> = runCatching {
        context.assets.open(FULL_SOURCE_ASSET_GZ).use { assetStream ->
            decompressGzipStreamTo(assetStream, outputStream)
        }
    }

    fun exportFullSourceToCacheFile(context: Context, fileName: String): Result<File> = runCatching {
        val exportDir = File(context.cacheDir, EXPORT_SUBDIR).apply { mkdirs() }
        val targetFile = File(exportDir, fileName)
        targetFile.outputStream().use { out ->
            context.assets.open(FULL_SOURCE_ASSET_GZ).use { assetStream ->
                decompressGzipStreamTo(assetStream, out)
            }
        }
        targetFile
    }

    fun buildShareFullSourceIntent(context: Context, fileName: String): Result<Intent> = runCatching {
        val file = exportFullSourceToCacheFile(context, fileName).getOrThrow()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_SUBJECT, "NEXORA LIFE OS 2.0 — Complete Source Code (.md)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Attached is the complete verbatim source code archive for NEXORA LIFE OS 2.0."
            )
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun formatReadableBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
