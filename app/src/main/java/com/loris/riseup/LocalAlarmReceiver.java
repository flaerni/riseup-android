package com.loris.riseup;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.Notification;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import android.app.PendingIntent;

public class LocalAlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Trigger notification
        Intent snoozeIntent = new Intent(context, NotificationReceiver.class);
        PendingIntent actionIntent = PendingIntent.getBroadcast(context, 0, snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(context, RiseUpCall.CHANNEL_1_ID)
                .setSmallIcon(R.drawable.notification_vector)
                .setContentTitle("Alarm Ringing")
                .setContentText("Click button below to stop it :)")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .addAction(R.mipmap.ic_launcher, "Turn Lights Off", actionIntent)
                .build();

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        notificationManager.notify(1, notification);
        
        // Schedule cancellation after 35 minutes (hardcoded duration)
        long durationMs = 35 * 60 * 1000L;
        long cancelTime = System.currentTimeMillis() + durationMs;

        Intent cancelIntent = new Intent(context, CancelAlarmReceiver.class);
        PendingIntent cancelPendingIntent = PendingIntent.getBroadcast(context, 0, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        
        android.app.AlarmManager alarmManager = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cancelTime, cancelPendingIntent);
        }
    }
}
