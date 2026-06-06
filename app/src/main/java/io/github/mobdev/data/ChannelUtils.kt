package io.github.mobdev.data

/**
 * канал появляется, когда в него отправляют сообщение.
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
