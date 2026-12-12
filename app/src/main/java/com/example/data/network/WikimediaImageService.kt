package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class ImageSearchItem(
    val pageId: Long,
    val title: String,
    val thumbnailUrl: String,
    val fullUrl: String
)

@JsonClass(generateAdapter = true)
data class WikimediaResponse(
    val query: WikimediaQuery? = null
)

@JsonClass(generateAdapter = true)
data class WikimediaQuery(
    val pages: Map<String, WikimediaPage>? = null
)

@JsonClass(generateAdapter = true)
data class WikimediaPage(
    @Json(name = "pageid") val pageId: Long = 0L,
    val title: String = "",
    @Json(name = "imageinfo") val imageInfo: List<WikimediaImageInfo>? = null
)

@JsonClass(generateAdapter = true)
data class WikimediaImageInfo(
    val url: String? = null,
    @Json(name = "thumburl") val thumbUrl: String? = null,
    val mime: String? = null
)

interface WikimediaApi {
    @GET("w/api.php")
    suspend fun searchImages(
        @Query("action") action: String = "query",
        @Query("generator") generator: String = "search",
        @Query("gsrnamespace") namespace: Int = 6,
        @Query("gsrsearch") query: String,
        @Query("gsrlimit") limit: Int = 24,
        @Query("prop") prop: String = "imageinfo",
        @Query("iiprop") iiProp: String = "url|mime",
        @Query("iiurlwidth") thumbWidth: Int = 480,
        @Query("format") format: String = "json"
    ): WikimediaResponse
}

class ImageSearchRepository {
    private val api: WikimediaApi by lazy {
        val userAgentInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "SmartBoardAndroid/1.0 (Educational Whiteboard App)")
                .build()
            chain.proceed(request)
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(userAgentInterceptor)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://commons.wikimedia.org/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WikimediaApi::class.java)
    }

    suspend fun searchEducationalImages(query: String): Result<List<ImageSearchItem>> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return Result.success(emptyList())
        return runCatching {
            val response = api.searchImages(query = cleaned)
            val pages = response.query?.pages?.values.orEmpty()
            pages.mapNotNull { page ->
                val info = page.imageInfo?.firstOrNull() ?: return@mapNotNull null
                val mime = info.mime.orEmpty()
                if (!mime.startsWith("image/") || mime.contains("tiff") || mime.contains("djvu")) {
                    return@mapNotNull null
                }
                val thumb = info.thumbUrl ?: info.url ?: return@mapNotNull null
                val full = info.url ?: thumb
                val cleanTitle = page.title.removePrefix("File:")
                ImageSearchItem(
                    pageId = page.pageId,
                    title = cleanTitle,
                    thumbnailUrl = thumb,
                    fullUrl = full
                )
            }
        }
    }
}
