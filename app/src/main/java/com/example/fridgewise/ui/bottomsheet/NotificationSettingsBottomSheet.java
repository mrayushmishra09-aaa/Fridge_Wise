package com.example.fridgewise.ui.bottomsheet;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;

import com.example.fridgewise.R;
import com.example.fridgewise.data.PreferenceManager;
import com.example.fridgewise.util.PermissionManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;

import java.util.Locale;

public class NotificationSettingsBottomSheet extends BottomSheetDialogFragment {

    private PreferenceManager prefManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_notification_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefManager = new PreferenceManager(requireContext());

        View cardExactAlarmWarning = view.findViewById(R.id.cardExactAlarmWarning);
        View btnGrantExactAlarm = view.findViewById(R.id.btnGrantExactAlarm);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !PermissionManager.canScheduleExactAlarms(requireContext())) {
            if (cardExactAlarmWarning != null) cardExactAlarmWarning.setVisibility(View.VISIBLE);
            if (btnGrantExactAlarm != null) {
                btnGrantExactAlarm.setOnClickListener(v -> {
                    try {
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        intent.setData(android.net.Uri.parse("package:" + requireContext().getPackageName()));
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(requireContext(), "Opening System Settings...", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        } else if (cardExactAlarmWarning != null) {
            cardExactAlarmWarning.setVisibility(View.GONE);
        }

        SwitchCompat swExpiry = view.findViewById(R.id.switchExpiryNotif);
        SwitchCompat swGrocery = view.findViewById(R.id.switchGroceryNotif);
        SwitchCompat swInsights = view.findViewById(R.id.switchInsightsNotif);
        Slider sliderThreshold = view.findViewById(R.id.sliderExpiryThreshold);
        TextView tvThresholdLabel = view.findViewById(R.id.tvExpiryThresholdLabel);
        MaterialButton btnDone = view.findViewById(R.id.btnDoneNotif);

        // Set initial states
        swExpiry.setChecked(prefManager.isNotifExpiryEnabled());
        swGrocery.setChecked(prefManager.isNotifGroceryEnabled());
        swInsights.setChecked(prefManager.isSmartFollowUpEnabled());
        
        int currentThreshold = prefManager.getDefaultExpiryThresholdDays();
        sliderThreshold.setValue(currentThreshold);
        tvThresholdLabel.setText(String.format(Locale.getDefault(), "Notify %d days before expiry", currentThreshold));

        sliderThreshold.addOnChangeListener((slider, value, fromUser) -> {
            int days = (int) value;
            tvThresholdLabel.setText(String.format(Locale.getDefault(), "Notify %d days before expiry", days));
        });

        btnDone.setOnClickListener(v -> {
            prefManager.setNotifExpiryEnabled(swExpiry.isChecked());
            prefManager.setNotifGroceryEnabled(swGrocery.isChecked());
            prefManager.setSmartFollowUpEnabled(swInsights.isChecked());
            prefManager.setDefaultExpiryThresholdDays((int) sliderThreshold.getValue());
            dismiss();
        });
    }
}
