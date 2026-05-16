package io.github.mobdev.data

/**
 * на сервере отдельного api «создать канал» нет:
 * канал появляется, когда в него отправляют сообщение.
 * имя всегда в формате «что-угодно@channel», например cats@channel.
 */
object ChannelUtils {

    private const val SUFFIX = "@channel"

    /** превращает ввод пользователя в полное имя канала */
    fun normalize(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.endsWith(SUFFIX, ignoreCase = true)) {
            trimmed
        } else {
            trimmed + SUFFIX
        }
    }
}
