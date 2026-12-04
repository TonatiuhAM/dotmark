package dev.tonatiuham.dotmark.core.testsupport

import kotlin.random.Random

/** Seeded generator of journal-like text. The output is always valid UTF-8 when encoded. */
object Fuzz {
    private val TOKENS = listOf(
        "\n", "\r\n", "\r", "\t", " ", "    ", "- [", "]", "x", ">", "$" + "A: ", "# ", "## ",
        "30.Nov.Lun", "2026", "é", "🎉", "﻿", "==", "texto",
    )

    private const val BOM = "﻿"

    /** Concatenates 0..[maxTokens] random tokens; a BOM token may come first. */
    fun text(seed: Int, maxTokens: Int): String {
        val random = Random(seed)
        val count = random.nextInt(maxTokens + 1)
        val sb = StringBuilder()
        if (random.nextInt(8) == 0) sb.append(BOM)
        repeat(count) { sb.append(TOKENS[random.nextInt(TOKENS.size)]) }
        return sb.toString()
    }
}
