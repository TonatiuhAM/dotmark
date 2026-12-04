package dev.tonatiuham.dotmark.core.model

/**
 * Indentation unit of one level when a writer produces indented lines (spec 03 section 3.5, ADR-082). Reading
 * accepts both; the writer follows the file's [JournalModel.dominantIndentUnit].
 */
enum class IndentUnit(val prefix: String) {
    TAB("\t"),
    FOUR_SPACES("    "),
}
