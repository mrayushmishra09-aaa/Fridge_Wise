package com.example.fridgewise.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.example.fridgewise.data.AppDatabase;
import com.example.fridgewise.model.ActivityRecord;
import com.example.fridgewise.model.CustomSpace;
import com.example.fridgewise.model.CustomSpaceItem;
import com.example.fridgewise.model.DocumentItem;
import com.example.fridgewise.model.FoodItem;
import com.example.fridgewise.model.MedicineEntity;
import com.example.fridgewise.model.NotificationInteraction;
import com.example.fridgewise.model.ShoppingItem;
import com.example.fridgewise.model.TodoItem;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.List;
import java.util.Map;

public class BackupManager {
    private static final String TAG = "BackupManager";
    private static final String PREF_NAME = "FridgeWisePrefs_Secure";

    public static class DatabaseBackup {
        public List<FoodItem> foodItems;
        public List<TodoItem> todoItems;
        public List<MedicineEntity> medicines;
        public List<ShoppingItem> shoppingItems;
        public List<DocumentItem> documents;
        public List<CustomSpace> customSpaces;
        public List<CustomSpaceItem> customSpaceItems;
        public List<ActivityRecord> activityRecords;
        public List<NotificationInteraction> notificationInteractions;
        public Map<String, Object> preferences;
    }

    public static String exportToJson(Context context) {
        try {
            AppDatabase db = AppDatabase.getInstance(context);
            DatabaseBackup backup = new DatabaseBackup();
            backup.foodItems = db.foodItemDao().getAllItems();
            backup.todoItems = db.todoDao().getAllTodos();
            backup.medicines = db.medicineDao().getAllMedicines();
            backup.shoppingItems = db.shoppingDao().getAllItems();
            backup.documents = db.documentDao().getAllDocuments();
            backup.customSpaces = db.customSpaceDao().getAllSpacesSync();
            backup.customSpaceItems = db.customSpaceDao().getAllCustomSpaceItemsSync();
            backup.activityRecords = db.activityDao().getAllActivities();
            backup.notificationInteractions = db.notificationInteractionDao().getAllInteractions();

            // Export SharedPreferences
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            Map<String, ?> allPrefs = prefs.getAll();
            if (allPrefs.isEmpty()) {
                // Try fallback prefs
                prefs = context.getSharedPreferences("FridgeWisePrefs_Fallback", Context.MODE_PRIVATE);
                allPrefs = prefs.getAll();
            }
            backup.preferences = (Map<String, Object>) allPrefs;

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            return gson.toJson(backup);
        } catch (Exception e) {
            Log.e(TAG, "Error exporting database and preferences", e);
            return null;
        }
    }

    public static boolean exportToFile(Context context, File destinationFile) {
        String json = exportToJson(context);
        if (json == null) return false;
        try (FileWriter writer = new FileWriter(destinationFile)) {
            writer.write(json);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error writing backup file", e);
            return false;
        }
    }

    public static boolean restoreFromFile(Context context, File sourceFile) {
        try (FileReader reader = new FileReader(sourceFile)) {
            Gson gson = new Gson();
            DatabaseBackup backup = gson.fromJson(reader, DatabaseBackup.class);
            AppDatabase db = AppDatabase.getInstance(context);
            return restoreBackup(context, db, backup);
        } catch (Exception e) {
            Log.e(TAG, "Error restoring backup", e);
            return false;
        }
    }

    public static boolean exportToUri(Context context, android.net.Uri uri) {
        String json = exportToJson(context);
        if (json == null) return false;
        try (java.io.OutputStream os = context.getContentResolver().openOutputStream(uri);
             java.io.OutputStreamWriter writer = new java.io.OutputStreamWriter(os)) {
            writer.write(json);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error writing backup to URI", e);
            return false;
        }
    }

    public static boolean restoreFromUri(Context context, android.net.Uri uri) {
        try (java.io.InputStream is = context.getContentResolver().openInputStream(uri);
             java.io.InputStreamReader reader = new java.io.InputStreamReader(is)) {
            Gson gson = new Gson();
            DatabaseBackup backup = gson.fromJson(reader, DatabaseBackup.class);
            AppDatabase db = AppDatabase.getInstance(context);
            return restoreBackup(context, db, backup);
        } catch (SecurityException e) {
            Log.e(TAG, "URI permission expired or cloud file offline", e);
            return false;
        } catch (Exception e) {
            Log.e(TAG, "Error restoring backup from URI", e);
            return false;
        }
    }

    private static boolean restoreBackup(Context context, AppDatabase db, DatabaseBackup backup) {
        if (backup == null) return false;
        try {
            db.runInTransaction(() -> {
                // 1. Clear existing database tables to prevent duplication (Replace instead of append)
                db.foodItemDao().deleteAll();
                db.todoDao().deleteAll();
                db.medicineDao().deleteAll();
                db.shoppingDao().deleteAll();
                db.documentDao().deleteAll();
                db.customSpaceDao().deleteAllItems();
                db.customSpaceDao().deleteAllSpaces();
                db.activityDao().clearAll();
                db.notificationInteractionDao().deleteAll();

                // 2. Insert restored records
                if (backup.foodItems != null) {
                    for (FoodItem item : backup.foodItems) {
                        item.setId(0);
                        db.foodItemDao().insert(item);
                    }
                }
                if (backup.todoItems != null) {
                    for (TodoItem item : backup.todoItems) {
                        item.setId(0);
                        db.todoDao().insert(item);
                    }
                }
                if (backup.medicines != null) {
                    for (MedicineEntity item : backup.medicines) {
                        item.setId(0);
                        db.medicineDao().insert(item);
                    }
                }
                if (backup.shoppingItems != null) {
                    for (ShoppingItem item : backup.shoppingItems) {
                        item.setId(0);
                        db.shoppingDao().insert(item);
                    }
                }
                if (backup.documents != null) {
                    for (DocumentItem item : backup.documents) {
                        item.setId(0);
                        db.documentDao().insert(item);
                    }
                }

                Map<Integer, Integer> spaceIdMap = new java.util.HashMap<>();
                if (backup.customSpaces != null) {
                    for (CustomSpace item : backup.customSpaces) {
                        int oldId = item.getId();
                        item.setId(0);
                        long newId = db.customSpaceDao().insertSpace(item);
                        spaceIdMap.put(oldId, (int) newId);
                    }
                }
                if (backup.customSpaceItems != null) {
                    for (CustomSpaceItem item : backup.customSpaceItems) {
                        item.setId(0);
                        Integer newSpaceId = spaceIdMap.get(item.getSpaceId());
                        if (newSpaceId != null) {
                            item.setSpaceId(newSpaceId);
                        }
                        db.customSpaceDao().insertItem(item);
                    }
                }
                if (backup.activityRecords != null) {
                    for (ActivityRecord item : backup.activityRecords) {
                        item.setId(0);
                        db.activityDao().insert(item);
                    }
                }
                if (backup.notificationInteractions != null) {
                    for (NotificationInteraction item : backup.notificationInteractions) {
                        item.setId(0);
                        db.notificationInteractionDao().insert(item);
                    }
                }
            });

            // 3. Restore preferences
            if (backup.preferences != null && !backup.preferences.isEmpty()) {
                SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit();
                editor.clear();
                for (Map.Entry<String, Object> entry : backup.preferences.entrySet()) {
                    Object val = entry.getValue();
                    String key = entry.getKey();
                    if (val instanceof Boolean) {
                        editor.putBoolean(key, (Boolean) val);
                    } else if (val instanceof String) {
                        editor.putString(key, (String) val);
                    } else if (val instanceof Integer) {
                        editor.putInt(key, ((Number) val).intValue());
                    } else if (val instanceof Long) {
                        editor.putLong(key, ((Number) val).longValue());
                    } else if (val instanceof Float) {
                        editor.putFloat(key, ((Number) val).floatValue());
                    }
                }
                editor.apply();
            }

            return true;
        } catch (Exception e) {
            Log.e(TAG, "Transaction failed during database restore", e);
            return false;
        }
    }
}
