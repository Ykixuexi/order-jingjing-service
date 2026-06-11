package com.example.ordersystem.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ordersystem.data.remote.ServerConfig
import com.example.ordersystem.data.repository.AuthRepository
import com.example.ordersystem.util.NotificationHelper
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*

class WebSocketService : Service() {

    private var webSocket: WebSocket? = null
    private val gson = Gson()
    private val client = OkHttpClient()
    private var reconnectAttempts = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        try { startForegroundNotification() } catch (_: Exception) {}
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val token = intent?.getStringExtra("token") ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        connect(token)
        return START_STICKY
    }

    private fun startForegroundNotification() {
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("云可爱吃饭")
            .setContentText("正在接收实时订单通知")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun connect(token: String) {
        val wsUrl = ServerConfig.getWsUrl()
        val request = Request.Builder().url(wsUrl).build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                reconnectAttempts = 0
                ws.send(gson.toJson(mapOf("type" to "auth", "token" to token)))
            }

            override fun onMessage(ws: WebSocket, text: String) {
                try {
                    val json = gson.fromJson(text, JsonObject::class.java)
                    val type = json.get("type")?.asString ?: return
                    when (type) {
                        "new_order" -> {
                            val order = json.getAsJsonObject("order")
                            val id = order.get("id").asInt
                            val total = order.get("totalPrice").asDouble
                            val itemsArr = order.getAsJsonArray("items")
                            val items = (0 until itemsArr.size()).joinToString("、") {
                                val it = itemsArr.get(it).asJsonObject
                                "${it.get("name").asString}×${it.get("quantity").asInt}"
                            }
                            val note = order.get("note")?.asString ?: ""
                            NotificationHelper.notifyNewOrder(this@WebSocketService, id, items, total, note)
                        }
                        "order_updated" -> {
                            val order = json.getAsJsonObject("order")
                            val id = order.get("id").asInt
                            val status = order.get("status")?.asString
                            if (status == "completed") {
                                NotificationHelper.notifyOrderCompleted(this@WebSocketService, id)
                            }
                        }
                    }
                } catch (e: Exception) { Log.e("WebSocketService", "消息解析失败", e) }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                webSocket = null
                if (reconnectAttempts < 10) {
                    reconnectAttempts++
                    Thread.sleep((reconnectAttempts * 3000).toLong())
                    connect(token)
                }
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                webSocket = null
                if (reconnectAttempts < 10) {
                    reconnectAttempts++
                    Thread.sleep((reconnectAttempts * 3000).toLong())
                    connect(token)
                }
            }
        })
    }

    override fun onDestroy() {
        webSocket?.close(1000, "服务停止")
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "后台服务", NotificationManager.IMPORTANCE_LOW))
        }
    }

    companion object {
        private const val CHANNEL_ID = "ws_service_channel"
        private const val NOTIFICATION_ID = 9999

        fun start(context: Context) {
            val repo = AuthRepository(context)
            val token = repo.getToken() ?: return
            val intent = Intent(context, WebSocketService::class.java).apply {
                putExtra("token", token)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WebSocketService::class.java))
        }
    }
}
