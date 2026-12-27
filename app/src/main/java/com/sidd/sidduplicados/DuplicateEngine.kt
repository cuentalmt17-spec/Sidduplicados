package com.sidd.sidduplicados

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.math.abs

object DuplicateEngine {

    private val videoExts = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "wmv")
    private val imageExts = setOf("jpg", "jpeg", "png", "webp", "bmp")

    suspend fun scanDirectory(
        rootDir: File,
        minSimilarity: Int,
        onProgress: (status: String, scanned: Int) -> Unit
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val allFiles = mutableListOf<File>()
        onProgress("Indexando archivos...", 0)
        collectFiles(rootDir, allFiles)

        val items = mutableListOf<MediaItem>()
        allFiles.forEachIndexed { index, file ->
            if (index % 15 == 0) {
                onProgress("Analizando metadatos (${index}/${allFiles.size})...", index)
            }
            val ext = file.extension.lowercase()
            val isVid = ext in videoExts
            val isImg = ext in imageExts

            var duration = 0L
            var w = 0
            var h = 0
            var dHash = 0L

            if (isVid) {
                runCatching {
                    val mmr = MediaMetadataRetriever()
                    mmr.setDataSource(file.absolutePath)
                    duration = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    if (minSimilarity < 100 && duration > 1000) {
                        val frame = mmr.getFrameAtTime(duration * 500, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        if (frame != null) {
                            dHash = computeDHash(frame)
                            frame.recycle()
                        }
                    }
                    mmr.release()
                }
            } else if (isImg) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    w = bounds.outWidth
                    h = bounds.outHeight
                    if (minSimilarity < 100) {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                        val bmp = BitmapFactory.decodeFile(file.absolutePath, opts)
                        if (bmp != null) {
                            dHash = computeDHash(bmp)
                            bmp.recycle()
                        }
                    }
                }
            }

            items.add(
                MediaItem(
                    file = file,
                    name = file.name,
                    folderPath = file.parent ?: "",
                    folderName = file.parentFile?.name ?: "Raíz",
                    sizeBytes = file.length(),
                    durationMs = duration,
                    width = w,
                    height = h,
                    isVideo = isVid,
                    isImage = isImg,
                    dHash = dHash
                )
            )
        }

        val groups = mutableListOf<DuplicateGroup>()
        val usedPaths = mutableSetOf<String>()

        // 1. EXACTOS 100% (Mismo tamaño exacto + SHA-256)
        onProgress("Verificando hashes SHA-256 (100% exactos)...", items.size)
        val bySize = items.filter { it.sizeBytes > 0 }.groupBy { it.sizeBytes }.filter { it.value.size > 1 }
        bySize.values.forEach { sameSizeList ->
            val hashed = sameSizeList.map { it.copy(hash = sha256(it.file)) }
            hashed.groupBy { it.hash }.filter { it.key.isNotEmpty() && it.value.size > 1 }.forEach { (hash, dupes) ->
                dupes.forEach { usedPaths.add(it.file.absolutePath) }
                val sorted = dupes.sortedByDescending { it.height * it.width }
                groups.add(
                    DuplicateGroup(
                        id = "exact_${hash.take(10)}",
                        similarityPercent = 100,
                        matchType = "Exacto 100% (SHA-256)",
                        items = sorted.mapIndexed { i, m -> m.copy(selected = i > 0) }
                    )
                )
            }
        }

        // 2. SIMILITUD ALTA (95% - 99%) por dHash + duración
        if (minSimilarity < 100) {
            onProgress("Comparando similitud visual (${minSimilarity}%–99%)...", items.size)
            val remaining = items.filter { it.file.absolutePath !in usedPaths && (it.isImage || it.isVideo) && it.dHash != 0L }
            val visited = mutableSetOf<String>()

            for (i in remaining.indices) {
                val a = remaining[i]
                if (a.file.absolutePath in visited) continue
                val cluster = mutableListOf(a)
                var bestSim = 100

                for (j in i + 1 until remaining.size) {
                    val b = remaining[j]
                    if (b.file.absolutePath in visited) continue
                    if (a.isVideo != b.isVideo) continue
                    if (a.isVideo && abs(a.durationMs - b.durationMs) > 2000L) continue

                    val sim = dHashSimilarity(a.dHash, b.dHash)
                    if (sim >= minSimilarity) {
                        cluster.add(b)
                        if (sim < bestSim) bestSim = sim
                        visited.add(b.file.absolutePath)
                    }
                }

                if (cluster.size > 1) {
                    visited.add(a.file.absolutePath)
                    val sorted = cluster.sortedWith(
                        compareByDescending<MediaItem> { it.height * it.width }
                            .thenByDescending { it.sizeBytes }
                    )
                    groups.add(
                        DuplicateGroup(
                            id = "sim_${a.file.name}_${i}",
                            similarityPercent = bestSim.coerceIn(minSimilarity, 99),
                            matchType = "Similitud visual (${bestSim}%)",
                            items = sorted.mapIndexed { idx, m -> m.copy(selected = idx > 0) }
                        )
                    )
                }
            }
        }

        onProgress("Escaneo completado", items.size)
        groups.sortedWith(compareByDescending<DuplicateGroup> { it.similarityPercent }.thenByDescending { it.totalWastedBytes })
    }

    private fun collectFiles(dir: File, out: MutableList<File>) {
        if (!dir.exists() || !dir.isDirectory) return
        val name = dir.name
        if (name.startsWith(".") || name == "Android") return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                collectFiles(child, out)
            } else if (child.isFile && child.length() > 1024) {
                out.add(child)
            }
        }
    }

    private fun sha256(file: File): String {
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(1024 * 64)
                var read = fis.read(buffer)
                while (read != -1) {
                    md.update(buffer, 0, read)
                    read = fis.read(buffer)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }

    private fun computeDHash(bitmap: Bitmap): Long {
        val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val p1 = gray(scaled.getPixel(x, y))
                val p2 = gray(scaled.getPixel(x + 1, y))
                if (p1 > p2) hash = hash or (1L shl bit)
                bit++
            }
        }
        scaled.recycle()
        return hash
    }

    private fun gray(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (r * 30 + g * 59 + b * 11) / 100
    }

    private fun dHashSimilarity(h1: Long, h2: Long): Int {
        val dist = java.lang.Long.bitCount(h1 xor h2)
        return (((64 - dist) / 64.0) * 100.0).toInt()
    }
}
