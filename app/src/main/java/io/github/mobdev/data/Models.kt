package io.github.mobdev.data

/** тело запроса POST /login */
data class LoginRequest(
    val name: String,
    val pwd: String,
)

/**
 * сообщение в чате (и запрос, и ответ сервера).
 * поле data — либо текст, либо картинка (см. MessagePayload).
 */
data class Message(
    val id: String,
    val from: String,
    val to: String? = null,
    val data: MessagePayload,
    val time: String? = null,
)

/** содержимое сообщения: текст или ссылка на картинку */
sealed class MessagePayload {
    data class TextPayload(val text: TextBody) : MessagePayload()
    data class ImagePayload(val image: ImageBody) : MessagePayload()
}

data class TextBody(val text: String)

data class ImageBody(val link: String)

// достать текст из data, если это TextPayload
fun Message.textContent(): String? =
    (data as? MessagePayload.TextPayload)?.text?.text

// достать путь картинки из data, если это ImagePayload
fun Message.imageLink(): String? =
    (data as? MessagePayload.ImagePayload)?.image?.link
