package io.github.mobdev

import android.content.Context
import coil.ImageLoader
import coil.request.ImageRequest
import io.github.mobdev.data.Network

/**
 * загрузка картинок через Coil с тем же OkHttp, что и api
 * (нужен заголовок X-Auth-Token для /thumb/ и /img/).
 */
object ImageLoaderFactory {
    // ImageLoader с тем же OkHttp, что и api (с токеном)
    fun get(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .okHttpClient(Network.httpClient)
            .build()

    // url превью в ленте
    fun thumbUrl(path: String): String = "${Network.imageBaseUrl}thumb/$path"

    // url полной картинки
    fun fullUrl(path: String): String = "${Network.imageBaseUrl}img/$path"

    // загрузить картинку в ImageView через Coil
    fun loadInto(imageView: android.widget.ImageView, url: String) {
        val request = ImageRequest.Builder(imageView.context)
            .data(url)
            .target(imageView)
            .build()
        get(imageView.context).enqueue(request)
    }
}
