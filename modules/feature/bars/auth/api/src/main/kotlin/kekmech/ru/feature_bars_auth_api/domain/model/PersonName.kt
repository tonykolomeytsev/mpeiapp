package kekmech.ru.feature_bars_auth_api.domain.model

private val WHITESPACE = "\\s+".toRegex()

/**
 * "Иванов Иван Иванович" -> "Иван Иванов". BARS formats names as last, first, middle;
 * the app displays first and last only. A single word is returned as is.
 */
public fun formatFirstLastName(fullName: String): String {
    val trimmed = fullName.trim()
    val parts = trimmed.split(WHITESPACE)
    return if (parts.size >= 2) "${parts[1]} ${parts[0]}" else trimmed
}
