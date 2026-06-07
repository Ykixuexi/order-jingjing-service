package com.example.ordersystem.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit 单例 — 服务器地址从 ServerConfig 动态读取
 */
object RetrofitClient {

    // 存储登录后的 token，由 AuthRepository 设置
    var authToken: String? = null

    /** 鉴权拦截器：自动在请求头加 Bearer token */
    private val authInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
        authToken?.let { token ->
            request.addHeader("Authorization", "Bearer $token")
        }
        chain.proceed(request.build())
    }

    /** 日志拦截器（开发调试用） */
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var _apiService: ApiService? = null
    private var lastBaseUrl: String = ""

    /**
     * 获取 ApiService — 从 ServerConfig 取地址，地址变了自动重建
     */
    val apiService: ApiService
        get() {
            val currentUrl = ServerConfig.getBaseUrl()
            if (_apiService == null || currentUrl != lastBaseUrl) {
                lastBaseUrl = currentUrl
                _apiService = Retrofit.Builder()
                    .baseUrl(currentUrl)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService::class.java)
            }
            return _apiService!!
        }

    /**
     * 强制重建（服务器地址变更后调用）
     */
    fun rebuild() {
        _apiService = null
        lastBaseUrl = ""
    }
}
