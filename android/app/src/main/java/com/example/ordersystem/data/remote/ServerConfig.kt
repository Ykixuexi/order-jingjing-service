package com.example.ordersystem.data.remote

import android.content.Context

/**
 * 服务器地址配置 — SharedPreferences 存储
 *
 * 首次启动未配置 → 跳转配置页
 * 配置后 → Retrofit / WebSocket 从这读取地址
 * 登录页「服务器设置」→ 随时可改
 */
object ServerConfig {

    private const val PREFS_NAME = "server_config"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_CONFIGURED = "configured"

    // 默认值（首次安装时的占位，无实际作用）
    private const val DEFAULT_URL = "http://10.0.2.2:3000"

    private var cachedBaseUrl: String? = null

    /**
     * 初始化（Application.onCreate 中调用）
     */
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_CONFIGURED, false)) {
            cachedBaseUrl = prefs.getString(KEY_BASE_URL, DEFAULT_URL)
        }
    }

    /**
     * 是否已配置过服务器地址
     */
    fun isConfigured(): Boolean = cachedBaseUrl != null

    /**
     * 获取当前服务器地址（必须以 / 结尾）
     */
    fun getBaseUrl(): String {
        val url = cachedBaseUrl ?: DEFAULT_URL
        return if (url.endsWith("/")) url else "$url/"
    }

    /**
     * 获取 WebSocket 地址
     */
    fun getWsUrl(): String {
        val base = getBaseUrl().trimEnd('/')
        return if (base.startsWith("https://")) {
            base.replace("https://", "wss://") + "/ws"
        } else if (base.startsWith("http://")) {
            base.replace("http://", "ws://") + "/ws"
        } else {
            "ws://$base/ws"
        }
    }

    /**
     * 保存服务器地址（配置页调用）
     */
    fun save(context: Context, baseUrl: String) {
        var url = baseUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://$url"
        }
        if (!url.endsWith("/")) url += "/"

        cachedBaseUrl = url

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, url)
            .putBoolean(KEY_CONFIGURED, true)
            .apply()
    }
}
