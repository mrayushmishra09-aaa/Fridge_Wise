package com.example.fridgewise.data;

import android.content.Context;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.fridgewise.model.MedicineEntity;
import com.example.fridgewise.model.TodoItem;
import com.example.fridgewise.util.NotificationHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class NotificationFollowUpWorker extends Worker {

    public NotificationFollowUpWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        int id = getInputData().getInt("id", 0);
        String type = getInputData().getString("type");
        String name = getInputData().getString("name");
        int iconRes = getInputData().getInt("iconRes", 0);

        AppDatabase db = AppDatabase.getInstance(context);

        boolean isPending = false;
        int actualItemId = getInputData().getInt("item_id_actual", 0);
        if (actualItemId == 0) {
            if ("MEDICINE".equals(type)) {
                actualItemId = Math.abs((id - 100000) % 200000);
            } else if ("TODO".equals(type)) {
                actualItemId = Math.abs((id - 300000) % 200000);
            } else if ("FOOD".equals(type)) {
                actualItemId = Math.abs((id - 500000) % 200000);
            } else if ("CUSTOM".equals(type) || "SPACE".equals(type)) {
                actualItemId = Math.abs((id - 700000) % 200000);
            } else {
                actualItemId = Math.abs((id - 900000) % 200000);
            }
        }

        if ("MEDICINE".equals(type)) {
            MedicineEntity med = db.medicineDao().getMedicineById(actualItemId);
            if (med != null) {
                String today = new SimpleDateFormat("d/M/yyyy", Locale.US).format(new Date());
                if (!today.equals(med.getLastTakenDate())) {
                    isPending = true;
                }
            }
        } else if ("TODO".equals(type)) {
            TodoItem todo = db.todoDao().getTodoById(actualItemId);
            if (todo != null && !todo.isCompleted()) {
                isPending = true;
            }
        }

        if (isPending) {
            String title = "Gentle Reminder: " + name;
            String message = "Just checking in - did you manage to " + 
                    ("MEDICINE".equals(type) ? "take your medicine?" : "finish this task?");
            
            NotificationHelper.showNotification(context, title, message, id + 500, iconRes, 
                    null, null, null, type, "group_followup", actualItemId);
        }

        return Result.success();
    }
}
