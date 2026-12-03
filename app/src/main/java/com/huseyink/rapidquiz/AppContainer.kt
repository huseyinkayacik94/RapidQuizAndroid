package com.huseyink.rapidquiz

import com.huseyink.rapidquiz.data.ApiService
import com.huseyink.rapidquiz.data.LastFinishStore
import com.huseyink.rapidquiz.data.QuizRepository
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Hand-written dependency container (no DI library). One instance lives in [RapidQuizApp].
 */
class AppContainer(
    baseUrl: String = BuildConfig.API_BASE_URL,
    clientVersion: String = BuildConfig.VERSION_NAME,
) {
    val json: Json = Network.json

    val api: ApiService = Network.createApiService(
        baseUrl = baseUrl,
        clientVersion = clientVersion,
        extraInterceptors = debugInterceptors(),
    )

    val repository: QuizRepository = QuizRepository(api, json)

    val lastFinish: LastFinishStore = LastFinishStore()
}

/** Network building blocks, shared by [AppContainer] and the unit tests. */
object Network {

    /**
     * `ignoreUnknownKeys`: the backend may add fields to v1. Do NOT set `explicitNulls = false`:
     * it would drop `"choice_id": null` from answer bodies.
     */
    val json: Json = Json { ignoreUnknownKeys = true }

    const val TIMEOUT_SECONDS = 10L

    fun createOkHttpClient(
        clientVersion: String,
        extraInterceptors: List<Interceptor> = emptyList(),
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(clientHeaders(clientVersion))
        .apply { extraInterceptors.forEach(::addInterceptor) }
        .build()

    fun createApiService(
        baseUrl: String,
        clientVersion: String,
        extraInterceptors: List<Interceptor> = emptyList(),
    ): ApiService = Retrofit.Builder()
        .baseUrl(baseUrl.trimEnd('/') + "/")
        .client(createOkHttpClient(clientVersion, extraInterceptors))
        .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
        .build()
        .create(ApiService::class.java)

    /** Headers sent on every request (CLAUDE.md §5.1). Content-Type comes from the converter on POSTs. */
    private fun clientHeaders(clientVersion: String) = Interceptor { chain ->
        chain.proceed(
            chain.request().newBuilder()
                .header("Accept", "application/json")
                .header("X-Client-Type", "android")
                .header("X-Client-Version", clientVersion)
                .build(),
        )
    }
}
