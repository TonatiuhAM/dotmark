package dev.tonatiuham.dotmark.core.testsupport

import kotlin.random.Random

/** Seeded generator of valid UTF-16 text built from format-relevant tokens. The seed reproduces any failure. */
object Fuzz {
    private val TOKENS = listOf(
        "\n", "\r\n", "\r", "\t", " ", "    ",
        "- [", "]", "x", ">", "$" + "A: ", "# ", "## ",
        "30.Nov.Lun", "2026", "é", "🎉", "﻿", "==", "texto",
    )

    fun text(seed: Int, maxTokens: Int): String {
        val random = Random(seed)
        val count = random.nextInt(maxTokens + 1)
        val sb = StringBuilder()
        repeat(count) { sb.append(TOKENS[random.nextInt(TOKENS.size)]) }
        return sb.toString()
    }
}
