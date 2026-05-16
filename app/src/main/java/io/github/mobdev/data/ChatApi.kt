package io.github.mobdev.data

import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * описание http-запросов к faerytea.name.
 * реализацию создаёт Retrofit в [Network].
 */
interface ChatApi {

    // вход, в ответе — токен (plain text)
    @POST("login")
    suspend fun login(@Body body: LoginRequest): String

    // список имён каналов, например ["1@channel", "cats@channel"]
    @GET("channels")
    suspend fun getChannels(): List<String>

    /**
     * личная переписка (входящие и исходящие) — в этой лабе не используется.
     * нужен X-Auth-Token; путь: GET /inbox/&lt;имя пользователя&gt;
     */
    // @GET("inbox/{username}")
    // suspend fun getInbox(@Path("username") username: String, ...): List<Message>

    // сообщения канала; limit, lastKnownId, reverse — пагинация
    @GET("channel/{channel}")
    suspend fun getChannelMessages(
        @Path("channel") channel: String,
        @Query("limit") limit: Int = 20,
        @Query("lastKnownId") lastKnownId: String = "0",
        @Query("reverse") reverse: Boolean = false,
    ): List<Message>

    // отправить текст (или картинку через multipart — у нас только текст)
    @POST("messages")
    suspend fun sendMessage(@Body message: SendMessageRequest): ResponseBody

    // забыть токен на сервере
    @POST("logout")
    suspend fun logout()
}
