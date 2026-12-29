package kekmech.ru.feature_schedule_impl.domain

private val LatinToCyrillicHomoglyphs: Map<Char, Char> = mapOf(
    'A' to 'А',
    'a' to 'а',
    'B' to 'В',
    'b' to 'в',
    'C' to 'С',
    'c' to 'с',
    'E' to 'Е',
    'e' to 'е',
    'H' to 'Н',
    'h' to 'н',
    'K' to 'К',
    'k' to 'к',
    'M' to 'М',
    'm' to 'м',
    'O' to 'О',
    'o' to 'о',
    'P' to 'Р',
    'p' to 'р',
    'T' to 'Т',
    't' to 'т',
    'X' to 'Х',
    'x' to 'х',
    'Y' to 'У',
    'y' to 'у',
)

/**
 * Replaces Latin lookalike characters (homoglyphs) with their Cyrillic counterparts so that
 * queries typed with an English keyboard (e.g. `C-12-16`, `A-300`, `C-12m-16`) match Cyrillic
 * MPEI group, teacher, and room names.
 *
 * Leaves the string untouched if it contains any non-homoglyph Latin letters (e.g. English words
 * like `hello` or `PR`) to avoid producing broken mixed-script text.
 */
internal fun normalizeLatinHomoglyphs(input: String): String {
    val hasNonHomoglyphLatin = input.any { it.isAsciiLatin() && it !in LatinToCyrillicHomoglyphs }
    if (hasNonHomoglyphLatin || input.none { it in LatinToCyrillicHomoglyphs }) return input
    return buildString(input.length) {
        for (ch in input) {
            append(LatinToCyrillicHomoglyphs[ch] ?: ch)
        }
    }
}

private fun Char.isAsciiLatin(): Boolean = this in 'A'..'Z' || this in 'a'..'z'
