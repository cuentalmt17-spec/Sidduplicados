package com.sidd.sidduplicados

import java.io.File

data class MediaItem(
    val file: File,
    val name: String,
    val folderPath: String,
    val folderName: String,
    val sizeBytes: Long,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val isVideo: Boolean = false,
    val isImage: Boolean = false,
    val hash: String = "",
    val dHash: Long = 0L,
    val selected: Boolean = false
) {
    val sizeFormatted: String
        get() = when {
            sizeBytes >= 1_073_741_824L -> "%.2f GB".format(sizeBytes / 1_073_741_824.0)
            sizeBytes >= 1_048_576L -> "%.2f MB".format(sizeBytes / 1_048_576.0)
            sizeBytes >= 1024L -> "%.1f KB".format(sizeBytes / 1024.0)
            else -> "$sizeBytes B"
        }

    val qualityLabel: String
        get() = when {
            height >= 2160 || width >= 3840 -> "4K"
            height >= 1080 || width >= 1920 -> "1080p"
            height >= 720 || width >= 1280 -> "720p"
            height > 0 -> "${height}p"
            else -> if (isVideo) "Video" else if (isImage) "Imagen" else "Archivo"
        }

    val durationFormatted: String
        get() {
            if (durationMs <= 0) return "--:--"
            val totalSec = durationMs / 1000
            val m = totalSec / 60
            val s = totalSec % 60
            return "%02d:%02d".format(m, s)
        }
}

data class DuplicateGroup(
    val id: String,
    val similarityPercent: Int, // 95 a 100
    val matchType: String,      // "Exacto 100%", "Visual / Calidad", etc.
    val items: List<MediaItem>
) {
    val totalWastedBytes: Long
        get() = if (items.size > 1) items.drop(1).sumOf { it.sizeBytes } else 0L
}

data class FolderSummary(
    val folderPath: String,
    val folderName: String,
    val duplicateCount: Int,
    val reclaimableBytes: Long
)
