package re.alon.sorties.domain.model

object InputSanitizers {
    private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    private val ALLOWED_DEEP_LINK_TYPES = setOf("conversation", "activity", "post")

    fun isValidSafeDocumentId(raw: String?): Boolean {
        val trimmed = raw?.trim() ?: return false
        return SAFE_ID_REGEX.matches(trimmed)
    }

    fun isValidHttpsUrl(raw: String?, allowBlank: Boolean = true, maxLength: Int = 500): Boolean {
        val trimmed = raw?.trim() ?: ""
        if (trimmed.isEmpty()) return allowBlank
        if (trimmed.length > maxLength) return false
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return false
        if (!trimmed.startsWith("https://", ignoreCase = false)) return false
        val hostPart = trimmed.removePrefix("https://").substringBefore('/').substringBefore('?')
        return hostPart.isNotEmpty() && hostPart.contains('.')
    }

    fun sanitizeDeepLink(rawType: String?, rawId: String?): Pair<String, String>? {
        val type = rawType?.trim() ?: return null
        val id = rawId?.trim() ?: return null
        if (type !in ALLOWED_DEEP_LINK_TYPES) return null
        if (!isValidSafeDocumentId(id)) return null
        return type to id
    }
}
