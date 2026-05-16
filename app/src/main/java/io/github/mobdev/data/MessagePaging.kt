package io.github.mobdev.data

/**
 * параметры пагинации faerytea.name:
 * - reverse=false, lastKnownId=0 — часто отдаёт самые старые сообщения, не новые
 * - reverse=true, lastKnownId=большое число — сообщения с id меньше порога, т.е. последние в канале
 */
object MessagePaging {
    const val PAGE_SIZE = 20

    /** для первой загрузки и обновления после отправки */
    const val NEWEST_LAST_KNOWN_ID = Long.MAX_VALUE.toString()

    // последние 20 сообщений канала (для открытия чата и после отправки)
    suspend fun fetchNewestPage(api: ChatApi, channel: String): List<Message> =
        api.getChannelMessages(
            channel = channel,
            limit = PAGE_SIZE,
            lastKnownId = NEWEST_LAST_KNOWN_ID,
            reverse = true,
        ).sortedBy { it.id.toLongOrNull() ?: 0L }

    // подгрузка старых сообщений при прокрутке вверх
    suspend fun fetchOlderPage(api: ChatApi, channel: String, oldestId: String): List<Message> =
        api.getChannelMessages(
            channel = channel,
            limit = PAGE_SIZE,
            lastKnownId = oldestId,
            reverse = true,
        )
}
