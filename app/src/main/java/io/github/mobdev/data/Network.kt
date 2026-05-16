package io.github.mobdev.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit

private const val BASE_URL = "https://faerytea.name/"

/** подставляет заголовок X-Auth-Token ко всем запросам после входа */
class AuthInterceptor : Interceptor {
    // добавляет X-Auth-Token к каждому запросу
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = TokenHolder.token
        val newRequest = if (!token.isNullOrEmpty()) {
            request.newBuilder()
                .header("X-Auth-Token", token)
                .build()
        } else {
            request
        }
        return chain.proceed(newRequest)
    }
}

/** при 401 сбрасывает сессию и просит снова войти (кроме самого /login) */
class UnauthorizedInterceptor : Interceptor {
    // ловит 401 и шлёт сигнал на экран входа
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == 401 && !chain.request().url.encodedPath.endsWith("/login")) {
            TokenHolder.notifyUnauthorized()
        }
        return response
    }
}

/** единая точка: okhttp + retrofit + moshi; отсюда берут ViewModel'и [ChatApi] */
object Network {
    private val moshi: Moshi = Moshi.Builder()
        .add(SendMessageRequestAdapterFactory())
        .add(MessageDataAdapterFactory())
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor())
        .addInterceptor(UnauthorizedInterceptor())
        .apply {
            if (io.github.mobdev.BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    },
                )
            }
        }
        .build()

    val httpClient: OkHttpClient = okHttpClient

    val api: ChatApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(ScalarsConverterFactory.create())
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(ChatApi::class.java)

    val imageBaseUrl: String = BASE_URL
}
