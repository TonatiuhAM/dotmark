package dev.tonatiuham.dotmark.data

/**
 * Byte-level line diff for the SC-02 tests: lines keep their separator (so CRLF versus LF, or a missing final
 * newline, makes a line different) and are decoded as ISO-8859-1 so every byte is preserved. The result is a
 * longest common subsequence over those lines (inputs are small journals, under 200 lines), so moving or reordering
 * an untouched line is reported as a change. Reported indices are positions in [before] (removed) and in [after]
 * (added). Ties are resolved by a forward walk: equal lines are matched as early as possible and, when they are not
 * equal, the line of [before] is dropped first if that keeps the common length. Messages built from this carry
 * indices only, never journal text.
 */
object ByteDiff {
    data class Diff(val removed: List<Int>, val added: List<Int>)

    fun lines(bytes: ByteArray): List<String> {
        val text = String(bytes, Charsets.ISO_8859_1)
        val result = ArrayList<String>()
        var start = 0
        for (i in text.indices) {
            if (text[i] == '\n') {
                result += text.substring(start, i + 1)
                start = i + 1
            }
        }
        if (start < text.length) result += text.substring(start)
        return result
    }

    fun diff(before: ByteArray, after: ByteArray): Diff {
        val old = lines(before)
        val new = lines(after)
        // common[i][j] = length of the longest common subsequence of old[i..] and new[j..].
        val common = Array(old.size + 1) { IntArray(new.size + 1) }
        for (i in old.size - 1 downTo 0) {
            for (j in new.size - 1 downTo 0) {
                common[i][j] =
                    if (old[i] == new[j]) common[i + 1][j + 1] + 1 else maxOf(common[i + 1][j], common[i][j + 1])
            }
        }
        val removed = ArrayList<Int>()
        val added = ArrayList<Int>()
        var i = 0
        var j = 0
        while (i < old.size && j < new.size) {
            when {
                old[i] == new[j] -> {
                    i++
                    j++
                }
                common[i + 1][j] >= common[i][j + 1] -> removed += i++
                else -> added += j++
            }
        }
        while (i < old.size) removed += i++
        while (j < new.size) added += j++
        return Diff(removed, added)
    }
}
