package com.cimizh.ime

import android.content.Context

/** 一个候选词 */
data class Candidate(val word: String, val freq: Int)

/**
 * 字库：从 assets/ime_dict.bin 读取
 * 格式：
 *  "CIMZ" | i32 version | i32 音节数 | (u8 len + 音节)* | i32 词条数
 *  | 词条数 * i32 偏移 | i32 blob长度 | blob
 * 词条：u8 keyLen + key(全拼串) + u8 wordLen + word(UTF-8) + i32 freq
 * 词条按 key 升序、同 key 按 freq 降序排列
 */
class ImeDict(private val data: ByteArray) {

    var syllables: List<String> = emptyList()
        private set

    private var entryCount: Int = 0
    private var offsetsBase: Int = 0
    private var blobBase: Int = 0

    init {
        var p = 4
        p += 4 // version
        val sylCount = readInt(p)
        p += 4
        val syls = ArrayList<String>(sylCount)
        repeat(sylCount) {
            val len = data[p].toInt() and 0xFF
            p += 1
            syls.add(String(data, p, len, Charsets.UTF_8))
            p += len
        }
        syllables = syls
        entryCount = readInt(p)
        p += 4
        offsetsBase = p
        blobBase = offsetsBase + entryCount * 4 + 4
    }

    val size: Int get() = entryCount

    private fun readInt(p: Int): Int =
        (data[p].toInt() and 0xFF) or
            ((data[p + 1].toInt() and 0xFF) shl 8) or
            ((data[p + 2].toInt() and 0xFF) shl 16) or
            ((data[p + 3].toInt() and 0xFF) shl 24)

    private fun entryOffset(i: Int): Int = blobBase + readInt(offsetsBase + i * 4)

    private fun keyLenAt(i: Int): Int = data[entryOffset(i)].toInt() and 0xFF

    private fun keyAt(i: Int): String {
        val off = entryOffset(i)
        val kl = data[off].toInt() and 0xFF
        return String(data, off + 1, kl, Charsets.UTF_8)
    }

    private fun wordAt(i: Int): String {
        val off = entryOffset(i)
        val kl = data[off].toInt() and 0xFF
        val q = off + 1 + kl
        val wl = data[q].toInt() and 0xFF
        return String(data, q + 1, wl, Charsets.UTF_8)
    }

    private fun freqAt(i: Int): Int {
        val off = entryOffset(i)
        val kl = data[off].toInt() and 0xFF
        val q = off + 1 + kl
        val wl = data[q].toInt() and 0xFF
        return readInt(q + 1 + wl)
    }

    /** 比较第 i 条的 key 与 target：<0 / 0 / >0 */
    private fun compareKey(i: Int, target: String): Int {
        val off = entryOffset(i) + 1
        val kl = keyLenAt(i)
        val tl = target.length
        var n = minOf(kl, tl)
        for (k in 0 until n) {
            val a = data[off + k].toInt() and 0xFF
            val b = target[k].code
            if (a != b) return a - b
        }
        return kl - tl
    }

    /** 第一个 key >= target 的下标 */
    private fun lowerBound(target: String): Int {
        var lo = 0
        var hi = entryCount
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (compareKey(mid, target) < 0) lo = mid + 1 else hi = mid
        }
        return lo
    }

    private fun startsWithKey(i: Int, prefix: String): Boolean {
        val kl = keyLenAt(i)
        if (kl < prefix.length) return false
        val off = entryOffset(i) + 1
        for (k in 0 until prefix.length) {
            if ((data[off + k].toInt() and 0xFF) != prefix[k].code) return false
        }
        return true
    }

    /** 精确匹配（整串全拼），结果已按词频降序 */
    fun lookupExact(key: String, limit: Int): List<Candidate> {
        if (key.isEmpty()) return emptyList()
        var i = lowerBound(key)
        val out = ArrayList<Candidate>(minOf(limit, 32))
        while (i < entryCount && out.size < limit) {
            if (compareKey(i, key) != 0) break
            out.add(Candidate(wordAt(i), freqAt(i)))
            i++
        }
        return out
    }

    /** 前缀匹配，取词频最高的 limit 条 */
    fun lookupPrefix(prefix: String, limit: Int, scanCap: Int = 4000): List<Candidate> {
        if (prefix.isEmpty()) return emptyList()
        var i = lowerBound(prefix)
        val buf = ArrayList<Candidate>(256)
        var scanned = 0
        while (i < entryCount && scanned < scanCap) {
            if (!startsWithKey(i, prefix)) break
            buf.add(Candidate(wordAt(i), freqAt(i)))
            i++
            scanned++
        }
        if (buf.size <= limit) return buf.sortedByDescending { it.freq }
        return buf.sortedByDescending { it.freq }.take(limit)
    }

    companion object {
        fun load(context: Context, assetName: String = "ime_dict.bin"): ImeDict {
            val bytes = context.assets.open(assetName).use { it.readBytes() }
            return ImeDict(bytes)
        }
    }
}
