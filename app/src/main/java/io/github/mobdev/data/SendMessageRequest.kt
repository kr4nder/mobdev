package io.github.mobdev.data

import com.squareup.moshi.Json

/**
 * отдельная модель для отправки текста (без поля id).
 * сервер ждёт data.Text с большой буквы — см. [SendMessageRequestAdapter].
 */
data class SendMessageRequest(
    val from: String,
    val to: String,
    val data: SendMessageData,
)

data class SendMessageData(
    @Json(name = "Text") val text: TextBody,
)
