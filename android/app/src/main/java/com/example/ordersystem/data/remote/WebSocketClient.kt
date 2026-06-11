package com.example.ordersystem.data.remote

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*

class WebSocketClient {

    companion object {
        private const val TAG = "WebSocketClient"
        @Volatile private var instance: WebSocketClient? = null
        fun getInstance(): WebSocketClient = instance ?: synchronized(this) { instance ?: WebSocketClient().also { instance = it } }
    }

    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null
    private val gson = Gson()
    private val handler = Handler(Looper.getMainLooper())
    private var savedToken: String? = null
    private var reconnectAttempts = 0

    var onNewOrder: ((orderJson: String) -> Unit)? = null
    var onConnected: (() -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    val isConnected: Boolean get() = webSocket != null

    fun connect(token: String) {
        if (isConnected) return
        savedToken = token
        reconnectAttempts = 0
        doConnect(token)
    }

    private fun doConnect(token: String) {
        val wsUrl = ServerConfig.getWsUrl()
        Log.d(TAG, "连接 WebSocket: $wsUrl")

        val request = Request.Builder().url(wsUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "WebSocket 已连接")
                reconnectAttempts = 0
                val authMsg = gson.toJson(mapOf("type" to "auth", "token" to token))
                webSocket.send(authMsg)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = gson.fromJson(text, JsonObject::class.java)
                    val type = json.get("type")?.asString ?: return
                    when (type) {
                        "auth_ok" -> onConnected?.invoke()
                        "new_order", "order_updated" -> onNewOrder?.invoke(text)
                        "error" -> onError?.invoke(json.get("message")?.asString ?: "未知错误")
                    }
                } catch (e: Exception) { Log.e(TAG, "解析消息失败", e) }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                this@WebSocketClient.webSocket = null
                onDisconnected?.invoke()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                this@WebSocketClient.webSocket = null
                onError?.invoke(t.message ?: "连接失败")
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (reconnectAttempts >= 5) return
        reconnectAttempts++
        val delay = (reconnectAttempts * 2000).toLong()
        Log.d(TAG, "${delay}ms 后重连 (第${reconnectAttempts}次)")
        handler.postDelayed({
            savedToken?.let { doConnect(it) }
        }, delay)
    }

    fun disconnect() {
        reconnectAttempts = 5 // stop reconnect
        handler.removeCallbacksAndMessages(null)
        webSocket?.close(1000, "主动断开")
        webSocket = null
    }
}
