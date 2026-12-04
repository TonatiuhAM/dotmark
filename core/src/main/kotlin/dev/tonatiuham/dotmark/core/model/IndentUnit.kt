package dev.tonatiuham.dotmark.core.model

/** The indentation the file uses for each level, and the prefix a writer emits per level (D-18, ADR-082). */
enum class IndentUnit(val prefix: String) {
    TAB("\t"),
    FOUR_SPACES("    "),
}
