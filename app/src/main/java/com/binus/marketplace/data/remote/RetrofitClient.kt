package com.binus.marketplace.data.remote

import com.binus.marketplace.data.SessionManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    fun create(session: SessionManager, overrideBaseUrl: String? = null): BmartApiService {
        val baseUrl = (overrideBaseUrl ?: session.apiBaseUrl).trim().let {
            if (it.endsWith("/")) it else "$it/"
        }

        val authInterceptor = Interceptor { chain ->
            val token = session.token
            val request = if (!token.isNullOrBlank()) {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(request)
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BmartApiService::class.java)
    }
}
