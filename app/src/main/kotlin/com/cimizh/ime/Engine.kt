package com.cimizh.ime

/** 输入方案 */
enum class Scheme { QUANPIN, SHUANGPIN }

/**
 * 输入引擎：把按键序列解析成拼音串，再查字库得到候选。
 *
 * 全拼：a-z 就是拼音字母，允许尚未输完的音节。
 * 双拼：每音节两键（小鹤方案），经 [SHUANGPIN_TABLE] 还原为全拼。
 */
class ImeEngine(private val dict: ImeDict) {

    private val syllables: Set<String> = dict.syllables.toHashSet()
    private val maxSyllableLen: Int = dict.syllables.maxOfOrNull { it.length } ?: 6
    private val byInitial: Map<Char, List<String>> = dict.syllables.groupBy { it[0] }

    var scheme: Scheme = Scheme.SHUANGPIN

    data class Result(val candidates: List<Candidate>, val preedit: String)

    // ---------- 切分 ----------

    /** 全拼：所有合法的完整音节切分 */
    private fun segmentQuanpin(input: String, limit: Int = 16): List<List<String>> {
        val out = ArrayList<List<String>>()
        val cur = ArrayList<String>()
        fun dfs(pos: Int) {
            if (out.size >= limit) return
            if (pos == input.length) {
                if (cur.isNotEmpty()) out.add(ArrayList(cur))
                return
            }
            val maxEnd = minOf(input.length, pos + maxSyllableLen)
            for (end in pos + 1..maxEnd) {
                val s = input.substring(pos, end)
                if (s in syllables) {
                    cur.add(s)
                    dfs(end)
                    cur.removeAt(cur.size - 1)
                }
            }
        }
        dfs(0)
        return out
    }

    /** 双拼：每两键一个音节（奇数长度时最后一键视为未完成） */
    private fun segmentShuangpin(input: String): List<String>? {
        if (input.length % 2 != 0) return null
        val out = ArrayList<String>()
        var i = 0
        while (i < input.length) {
            val code = input.substring(i, i + 2)
            val syl = SHUANGPIN_TABLE[code] ?: return null
            out.add(syl)
            i += 2
        }
        return out
    }

    // ---------- 主入口 ----------

    fun candidates(input: String, limit: Int = 30): Result {
        if (input.isEmpty()) return Result(emptyList(), "")

        val out = ArrayList<Candidate>(limit)
        val seen = HashSet<String>()
        fun offer(list: List<Candidate>) {
            for (c in list) {
                if (out.size >= limit) return
                if (seen.add(c.word)) out.add(c)
            }
        }

        val keys = ArrayList<String>()   // 完整拼音串
        val fuzzy = ArrayList<String>()  // 含未完成音节的拼音串

        if (scheme == Scheme.SHUANGPIN) {
            val seg = segmentShuangpin(input)
            if (seg != null) keys.add(seg.joinToString(""))
            if (input.length >= 2) {
                val even = input.length - (input.length % 2)
                for (i in even - 2 downTo 0 step 2) {
                    segmentShuangpin(input.substring(0, i))?.let { keys.add(it.joinToString("")) }
                    break
                }
            }
        } else {
            val segs = segmentQuanpin(input)
            for (s in segs) keys.add(s.joinToString(""))
            // 末尾音节尚未输完：前缀补全
            for (len in minOf(input.length, maxSyllableLen) downTo 1) {
                val tail = input.substring(input.length - len)
                val head = input.substring(0, input.length - len)
                val heads = if (head.isEmpty()) listOf("") else segmentQuanpin(head, 2).map { it.joinToString("") }
                if (heads.isEmpty() && head.isNotEmpty()) continue
                val completions = (byInitial[tail[0]] ?: emptyList()).filter { it.startsWith(tail) }
                if (completions.isEmpty()) continue
                for (h in heads) for (c in completions) fuzzy.add(h + c)
                if (fuzzy.isNotEmpty()) break
            }
        }

        // 1) 整串精确匹配（多字词与单字）
        for (k in keys) offer(dict.lookupExact(k, limit))

        // 2) 前缀匹配
        for (k in keys) offer(dict.lookupPrefix(k, limit))

        // 3) 未完成音节补全后的匹配
        for (k in fuzzy) {
            offer(dict.lookupExact(k, limit))
            if (out.size < limit) offer(dict.lookupPrefix(k, limit))
        }

        return Result(out, displayPreedit(input))
    }

    /** 给用户看的拼音预览（双拼还原为全拼，音节间加撇） */
    fun displayPreedit(input: String): String {
        if (input.isEmpty()) return ""
        if (scheme == Scheme.QUANPIN) return input
        val sb = StringBuilder()
        var i = 0
        while (i + 2 <= input.length) {
            val code = input.substring(i, i + 2)
            SHUANGPIN_TABLE[code]?.let { sb.append(it) } ?: sb.append(code)
            sb.append('\'')
            i += 2
        }
        if (i < input.length) sb.append(input.substring(i))
        return sb.toString()
    }
}
