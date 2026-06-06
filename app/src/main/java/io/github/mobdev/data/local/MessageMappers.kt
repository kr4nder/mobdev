package io.github.mobdev.data.local

import io.github.mobdev.data.ImageBody
import io.github.mobdev.data.Message
import io.github.mobdev.data.MessagePayload
import io.github.mobdev.data.TextBody

const val PENDING_ID_PREFIX = "pending:"

fun Message.toEntity(channel: String): MessageEntity {
    val textPayload = data as? MessagePayload.TextPayload
    val imagePayload = data as? MessagePayload.ImagePayload
    return MessageEntity(
        id = id,
        channel = channel,
        fromUser = from,
        toChannel = to,
        text = textPayload?.text?.text,
        imageLink = imagePayload?.image?.link,
        time = time,
        sortKey = id.toLongOrNull() ?: 0L,
    )
}

fun MessageEntity.toMessage(): Message {
    val payload: MessagePayload = if (imageLink != null) {
        MessagePayload.ImagePayload(ImageBody(imageLink))
    } else {
        MessagePayload.TextPayload(TextBody(text.orEmpty()))
    }
    return Message(
        id = id,
        from = fromUser,
        to = toChannel,
        data = payload,
        time = time,
    )
}

fun PendingMessageEntity.toMessage(): Message = Message(
    id = "$PENDING_ID_PREFIX$localId",
    from = fromUser,
    to = channel,
    data = MessagePayload.TextPayload(TextBody(text)),
)

fun mergeMessages(
    cached: List<MessageEntity>,
    pending: List<PendingMessageEntity>,
): List<Message> {
    val pendingById = pending.associateBy { "$PENDING_ID_PREFIX${it.localId}" }
    val serverMessages = cached.map { it.toMessage() }
    val pendingMessages = pending.map { it.toMessage() }
    return (serverMessages + pendingMessages)
        .distinctBy { it.id }
        .sortedBy { message ->
            if (message.id.startsWith(PENDING_ID_PREFIX)) {
                pendingById[message.id]?.createdAt ?: Long.MAX_VALUE
            } else {
                message.id.toLongOrNull() ?: 0L
            }
        }
}

fun Message.isPending(): Boolean = id.startsWith(PENDING_ID_PREFIX)
