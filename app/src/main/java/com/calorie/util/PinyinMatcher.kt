package com.calorie.util

/**
 * 食物搜索匹配：支持中文名直接包含、全拼、首字母与拼音子序列（如 "jirou" 匹配 "鸡胸肉"）。
 */
object PinyinMatcher {

    /** 中文转全拼（无声调），未收录的汉字以占位符隔开，避免误匹配 */
    fun toPinyin(text: String): String = buildString(text.length * 2) {
        text.forEach { ch ->
            val py = PINYIN_TABLE[ch]
            when {
                py != null -> append(py)
                ch.code < 128 && ch.isLetterOrDigit() -> append(ch.lowercaseChar())
                ch.code >= 0x4e00 -> append('*')
            }
        }
    }

    /** 中文转拼音首字母 */
    fun toInitials(text: String): String = buildString(text.length) {
        text.forEach { ch ->
            val py = PINYIN_TABLE[ch]
            when {
                py != null && py.isNotEmpty() -> append(py.first())
                ch.code < 128 && ch.isLetterOrDigit() -> append(ch.lowercaseChar())
            }
        }
    }

    /**
     * 返回匹配优先级：0 名称直接包含，1 全拼 / 首字母前缀，2 全拼 / 首字母包含，
     * 3 全拼子序列（至少 3 个字符）；不匹配返回 -1。
     */
    fun score(name: String, rawQuery: String): Int {
        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) return 0
        if (name.contains(query, ignoreCase = true)) return 0
        val pinyin = toPinyin(name)
        val initials = toInitials(name)
        return when {
            pinyin.startsWith(query) || initials.startsWith(query) -> 1
            pinyin.contains(query) || initials.contains(query) -> 2
            query.length >= 3 && isSubsequence(query, pinyin) -> 3
            else -> -1
        }
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var i = 0
        for (ch in haystack) {
            if (i < needle.length && needle[i] == ch) i++
        }
        return i == needle.length
    }
}
