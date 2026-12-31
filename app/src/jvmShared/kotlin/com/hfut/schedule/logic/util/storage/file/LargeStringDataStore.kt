package com.hfut.schedule.logic.util.storage.file

import com.xah.common.platform.Platform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * 大文本缓存（JSON/XML/HTML）。
 * 跨平台改造：不再依赖 android Context，根目录统一取 [Platform.dataDirPath]。
 */
open class LargeStringDataStore(
    private val dirName: String,
    private val rootDir: File = File(Platform.dataDirPath()),
    private val maxCacheSize: Int = 100
) : FileStorage<String> {

    // LRU 的读取也会调整链表顺序，磁盘与内存的操作需一起串行化。
    private val cacheLock = Mutex()

    private val memoryCache: LinkedHashMap<String, String> = object : LinkedHashMap<String, String>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            // 当缓存条目数超过最大限制时，移除最旧的条目
            return size > maxCacheSize
        }
    }

    private fun getCacheFile(key: String): File {
        // 防止非法文件名
        val safeKey = key.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = File(rootDir, dirName)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$safeKey.cache")
    }

    private fun replaceFile(source: File, target: File) {
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    suspend fun move(oldKey: String, newKey: String): Boolean = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            if (oldKey == newKey) return@withLock true
            try {
                replaceFile(getCacheFile(oldKey), getCacheFile(newKey))
            } catch (_: IOException) {
                return@withLock false
            }
            memoryCache.remove(newKey)
            memoryCache.remove(oldKey)?.let { memoryCache[newKey] = it }
            true
        }
    }

    override suspend fun save(key: String, content: String) = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            val file = getCacheFile(key)
            val tmp = File.createTempFile("cache-", ".tmp", file.parentFile)
            try {
                tmp.writeText(content)
                replaceFile(tmp, file)
                memoryCache[key] = content
            } finally {
                tmp.delete()
            }
        }
    }

    override suspend fun read(key: String): String? = cacheLock.withLock {
        memoryCache[key] ?: withContext(Dispatchers.IO) {
            val file = getCacheFile(key)
            if (file.exists()) {
                val text = file.readText()
                memoryCache[key] = text
                text
            } else {
                null
            }
        }
    }

    override suspend fun delete(key: String): Boolean = withContext(Dispatchers.IO) {
        cacheLock.withLock {
            memoryCache.remove(key)
            val file = getCacheFile(key)
            if (file.exists()) file.delete() else true
        }
    }
}
