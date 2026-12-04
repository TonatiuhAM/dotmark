package dev.tonatiuham.dotmark.data

/** Placeholder until the diff lands (plan 03-08 task 3, GREEN step). */
object ByteDiff {
    data class Diff(val removed: List<Int>, val added: List<Int>)

    fun lines(bytes: ByteArray): List<String> = emptyList()

    fun diff(before: ByteArray, after: ByteArray): Diff = Diff(emptyList(), emptyList())
}
