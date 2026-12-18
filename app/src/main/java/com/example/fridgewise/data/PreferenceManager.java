package com.example.fridgewise.data;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import android.util.Log;

public class PreferenceManager {
    private static final String TAG = "PreferenceManager";
    private static final String PREF_NAME = "FridgeWisePrefs_Secure";
    private static final String KEY_IS_FIRST_TIME = "isFirstTimeLaunch";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_IS_GUEST = "isGuest";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_USER_EMAIL = "userEmail";
    private static final String KEY_USER_DOB = "userDOB";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_AUTH_PROVIDER = "authProvider"; // "GOOGLE" or "GUEST"
    private static final String KEY_PROFILE_IMAGE_URI = "profileImageUri";
    private static final String KEY_APP_THEME = "appTheme"; // 0: System, 1: Light, 2: Dark
    private static final String KEY_APP_LANGUAGE = "appLanguage";
    private static final String KEY_NOTIF_EXPIRY = "notifExpiry";
    private static final String KEY_NOTIF_GROCERY = "notifGrocery";
    private static final String KEY_SMART_FOLLOWUP = "smartFollowUp";
    private static final String KEY_ADVANCE_EXPIRY = "advanceExpiry";
    private static final String KEY_AUTO_DELETE_EXPIRED = "autoDeleteExpired";
    private static final String KEY_AUTO_CLEAR_COMPLETED = "autoClearCompleted";
    private static final String KEY_QUIET_HOURS_ENABLED = "quietHoursEnabled";
    private static final String KEY_QUIET_HOURS_START = "quietHoursStart"; // Hour of day 0-23
    private static final String KEY_QUIET_HOURS_END = "quietHoursEnd";   // Hour of day 0-23
    private static final String KEY_STREAK_COUNT = "streakCount";
    private static final String KEY_LAST_STREAK_DATE = "lastStreakDate";
    private static final String KEY_PIN_NOTIFICATION = "pinNotification";
    private static final String KEY_FLOATING_BUBBLE = "floatingBubble";
    private static final String KEY_DAILY_TASK_TARGET = "dailyTaskTarget";
    private static final String KEY_HEATMAP_DATA = "heatmapData";
    private static final String KEY_BIOMETRIC_LOCK = "biometricLock";
    private static final String KEY_EXPIRY_THRESHOLD = "expiryThreshold";
    private static final String KEY_HAPTIC_FEEDBACK = "hapticFeedback";
    private static final String KEY_CUSTOM_SPACE_VIEW_MODE = "customSpaceViewMode";
    private static final String KEY_PINNED_ATTENTION_IDS = "pinnedAttentionIds";

    private SharedPreferences pref;
    private SharedPreferences.Editor editor;

    public PreferenceManager(Context context) {
        Context appContext = context.getApplicationContext();
        try {
            pref = createEncryptedPrefs(appContext);
        } catch (Exception e) {
            Log.e(TAG, "KeyStore error during EncryptedSharedPreferences init, attempting secure recreation...", e);
            try {
                appContext.deleteSharedPreferences(PREF_NAME);
                pref = createEncryptedPrefs(appContext);
            } catch (Exception ex) {
                Log.e(TAG, "Fatal: Unable to initialize EncryptedSharedPreferences securely", ex);
                throw new SecurityException("Failed to initialize encrypted preferences securely. Aborting plaintext fallback.", ex);
            }
        }
        editor = pref.edit();
    }

    private SharedPreferences createEncryptedPrefs(Context appContext) throws Exception {
        MasterKey masterKey = new MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();

        return EncryptedSharedPreferences.create(
                appContext,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }

    public void setFirstTimeLaunch(boolean isFirstTime) {
        if (editor != null) {
            editor.putBoolean(KEY_IS_FIRST_TIME, isFirstTime);
            editor.apply();
        }
    }

    public boolean isFirstTimeLaunch() {
        return pref.getBoolean(KEY_IS_FIRST_TIME, true);
    }

    public void setLoggedIn(boolean isLoggedIn) {
        if (editor != null) {
            editor.putBoolean(KEY_IS_LOGGED_IN, isLoggedIn);
            editor.apply();
        }
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public void setGuest(boolean isGuest) {
        if (editor != null) {
            editor.putBoolean(KEY_IS_GUEST, isGuest);
            editor.apply();
        }
    }

    public boolean isGuest() {
        return pref.getBoolean(KEY_IS_GUEST, false);
    }

    public void setUserName(String name) {
        if (editor != null) {
            editor.putString(KEY_USER_NAME, name);
            editor.apply();
        }
    }

    public String getUserName() {
        return pref.getString(KEY_USER_NAME, "User");
    }

    public void setUserEmail(String email) {
        if (editor != null) {
            editor.putString(KEY_USER_EMAIL, email);
            editor.apply();
        }
    }

    public String getUserEmail() {
        return pref.getString(KEY_USER_EMAIL, "user@email.com");
    }

    public void setUserDOB(String dob) {
        if (editor != null) {
            editor.putString(KEY_USER_DOB, dob);
            editor.apply();
        }
    }

    public String getUserDOB() {
        return pref.getString(KEY_USER_DOB, "Not Set");
    }

    public void setUserId(String userId) {
        if (editor != null) {
            editor.putString(KEY_USER_ID, userId);
            editor.apply();
        }
    }

    public String getUserId() {
        return pref.getString(KEY_USER_ID, null);
    }

    public void setAuthProvider(String provider) {
        if (editor != null) {
            editor.putString(KEY_AUTH_PROVIDER, provider);
            editor.apply();
        }
    }

    public String getAuthProvider() {
        return pref.getString(KEY_AUTH_PROVIDER, null);
    }

    public void setProfileImageUri(String uri) {
        if (editor != null) {
            editor.putString(KEY_PROFILE_IMAGE_URI, uri);
            editor.apply();
        }
    }

    public String getProfileImageUri() {
        return pref.getString(KEY_PROFILE_IMAGE_URI, null);
    }

    public void setSmartFollowUpEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_SMART_FOLLOWUP, enabled);
            editor.apply();
        }
    }

    public boolean isSmartFollowUpEnabled() {
        return pref.getBoolean(KEY_SMART_FOLLOWUP, true);
    }

    public void setAdvanceExpiryEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_ADVANCE_EXPIRY, enabled);
            editor.apply();
        }
    }

    public boolean isAdvanceExpiryEnabled() {
        return pref.getBoolean(KEY_ADVANCE_EXPIRY, true);
    }

    public void setAppTheme(int theme) {
        if (editor != null) {
            editor.putInt(KEY_APP_THEME, theme);
            editor.apply();
        }
    }

    public int getAppTheme() {
        return pref.getInt(KEY_APP_THEME, 0); // Default to System
    }

    public void setLanguage(String languageCode) {
        if (editor != null) {
            editor.putString(KEY_APP_LANGUAGE, languageCode);
            editor.apply();
        }
    }

    public String getLanguage() {
        return pref.getString(KEY_APP_LANGUAGE, "en");
    }

    public void setPersonalSpaceColor(int color) {
        if (editor != null) {
            editor.putInt("personalSpaceColor", color);
            editor.apply();
        }
    }

    public int getPersonalSpaceColor() {
        return pref.getInt("personalSpaceColor", 0);
    }

    public void setNotifExpiryEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_NOTIF_EXPIRY, enabled);
            editor.apply();
        }
    }

    public boolean isNotifExpiryEnabled() {
        return pref.getBoolean(KEY_NOTIF_EXPIRY, true);
    }

    public void setNotifGroceryEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_NOTIF_GROCERY, enabled);
            editor.apply();
        }
    }

    public boolean isNotifGroceryEnabled() {
        return pref.getBoolean(KEY_NOTIF_GROCERY, true);
    }

    public void setAutoDeleteExpired(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_AUTO_DELETE_EXPIRED, enabled);
            editor.apply();
        }
    }

    public boolean isAutoDeleteExpired() {
        return pref.getBoolean(KEY_AUTO_DELETE_EXPIRED, false);
    }

    public void setAutoClearCompleted(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_AUTO_CLEAR_COMPLETED, enabled);
            editor.apply();
        }
    }

    public boolean isAutoClearCompleted() {
        return pref.getBoolean(KEY_AUTO_CLEAR_COMPLETED, false);
    }

    public void setQuietHoursEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_QUIET_HOURS_ENABLED, enabled);
            editor.apply();
        }
    }

    public boolean isQuietHoursEnabled() {
        return pref.getBoolean(KEY_QUIET_HOURS_ENABLED, true);
    }

    public void setQuietHoursStart(int hour) {
        if (editor != null) {
            editor.putInt(KEY_QUIET_HOURS_START, hour);
            editor.apply();
        }
    }

    public int getQuietHoursStart() {
        return pref.getInt(KEY_QUIET_HOURS_START, 22); // Default 10 PM
    }

    public void setQuietHoursEnd(int hour) {
        if (editor != null) {
            editor.putInt(KEY_QUIET_HOURS_END, hour);
            editor.apply();
        }
    }

    public int getQuietHoursEnd() {
        return pref.getInt(KEY_QUIET_HOURS_END, 7); // Default 7 AM
    }

    public void setStreakCount(int count) {
        if (editor != null) {
            editor.putInt(KEY_STREAK_COUNT, count);
            editor.apply();
        }
    }

    public int getStreakCount() {
        return pref.getInt(KEY_STREAK_COUNT, 7); // Default 7 for initial experience
    }

    public void setLastStreakDate(String date) {
        if (editor != null) {
            editor.putString(KEY_LAST_STREAK_DATE, date);
            editor.apply();
        }
    }

    public String getLastStreakDate() {
        return pref.getString(KEY_LAST_STREAK_DATE, "");
    }

    public void setPinNotificationEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_PIN_NOTIFICATION, enabled);
            editor.apply();
        }
    }

    public boolean isPinNotificationEnabled() {
        return pref.getBoolean(KEY_PIN_NOTIFICATION, true);
    }

    public void setFloatingBubbleEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_FLOATING_BUBBLE, enabled);
            editor.apply();
        }
    }

    public boolean isFloatingBubbleEnabled() {
        return pref.getBoolean(KEY_FLOATING_BUBBLE, false);
    }

    public void setDailyTaskTarget(int target) {
        if (editor != null) {
            editor.putInt(KEY_DAILY_TASK_TARGET, target);
            editor.apply();
        }
    }

    public int getDailyTaskTarget() {
        return pref.getInt(KEY_DAILY_TASK_TARGET, 5); // Default 5 tasks
    }

    public void setHeatmapData(String json) {
        if (editor != null) {
            editor.putString(KEY_HEATMAP_DATA, json);
            editor.apply();
        }
    }

    public String getHeatmapData() {
        return pref.getString(KEY_HEATMAP_DATA, "");
    }

    public void setBiometricLockEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_BIOMETRIC_LOCK, enabled);
            editor.apply();
        }
    }

    public boolean isBiometricLockEnabled() {
        return pref.getBoolean(KEY_BIOMETRIC_LOCK, false);
    }

    public void setDefaultExpiryThresholdDays(int days) {
        if (editor != null) {
            editor.putInt(KEY_EXPIRY_THRESHOLD, days);
            editor.apply();
        }
    }

    public int getDefaultExpiryThresholdDays() {
        return pref.getInt(KEY_EXPIRY_THRESHOLD, 3);
    }

    public void setHapticFeedbackEnabled(boolean enabled) {
        if (editor != null) {
            editor.putBoolean(KEY_HAPTIC_FEEDBACK, enabled);
            editor.apply();
        }
    }

    public boolean isHapticFeedbackEnabled() {
        return pref.getBoolean(KEY_HAPTIC_FEEDBACK, true);
    }

    public void setCustomSpaceViewMode(String mode) {
        if (editor != null) {
            editor.putString(KEY_CUSTOM_SPACE_VIEW_MODE, mode);
            editor.apply();
        }
    }

    public String getCustomSpaceViewMode() {
        return pref.getString(KEY_CUSTOM_SPACE_VIEW_MODE, "LIST");
    }

    public void setTipDismissed(boolean dismissed) {
        if (editor != null) {
            editor.putBoolean("tipDismissed", dismissed);
            editor.apply();
        }
    }

    public boolean isTipDismissed() {
        return pref.getBoolean("tipDismissed", false);
    }

    public void clearAll() {
        if (editor != null) {
            editor.clear();
            editor.apply();
        }
    }

    public java.util.Set<String> getPinnedAttentionIds() {
        return pref.getStringSet(KEY_PINNED_ATTENTION_IDS, new java.util.HashSet<>());
    }

    public void setPinnedAttentionIds(java.util.Set<String> ids) {
        if (editor != null) {
            editor.putStringSet(KEY_PINNED_ATTENTION_IDS, ids);
            editor.apply();
        }
    }

    public void toggleAttentionPin(String id) {
        java.util.Set<String> ids = new java.util.HashSet<>(getPinnedAttentionIds());
        if (ids.contains(id)) {
            ids.remove(id);
        } else {
            ids.add(id);
        }
        setPinnedAttentionIds(ids);
    }
}
