package dev.tonatiuham.dotmark.core.testsupport

object Fixtures {
    /** Versioned synthetic fixtures, sorted. FixtureIntegrityTest keeps this list equal to the directory. */
    val SYNTHETIC: List<String> = listOf(
        "year-only.md",
    )

    fun synthetic(name: String): ByteArray =
        checkNotNull(Fixtures::class.java.getResourceAsStream("/fixtures/$name")) { "missing fixture $name" }
            .use { it.readBytes() }

    /** The real, git-ignored fixture; null when absent so tests can skip. */
    fun private(name: String): ByteArray? =
        Fixtures::class.java.getResourceAsStream("/fixtures/private/$name")?.use { it.readBytes() }
}
