package io.github.mobdev.data

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * парсит поле data в сообщении: ключи Text / Image как в api сервера.
 * используется при чтении списка сообщений (GET /channel/...).
 */
class MessagePayloadAdapter : JsonAdapter<MessagePayload>() {

    // читает {"Text":{...}} или {"Image":{...}} из json
    override fun fromJson(reader: JsonReader): MessagePayload? {
        val map = reader.readJsonValue() as? Map<*, *> ?: return null
        val textMap = map["Text"] as? Map<*, *>
        if (textMap != null) {
            val text = textMap["text"] as? String ?: return null
            return MessagePayload.TextPayload(TextBody(text))
        }
        val imageMap = map["Image"] as? Map<*, *>
        if (imageMap != null) {
            val link = imageMap["link"] as? String ?: return null
            return MessagePayload.ImagePayload(ImageBody(link))
        }
        return null
    }

    // пишет data в формате api (редко нужно для исходящих)
    override fun toJson(writer: JsonWriter, value: MessagePayload?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        when (value) {
            is MessagePayload.TextPayload -> {
                writer.name("Text")
                writer.beginObject()
                writer.name("text").value(value.text.text)
                writer.endObject()
            }
            is MessagePayload.ImagePayload -> {
                writer.name("Image")
                writer.beginObject()
                writer.name("link").value(value.image.link)
                writer.endObject()
            }
        }
        writer.endObject()
    }
}

class MessageDataAdapterFactory : JsonAdapter.Factory {
    // подключает MessagePayloadAdapter к Moshi
    override fun create(
        type: java.lang.reflect.Type,
        annotations: MutableSet<out Annotation>,
        moshi: Moshi,
    ): JsonAdapter<*>? {
        if (Types.getRawType(type) != MessagePayload::class.java) return null
        return MessagePayloadAdapter()
    }
}
