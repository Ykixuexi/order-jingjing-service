package com.example.ordersystem.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.ordersystem.MainActivity

object NotificationHelper {
    private const val CHANNEL_ORDER = "order_channel"
    private const val CHANNEL_CHEF = "chef_channel"
    private var NOTIFY_ID = 1000

    fun init(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ORDER, "订单通知", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "订单状态变更通知"
            })
            nm.createNotificationChannel(NotificationChannel(CHANNEL_CHEF, "新订单通知", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "新订单实时通知"
            })
        }
    }

    fun notifyNewOrder(context: Context, orderId: Int, items: String, total: Double, note: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val contentText = buildString {
            append("¥${String.format("%.2f", total)}  $items")
            if (note.isNotEmpty()) append("\n备注: $note")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_CHEF)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("新订单 #$orderId")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFY_ID++, notification)
    }

    fun notifyOrderCompleted(context: Context, orderId: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(context, CHANNEL_ORDER)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("订单已完成")
            .setContentText("订单 #$orderId 已制作完成，请取餐")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFY_ID++, notification)
    }
}
