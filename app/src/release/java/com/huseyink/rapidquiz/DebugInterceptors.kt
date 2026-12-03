package com.huseyink.rapidquiz

import okhttp3.Interceptor

/** No HTTP logging in release builds. */
fun debugInterceptors(): List<Interceptor> = emptyList()
