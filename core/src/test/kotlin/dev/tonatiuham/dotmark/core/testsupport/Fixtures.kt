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
        "year-only.md",
    )
}
