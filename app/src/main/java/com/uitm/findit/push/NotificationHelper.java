package com.uitm.findit.push;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;

import com.uitm.findit.R;
import com.uitm.findit.ui.ItemDetailActivity;
import com.uitm.findit.ui.NotificationsActivity;

/** Paparkan heads-up notification. */
public final class NotificationHelper {
    private static final String CHANNEL_ID = "findit_alerts";

    private NotificationHelper() { }

    public static void createChannel(Context context) {
        NotificationChannelCompat channel = new NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Find-It alerts")
                .setDescription("Claims, approvals and possible matches")
                .build();
        NotificationManagerCompat.from(context).createNotificationChannel(channel);
    }

    @SuppressLint("MissingPermission")
    public static void show(Context context, String title, String body, String itemId) {
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        if (!manager.areNotificationsEnabled()) return;

        Intent intent;
        if (itemId == null || itemId.isEmpty()) {
            intent = new Intent(context, NotificationsActivity.class);
        } else {
            intent = new Intent(context, ItemDetailActivity.class);
            intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, itemId);
        }
        int id = (int) (System.currentTimeMillis() & 0x7fffffff);
        PendingIntent pending = TaskStackBuilder.create(context)
                .addNextIntentWithParentStack(intent)
                .getPendingIntent(id, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        manager.notify(id, new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.primary))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build());
    }
}
