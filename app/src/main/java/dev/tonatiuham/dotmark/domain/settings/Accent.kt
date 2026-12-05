package dev.tonatiuham.dotmark.domain.settings

/**
 * The 14 Catppuccin Mocha accents of spec 01 section 4.1, in the order of the `tagColors` role (section 4.2).
 * [rgb] is the opaque hex value without alpha; the UI turns it into a color. Pure Kotlin so the domain stays
 * free of Android and Compose types.
 */
enum class Accent(val rgb: Long) {
    ROSEWATER(0xF5E0DC),
    FLAMINGO(0xF2CDCD),
    PINK(0xF5C2E7),
    MAUVE(0xCBA6F7),
    RED(0xF38BA8),
    MAROON(0xEBA0AC),
    PEACH(0xFAB387),
    YELLOW(0xF9E2AF),
    GREEN(0xA6E3A1),
    TEAL(0x94E2D5),
    SKY(0x89DCEB),
    SAPPHIRE(0x74C7EC),
    BLUE(0x89B4FA),
    LAVENDER(0xB4BEFE),
}
