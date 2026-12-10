package ir.shomalgardha.android.data.api

import android.content.Context
import com.google.gson.GsonBuilder
import ir.shomalgardha.android.data.model.AppConfig
import ir.shomalgardha.android.data.model.CityDto
import ir.shomalgardha.android.data.model.VenueListResponse
import ir.shomalgardha.android.data.model.WpPost
import ir.shomalgardha.android.data.model.WpVenue
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.File
import java.util.concurrent.TimeUnit

const val BASE_URL = "https://www.shomalgardha.ir/wp-json/"

interface ShomalgardhaApi {
    // Primary (verified) custom endpoints. NOTE: `?page=2` alone returns empty
    // items on the server, so always send per_page together with page.
    @GET("shomalgardha/v1/cafes")
    suspend fun cafes(@Query("per_page") perPage: Int = 100, @Query("page") page: Int = 1): VenueListResponse

    @GET("shomalgardha/v1/places")
    suspend fun places(@Query("per_page") perPage: Int = 100, @Query("page") page: Int = 1): VenueListResponse

    @GET("shomalgardha/v1/cities")
    suspend fun cities(): List<CityDto>

    @GET("shomalgardha/v1/config")
    suspend fun config(): AppConfig

    // Articles + fallbacks (standard WP REST)
    @GET("wp/v2/posts")
    suspend fun posts(
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1,
        @Query("_embed") embed: Int = 1,
    ): List<WpPost>

    @GET("wp/v2/cafes")
    suspend fun wpCafes(@Query("per_page") perPage: Int = 100, @Query("_embed") embed: Int = 1): List<WpVenue>

    @GET("wp/v2/places")
    suspend fun wpPlaces(@Query("per_page") perPage: Int = 100, @Query("_embed") embed: Int = 1): List<WpVenue>
}

object ApiClient {
    @Volatile private var instance: ShomalgardhaApi? = null

    fun create(context: Context): ShomalgardhaApi = instance ?: synchronized(this) {
        instance ?: build(context.applicationContext).also { instance = it }
    }

    private fun build(context: Context): ShomalgardhaApi {
        val logging = HttpLoggingInterceptor().apply {
            level = if (ir.shomalgardha.android.BuildConfig.DEBUG)
                HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .cache(Cache(File(context.cacheDir, "shomalgardha-http"), 10L * 1024 * 1024))
            .addInterceptor(logging)
            .build()
        // lenient(): the custom API occasionally emits values whose concrete types
        // drift (numbers as strings etc.) — Gson leniency keeps parsing resilient.
        val gson = GsonBuilder().setLenient().create()
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ShomalgardhaApi::class.java)
    }
}
