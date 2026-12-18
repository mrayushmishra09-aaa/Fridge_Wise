package com.example.fridgewise.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.fridgewise.model.ActivityRecord;
import com.example.fridgewise.model.CustomSpace;
import com.example.fridgewise.model.CustomSpaceItem;
import com.example.fridgewise.model.DocumentItem;
import com.example.fridgewise.model.FoodItem;
import com.example.fridgewise.model.MedicineEntity;
import com.example.fridgewise.model.NotificationInteraction;
import com.example.fridgewise.model.ShoppingItem;
import com.example.fridgewise.model.TodoItem;

@Database(entities = {FoodItem.class, TodoItem.class, MedicineEntity.class, ShoppingItem.class, DocumentItem.class, CustomSpace.class, CustomSpaceItem.class, ActivityRecord.class, NotificationInteraction.class}, version = 27, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract FoodItemDao foodItemDao();
    public abstract TodoDao todoDao();
    public abstract MedicineDao medicineDao();
    public abstract ShoppingDao shoppingDao();
    public abstract DocumentDao documentDao();
    public abstract CustomSpaceDao customSpaceDao();
    public abstract ActivityDao activityDao();
    public abstract NotificationInteractionDao notificationInteractionDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "fridge_database")
                            .addMigrations(MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    static final Migration MIGRATION_17_18 = new Migration(17, 18) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE food_items ADD COLUMN expiryTimestamp INTEGER NOT NULL DEFAULT 0");
        }
    };

    static final Migration MIGRATION_18_19 = new Migration(18, 19) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE food_items ADD COLUMN barcode TEXT");
        }
    };

    static final Migration MIGRATION_19_20 = new Migration(19, 20) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // No schema changes between 19 and 20 (safe additive migration path)
        }
    };

    static final Migration MIGRATION_20_21 = new Migration(20, 21) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // No schema changes between 20 and 21 (safe additive migration path)
        }
    };

    static final Migration MIGRATION_21_22 = new Migration(21, 22) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE shopping_items ADD COLUMN price REAL NOT NULL DEFAULT 0.0");
        }
    };

    static final Migration MIGRATION_22_23 = new Migration(22, 23) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE custom_space_items ADD COLUMN isClockAlarmEnabled INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE custom_space_items ADD COLUMN preNotificationOffsetMinutes INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE custom_space_items ADD COLUMN postNotificationOffsetMinutes INTEGER NOT NULL DEFAULT 0");
        }
    };

    static final Migration MIGRATION_23_24 = new Migration(23, 24) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN isProtected INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN pinHash TEXT");
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN pinSalt TEXT");
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN protectionType TEXT DEFAULT 'NONE'");
        }
    };

    static final Migration MIGRATION_24_25 = new Migration(24, 25) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN chamberId INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE custom_spaces ADD COLUMN isChamber INTEGER NOT NULL DEFAULT 1");
        }
    };

    static final Migration MIGRATION_25_26 = new Migration(25, 26) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE todo_items ADD COLUMN spaceName TEXT DEFAULT 'General'");
            database.execSQL("ALTER TABLE todo_items ADD COLUMN countTowardsStreak INTEGER NOT NULL DEFAULT 1");
        }
    };

    static final Migration MIGRATION_26_27 = new Migration(26, 27) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE INDEX IF NOT EXISTS index_custom_spaces_chamberId ON custom_spaces(chamberId)");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_custom_spaces_isChamber ON custom_spaces(isChamber)");
        }
    };
}
