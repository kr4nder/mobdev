package io.github.mobdev.data

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/** вручную пишем json для POST /messages — так надёжнее, чем через reflection */
class SendMessageRequestAdapter : JsonAdapter<SendMessageRequest>() {
    override fun fromJson(reader: JsonReader): SendMessageRequest? {
        throw UnsupportedOperationException("Send-only adapter")
    }

    // собирает json для POST /messages вручную
    override fun toJson(writer: JsonWriter, value: SendMessageRequest?) {
        requireNotNull(value)
        writer.beginObject()
        writer.name("from").value(value.from)
        writer.name("to").value(value.to)
        writer.name("data")
        writer.beginObject()
        writer.name("Text")
        writer.beginObject()
        writer.name("text").value(value.data.text.text)
        writer.endObject()
        writer.endObject()
        writer.endObject()
    }
}

class SendMessageRequestAdapterFactory : JsonAdapter.Factory {
    // регистрирует SendMessageRequestAdapter в Moshi
    override fun create(
        type: java.lang.reflect.Type,
        annotations: MutableSet<out Annotation>,
        moshi: Moshi,
    ): JsonAdapter<*>? {
        if (Types.getRawType(type) != SendMessageRequest::class.java) return null
        return SendMessageRequestAdapter()
    }
}
