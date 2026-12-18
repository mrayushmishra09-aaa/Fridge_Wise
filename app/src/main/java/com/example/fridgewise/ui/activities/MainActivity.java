package com.example.fridgewise.ui.activities;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.ui.viewmodel.*;

import com.example.fridgewise.ui.fragments.HomeFragment;
import androidx.core.content.ContextCompat;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.example.fridgewise.util.IdentityNudgeWorker;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import androidx.core.splashscreen.SplashScreen;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 101;
    private static final Map<Integer, Integer> DESTINATION_TAB_MAP = new HashMap<>();

    static {
        DESTINATION_TAB_MAP.put(R.id.nav_home, R.id.nav_home);
        DESTINATION_TAB_MAP.put(R.id.globalSearchFragment, R.id.nav_home);

        DESTINATION_TAB_MAP.put(R.id.nav_inventory, R.id.nav_home);
        DESTINATION_TAB_MAP.put(R.id.addItemFragment, R.id.nav_home);

        DESTINATION_TAB_MAP.put(R.id.nav_memory, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.med_section, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.todoListFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.shoppingListFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.documentListFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.createSpaceFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.addSpaceItemFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.customSpaceInventoryFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.personalChamberFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.chamberDetailFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.medicineAddFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.addTodoFragment, R.id.nav_memory);
        DESTINATION_TAB_MAP.put(R.id.addDocumentFragment, R.id.nav_memory);

        DESTINATION_TAB_MAP.put(R.id.nav_streak, R.id.nav_streak);
        DESTINATION_TAB_MAP.put(R.id.nav_pfp, R.id.nav_pfp);
        DESTINATION_TAB_MAP.put(R.id.nav_ai_connector, R.id.nav_pfp);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);

        PreferenceManager prefManager = new PreferenceManager(this);
        if (prefManager.isFirstTimeLaunch()) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View securityOverlay = findViewById(R.id.securityOverlay);

        if (com.example.fridgewise.util.SecurityManager.getInstance(this).isBiometricEnabled()) {
            BiometricManager biometricManager = BiometricManager.from(this);
            if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS) {
                if (securityOverlay != null) {
                    securityOverlay.setVisibility(View.VISIBLE);
                }
                Executor executor = ContextCompat.getMainExecutor(this);
                BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        if (securityOverlay != null) {
                            securityOverlay.setVisibility(View.GONE);
                        }
                    }
                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        Toast.makeText(MainActivity.this, "Authentication required", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });

                BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("FridgeWise Security Lock")
                        .setSubtitle("Authenticate to access your kitchen assistant")
                        .setDeviceCredentialAllowed(true)
                        .build();

                biometricPrompt.authenticate(promptInfo);
            }
        }

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.fragmentContainerView2);
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController(bottomNavigationView, navController);

            // Ensure sub-destinations map to their parent bottom nav tab
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                Integer tabMenuId = DESTINATION_TAB_MAP.get(destination.getId());
                if (tabMenuId != null) {
                    MenuItem item = bottomNavigationView.getMenu().findItem(tabMenuId);
                    if (item != null && !item.isChecked()) {
                        item.setChecked(true);
                    }
                }
            });

            // Handle tab reselection: reset to tab root if in sub-destination
            bottomNavigationView.setOnItemReselectedListener(item -> {
                int itemId = item.getItemId();
                int currentDestId = navController.getCurrentDestination() != null ? navController.getCurrentDestination().getId() : -1;

                if (itemId == R.id.nav_memory && currentDestId != R.id.nav_memory) {
                    navController.popBackStack(R.id.nav_memory, false);
                } else if (itemId == R.id.nav_home && currentDestId != R.id.nav_home) {
                     navController.popBackStack(R.id.nav_home, false);
                } else if (itemId == R.id.nav_inventory && currentDestId != R.id.nav_inventory) {
                    navController.popBackStack(R.id.nav_inventory, false);
                } else if (itemId == R.id.nav_streak && currentDestId != R.id.nav_streak) {
                    navController.popBackStack(R.id.nav_streak, false);
                } else if (itemId == R.id.nav_pfp && currentDestId != R.id.nav_pfp) {
                    navController.popBackStack(R.id.nav_pfp, false);
                }
            });
        }

        // Set default fragment on first launch
        if (savedInstanceState == null) {
            handleIntent(getIntent());
        }

        // fixed extra spacing for bottom navigation and handle keyboard visibility
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            boolean isKeyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime()) || insets.getInsets(WindowInsetsCompat.Type.ime()).bottom > 0;

            if (bottomNavigationView != null) {
                bottomNavigationView.setVisibility(isKeyboardVisible ? View.GONE : View.VISIBLE);
            }

            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    0
            );

            return insets;
        });

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST_CODE);
            }
        }

        scheduleSmartCleanup();
        scheduleIdentityNudge();
    }

    private void scheduleIdentityNudge() {
        PeriodicWorkRequest nudgeRequest = new PeriodicWorkRequest.Builder(
                IdentityNudgeWorker.class, 2, TimeUnit.DAYS) // Nudge every 2 days
                .setInitialDelay(1, TimeUnit.DAYS) // Wait 1 day before first nudge
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "IdentityNudgeWork",
                ExistingPeriodicWorkPolicy.KEEP,
                nudgeRequest
        );
    }

    private void scheduleSmartCleanup() {
        PeriodicWorkRequest cleanupRequest = new PeriodicWorkRequest.Builder(
                CleanupWorker.class, 6, TimeUnit.HOURS)
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "SmartCleanupWork",
                ExistingPeriodicWorkPolicy.KEEP,
                cleanupRequest
        );
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        
        String target = intent.getStringExtra("target_fragment");
        if (target == null) {
            target = intent.getStringExtra("navigate_to");
        }
        
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.fragmentContainerView2);
        if (navHostFragment == null) return;
        NavController navController = navHostFragment.getNavController();

        if (target == null) return;

        switch (target.toUpperCase(Locale.ROOT)) {
            case "ATTENTION":
            case "ALERTS":
                navController.navigate(R.id.alertsFragment);
                break;
            case "MEDICINE":
                navController.navigate(R.id.med_section);
                break;
            case "TODO":
                navController.navigate(R.id.todoListFragment);
                break;
            case "FOOD":
                navController.navigate(R.id.nav_inventory);
                break;
            case "STREAK":
                navController.navigate(R.id.nav_streak);
                break;
            default:
                navController.navigate(R.id.nav_home);
                break;
        }
    }
}
