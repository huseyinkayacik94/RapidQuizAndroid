package com.huseyink.rapidquiz

import okhttp3.Interceptor
import okhttp3.logging.HttpLoggingInterceptor

/** Debug builds log HTTP traffic to Logcat. The release source set returns an empty list. */
fun debugInterceptors(): List<Interceptor> = listOf(
    HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY },
)
