package com.example.fridgewise.ui.bottomsheet;

import android.graphics.Color;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.fridgewise.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

public class SortFilterBottomSheet extends BottomSheetDialogFragment {

    public enum SortMode {
        AZ, ZA, NEWEST, PRIORITY
    }

    public interface OnSortAppliedListener {
        void onSortApplied(SortMode sortMode, String selectedLetter);
    }

    private OnSortAppliedListener listener;
    private SortMode currentMode = SortMode.AZ;
    private String currentLetter = "All";

    public static SortFilterBottomSheet newInstance(SortMode currentMode, String currentLetter, OnSortAppliedListener listener) {
        SortFilterBottomSheet sheet = new SortFilterBottomSheet();
        if (currentMode != null) sheet.currentMode = currentMode;
        if (currentLetter != null) sheet.currentLetter = currentLetter;
        sheet.listener = listener;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_sort_filter, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ChipGroup chipGroupSortOrder = view.findViewById(R.id.chipGroupSortOrder);
        Chip chipAz = view.findViewById(R.id.chipAz);
        Chip chipZa = view.findViewById(R.id.chipZa);
        Chip chipNewest = view.findViewById(R.id.chipNewest);
        Chip chipPriority = view.findViewById(R.id.chipPriority);

        if (currentMode == SortMode.ZA) chipZa.setChecked(true);
        else if (currentMode == SortMode.NEWEST) chipNewest.setChecked(true);
        else if (currentMode == SortMode.PRIORITY) chipPriority.setChecked(true);
        else chipAz.setChecked(true);

        LinearLayout llAlphabetContainer = view.findViewById(R.id.llAlphabetContainer);
        buildAlphabetChips(llAlphabetContainer);

        view.findViewById(R.id.btnResetSort).setOnClickListener(v -> {
            currentMode = SortMode.AZ;
            currentLetter = "All";
            chipAz.setChecked(true);
            buildAlphabetChips(llAlphabetContainer);
        });

        view.findViewById(R.id.btnApplySort).setOnClickListener(v -> {
            int checkedId = chipGroupSortOrder.getCheckedChipId();
            if (checkedId == R.id.chipZa) currentMode = SortMode.ZA;
            else if (checkedId == R.id.chipNewest) currentMode = SortMode.NEWEST;
            else if (checkedId == R.id.chipPriority) currentMode = SortMode.PRIORITY;
            else currentMode = SortMode.AZ;

            if (listener != null) {
                listener.onSortApplied(currentMode, currentLetter);
            }
            dismiss();
        });
    }

    private void buildAlphabetChips(LinearLayout container) {
        if (container == null) return;
        container.removeAllViews();

        String[] alphabets = new String[]{
            "All", "A", "B", "C", "D", "E", "F", "G", "H", "I",
            "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S",
            "T", "U", "V", "W", "X", "Y", "Z"
        };

        for (String letter : alphabets) {
            TextView tv = new TextView(getContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            float density = getResources().getDisplayMetrics().density;
            params.setMarginEnd((int) (8 * density));
            tv.setLayoutParams(params);

            tv.setText(letter);
            tv.setTextSize(13);
            tv.setPadding((int) (16 * density), (int) (8 * density), (int) (16 * density), (int) (8 * density));

            boolean isSelected = letter.equalsIgnoreCase(currentLetter);
            if (isSelected) {
                tv.setBackgroundResource(R.drawable.bg_chip_light_purple);
                tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.streak_chip_selected_text));
                tv.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tv.setBackgroundResource(R.drawable.bg_stat_pill);
                tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
                tv.setTypeface(null, android.graphics.Typeface.NORMAL);
            }

            tv.setOnClickListener(v -> {
                currentLetter = letter;
                buildAlphabetChips(container);
            });

            container.addView(tv);
        }
    }
}
