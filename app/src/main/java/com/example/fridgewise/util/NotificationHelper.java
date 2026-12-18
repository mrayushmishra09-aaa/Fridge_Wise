package com.example.fridgewise.util;

import com.example.fridgewise.R;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.RemoteViews;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.fridgewise.data.AppDatabase;
import com.example.fridgewise.data.PreferenceManager;
import com.example.fridgewise.model.TodoItem;
import com.example.fridgewise.ui.activities.MainActivity;

import java.util.List;
import java.util.Locale;

public class NotificationHelper {

    public static final String CHANNEL_ID = "expiry_alerts_channel";
    public static final String CHANNEL_REMINDERS = "reminders_channel";
    public static final String CHANNEL_GENERAL = "general_channel";
    public static final String CHANNEL_PINNED_STREAK = "pinned_streak_channel";

    public static final int PINNED_STREAK_NOTIFICATION_ID = 9999;

    public static final String ACTION_TAKE_DOSE = "com.example.fridgewise.ACTION_TAKE_DOSE";
    public static final String ACTION_ADD_TO_SHOPPING = "com.example.fridgewise.ACTION_ADD_TO_SHOPPING";
    public static final String ACTION_MARK_TODO_DONE = "com.example.fridgewise.ACTION_MARK_TODO_DONE";
    public static final String ACTION_DISMISSED = "com.example.fridgewise.ACTION_DISMISSED";
    public static final String ACTION_SNOOZE = "com.example.fridgewise.ACTION_SNOOZE";

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager == null) return;

            // 1. Reminders Channel (High Importance - Sound/Vibrate)
            NotificationChannel reminderChannel = new NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            reminderChannel.setDescription("Medicine and Task reminders");
            notificationManager.createNotificationChannel(reminderChannel);

            // 2. General Channel (Default Importance)
            NotificationChannel generalChannel = new NotificationChannel(
                    CHANNEL_GENERAL,
                    "General Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            generalChannel.setDescription("Food expiry and stock alerts");
            notificationManager.createNotificationChannel(generalChannel);

            // 3. Pinned Streak Channel (Low Importance - Silent, Sticky)
            NotificationChannel pinnedStreakChannel = new NotificationChannel(
                    CHANNEL_PINNED_STREAK,
                    "Pinned Streak Tracker",
                    NotificationManager.IMPORTANCE_LOW
            );
            pinnedStreakChannel.setDescription("Ongoing streak tracker notification");
            notificationManager.createNotificationChannel(pinnedStreakChannel);
            
            // Cleanup old channel if necessary
            notificationManager.deleteNotificationChannel(CHANNEL_ID);
        }
    }

    public static void showNotification(Context context, String title, String message, int notificationId, int iconResId, 
                                        Intent actionIntent, String actionText, PendingIntent contentIntent, 
                                        String actionType, String groupKey, int actualItemId) {
        
        String channelId = ("MEDICINE".equals(actionType) || "TODO".equals(actionType)) ? CHANNEL_REMINDERS : CHANNEL_GENERAL;

        // Create Dismiss Intent
        Intent dismissIntent = new Intent(context, NotificationReceiver.class);
        dismissIntent.setAction(ACTION_DISMISSED);
        dismissIntent.putExtra("id", notificationId);
        dismissIntent.putExtra("actionType", actionType);
        dismissIntent.putExtra("item_id_actual", actualItemId);
        
        PendingIntent deletePendingIntent = PendingIntent.getBroadcast(context, notificationId, dismissIntent, 
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.notify_img)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setDeleteIntent(deletePendingIntent)
                .setContentIntent(contentIntent);

        if (groupKey != null) {
            builder.setGroup(groupKey);
        }

        // Add action button if provided
        if (actionIntent != null && actionText != null) {
            PendingIntent actionPendingIntent = PendingIntent.getBroadcast(context, notificationId, actionIntent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            builder.addAction(0, actionText, actionPendingIntent);
        }

        // Add Snooze button for Medicine and Todos
        if ("MEDICINE".equals(actionType) || "TODO".equals(actionType)) {
            Intent snoozeIntent = new Intent(context, NotificationReceiver.class);
            snoozeIntent.setAction(ACTION_SNOOZE);
            snoozeIntent.putExtra("id", notificationId);
            snoozeIntent.putExtra("actionType", actionType);
            snoozeIntent.putExtra("item_id_actual", actualItemId);
            snoozeIntent.putExtra("title", title);
            snoozeIntent.putExtra("message", message);
            snoozeIntent.putExtra("iconResId", iconResId);
            snoozeIntent.putExtra("groupKey", groupKey);
            
            PendingIntent snoozePendingIntent = PendingIntent.getBroadcast(context, notificationId + 1000, snoozeIntent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            builder.addAction(R.drawable.notify_img, "Snooze (30m)", snoozePendingIntent);
        }

        // If a specific category icon is provided, show it as the large icon
        if (iconResId != 0) {
            try {
                Bitmap bitmap = BitmapFactory.decodeResource(context.getResources(), iconResId);
                if (bitmap != null) {
                    builder.setLargeIcon(bitmap);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        try {
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }
    public static void scheduleNotification(Context context, long timeInMillis, String title, String message, int id, int iconResId, String actionType, Bundle extras, String groupKey) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, NotificationReceiver.class);
        intent.putExtra("title", title);
        intent.putExtra("message", message);
        intent.putExtra("id", id);
        intent.putExtra("iconResId", iconResId);
        intent.putExtra("actionType", actionType);
        intent.putExtra("groupKey", groupKey);
        if (extras != null) {
            intent.putExtras(extras);
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, id, intent, flags);

        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                // Fallback to non-exact alarm if permission not granted on API 31+
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent);
                Log.d("NotificationHelper", "Permission not granted for exact alarms, using setAndAllowWhileIdle instead.");
            } else {
                // For API < 31 or if permission is granted on API 31+
                // minSdk is 24 (Nougat), so setExactAndAllowWhileIdle (API 23+) is always available
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent);
            }
            Log.d("NotificationHelper", "Scheduled notification for: " + timeInMillis);
        }
    }

    public static void cancelNotification(Context context, int id) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, NotificationReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, id, intent, flags);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
        
        // Also cancel the notification if it's currently showing
        NotificationManagerCompat.from(context).cancel(id);
    }

    public static int generateId(String type, int itemId) {
        int base;
        if ("MEDICINE".equals(type)) base = 100000;
        else if ("TODO".equals(type)) base = 300000;
        else if ("FOOD".equals(type)) base = 500000;
        else if ("CUSTOM".equals(type) || "SPACE".equals(type)) base = 700000;
        else base = 900000;
        return base + (Math.abs(itemId) % 200000);
    }

    public static void updatePinnedStreakNotification(Context context) {
        if (context == null) return;
        Context appContext = context.getApplicationContext();

        AppExecutor.newSingleThreadExecutor().execute(() -> {
            PreferenceManager prefManager = new PreferenceManager(appContext);
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(appContext);

            if (!prefManager.isPinNotificationEnabled()) {
                notificationManager.cancel(PINNED_STREAK_NOTIFICATION_ID);
                return;
            }

            // Ensure channel exists
            createNotificationChannel(appContext);

            // Fetch live streak & task stats
            int streakDays = prefManager.getStreakCount();
            AppDatabase db = AppDatabase.getInstance(appContext);
            List<TodoItem> allTodos = db.todoDao().getAllTodos();

            int total = 0;
            int completed = 0;
            if (allTodos != null) {
                for (TodoItem task : allTodos) {
                    if (task.isCountTowardsStreak()) {
                        total++;
                        if (task.isCompleted()) {
                            completed++;
                        }
                    }
                }
            }

            int percent = total > 0 ? (completed * 100) / total : 0;
            String titleText = String.format(Locale.getDefault(), "🔥 %d Day Streak Active", streakDays);
            String messageText = String.format(Locale.getDefault(), "You're on fire! %d of %d tasks completed today.", completed, total);
            String percentText = String.format(Locale.getDefault(), "%d%%", percent);

            // Intent to navigate directly to Streak screen in MainActivity
            Intent intent = new Intent(appContext, MainActivity.class);
            intent.putExtra("navigate_to", "streak");
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pendingIntent = PendingIntent.getActivity(appContext, PINNED_STREAK_NOTIFICATION_ID, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            // Inflate Custom RemoteViews
            RemoteViews remoteViews = new RemoteViews(appContext.getPackageName(), R.layout.notification_pinned_streak);
            remoteViews.setTextViewText(R.id.tvNotifyStreakTitle, titleText);
            remoteViews.setTextViewText(R.id.tvNotifyMessage, messageText);
            remoteViews.setTextViewText(R.id.tvNotifyPercentBadge, percentText);
            remoteViews.setProgressBar(R.id.pbNotifyStreak, 100, percent, false);

            NotificationCompat.Builder builder = new NotificationCompat.Builder(appContext, CHANNEL_PINNED_STREAK)
                    .setSmallIcon(R.drawable.notify_img)
                    .setCustomContentView(remoteViews)
                    .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setContentIntent(pendingIntent);

            try {
                notificationManager.notify(PINNED_STREAK_NOTIFICATION_ID, builder.build());
            } catch (SecurityException e) {
                e.printStackTrace();
            }
        });
    }
}
