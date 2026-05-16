package io.github.mobdev.data

/** сервер после POST /messages может вернуть id числом или в json — вытаскиваем id */
object PostIdParser {
    // вытаскивает id поста из ответа POST /messages
    fun parse(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return trimmed
        if (trimmed.all { it.isDigit() }) return trimmed
        val jsonId = """"id"\s*:\s*"?(\d+)"?""".toRegex().find(trimmed)?.groupValues?.get(1)
        if (jsonId != null) return jsonId
        return trimmed.filter { it.isDigit() }.ifEmpty { trimmed }
    }
}
