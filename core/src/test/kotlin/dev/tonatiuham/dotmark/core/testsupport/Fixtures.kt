package dev.tonatiuham.dotmark.core.testsupport

object Fixtures {
    /** Versioned synthetic fixture (classpath `/fixtures/<name>`). */
    fun synthetic(name: String): ByteArray =
        checkNotNull(Fixtures::class.java.getResourceAsStream("/fixtures/$name")) { "missing fixture $name" }
            .use { it.readBytes() }

    /** Git-ignored real fixture (classpath `/fixtures/private/<name>`); null when absent. */
    fun private(name: String): ByteArray? =
        Fixtures::class.java.getResourceAsStream("/fixtures/private/$name")?.use { it.readBytes() }

    /** Every versioned synthetic fixture, sorted. FixtureIntegrityTest keeps it equal to the directory. */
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
}
