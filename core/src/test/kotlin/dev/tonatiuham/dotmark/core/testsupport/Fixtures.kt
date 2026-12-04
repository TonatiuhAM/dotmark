package dev.tonatiuham.dotmark.core.testsupport

object Fixtures {
    /**
     * Versioned synthetic fixtures, explicit and sorted (byte order). FixtureIntegrityTest keeps this list equal
     * to the files in core/src/test/resources/fixtures (excluding private/).
     */
    val SYNTHETIC: List<String> = listOf(
        "before-first-year.md",
        "bom-only.md",
        "bom.md",
        "children.md",
        "crlf.md",
        "emojis-highlights.md",
        "empty-task.md",
        "empty.md",
        "indent-invalid.md",
        "indent-valid.md",
        "malformed-headings.md",
        "migration-chain.md",
        "mixed-eol.md",
        "no-final-newline.md",
        "non-utf8.md",
        "section-marker.md",
        "spec-example.md",
        "states.md",
        "tabs.md",
        "tags.md",
        "trailing-spaces.md",
        "two-years.md",
        "year-only.md",
    )

    /** The only synthetic fixture that is not valid UTF-8 (read-only, never a Document). */
    const val NON_UTF8 = "non-utf8.md"

    fun synthetic(name: String): ByteArray =
        checkNotNull(Fixtures::class.java.getResourceAsStream("/fixtures/$name")) { "missing fixture $name" }
            .use { it.readBytes() }

    /** The real, git-ignored fixture; null when absent so tests can skip. */
    fun private(name: String): ByteArray? =
        Fixtures::class.java.getResourceAsStream("/fixtures/private/$name")?.use { it.readBytes() }
}
