package com.example.fridgewise.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.fridgewise.data.RescheduleRemindersWorker;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Device rebooted, enqueuing post-boot reminder rescheduling via WorkManager...");
            OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(RescheduleRemindersWorker.class).build();
            WorkManager.getInstance(context).enqueue(workRequest);
        }
    }
}
