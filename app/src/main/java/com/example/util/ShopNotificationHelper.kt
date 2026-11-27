package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ShopNotificationHelper {
    const val CHANNEL_ORDERS = "shopsphere_orders"
    const val CHANNEL_UPDATES = "shopsphere_updates"

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val orderChannel = NotificationChannel(
                CHANNEL_ORDERS,
                "Orders & Parcel Tracking",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant receipts, tracking IDs, and Cash on Delivery shipment updates."
            }
            val updatesChannel = NotificationChannel(
                CHANNEL_UPDATES,
                "Deals, Reviews & Store Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Seasonal PKR deals, coupon alerts, and verified customer review updates."
            }
            manager.createNotificationChannel(orderChannel)
            manager.createNotificationChannel(updatesChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun showSystemNotification(
        context: Context,
        type: String,
        title: String,
        message: String,
        notificationId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureNotificationChannels(context)

        val channelId = if (type.equals("ORDER", ignoreCase = true)) CHANNEL_ORDERS else CHANNEL_UPDATES
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(
                if (channelId == CHANNEL_ORDERS) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        }.getOrDefault(false)
    }
}
