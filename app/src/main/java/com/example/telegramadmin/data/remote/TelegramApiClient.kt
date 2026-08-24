package com.example.telegramadmin.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object TelegramApiClient {

    private const val BASE_URL = "https://api.telegram.org/"

    val service: TelegramApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            // BASIC en vez de BODY: evita que el token o el contenido de los
            // mensajes queden expuestos en el log de red.
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(logging)
            // getUpdates usa long polling: hace falta un timeout de lectura amplio.
            .readTimeout(35, TimeUnit.SECONDS)
            .connectTimeout(15, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TelegramApiService::class.java)
    }
}
