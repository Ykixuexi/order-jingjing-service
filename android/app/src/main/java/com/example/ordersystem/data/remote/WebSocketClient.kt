package com.example.ordersystem.data.remote

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*

/**
 * WebSocket 客户端 — 厨师端实时接收新订单通知
 *
 * 使用方式：
 *   1. 调用 connect(token) 建立连接
 *   2. 设置 onNewOrder 回调
 *   3. 离开厨师界面时调用 disconnect()
 */
class WebSocketClient {

    companion object {
        private const val TAG = "WebSocketClient"
        @Volatile
        private var instance: WebSocketClient? = null

        fun getInstance(): WebSocketClient {
            return instance ?: synchronized(this) {
                instance ?: WebSocketClient().also { instance = it }
            }
        }
    }

    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null
    private val gson = Gson()

    var onNewOrder: ((orderJson: String) -> Unit)? = null
    var onConnected: (() -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    val isConnected: Boolean get() = webSocket != null

    /**
     * 连接 WebSocket 服务器并认证
     */
    fun connect(token: String) {
        if (isConnected) return

        val wsUrl = ServerConfig.getWsUrl()
        Log.d(TAG, "连接 WebSocket: $wsUrl")
        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "WebSocket 已连接")
                // 发送认证消息
                val authMsg = gson.toJson(mapOf(
                    "type" to "auth",
                    "token" to token
                ))
                webSocket.send(authMsg)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d(TAG, "收到消息: $text")
                try {
                    val json = gson.fromJson(text, JsonObject::class.java)
                    val type = json.get("type")?.asString ?: return

                    when (type) {
                        "auth_ok" -> onConnected?.invoke()
                        "new_order" -> onNewOrder?.invoke(text)
                        "error" -> {
                            val msg = json.get("message")?.asString ?: "未知错误"
                            onError?.invoke(msg)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "解析消息失败", e)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket 正在关闭: $reason")
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket 已关闭")
                this@WebSocketClient.webSocket = null
                onDisconnected?.invoke()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "WebSocket 连接失败: ${t.message}")
                this@WebSocketClient.webSocket = null
                onError?.invoke(t.message ?: "连接失败")
            }
        })
    }

    /**
     * 断开 WebSocket
     */
    fun disconnect() {
        webSocket?.close(1000, "客户端主动断开")
        webSocket = null
    }
}
