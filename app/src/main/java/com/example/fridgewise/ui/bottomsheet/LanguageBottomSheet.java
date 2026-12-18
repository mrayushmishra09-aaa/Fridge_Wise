package com.example.fridgewise.ui.bottomsheet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.example.fridgewise.R;
import com.example.fridgewise.data.PreferenceManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;

public class LanguageBottomSheet extends BottomSheetDialogFragment {

    private PreferenceManager prefManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_language, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefManager = new PreferenceManager(requireContext());

        RadioButton rbEnglish = view.findViewById(R.id.rbEnglish);
        RadioButton rbSpanish = view.findViewById(R.id.rbSpanish);
        RadioButton rbFrench = view.findViewById(R.id.rbFrench);
        RadioButton rbGerman = view.findViewById(R.id.rbGerman);
        RadioButton rbHindi = view.findViewById(R.id.rbHindi);
        RadioButton rbChinese = view.findViewById(R.id.rbChinese);
        RadioButton rbJapanese = view.findViewById(R.id.rbJapanese);
        RadioButton rbPortuguese = view.findViewById(R.id.rbPortuguese);
        MaterialButton btnApply = view.findViewById(R.id.btnApplyLanguage);

        String currentLang = prefManager.getLanguage();
        if (currentLang.equals("es")) rbSpanish.setChecked(true);
        else if (currentLang.equals("fr")) rbFrench.setChecked(true);
        else if (currentLang.equals("de")) rbGerman.setChecked(true);
        else if (currentLang.equals("hi")) rbHindi.setChecked(true);
        else if (currentLang.equals("zh")) rbChinese.setChecked(true);
        else if (currentLang.equals("ja")) rbJapanese.setChecked(true);
        else if (currentLang.equals("pt")) rbPortuguese.setChecked(true);
        else rbEnglish.setChecked(true);

        btnApply.setOnClickListener(v -> {
            String selectedLang = "en";
            if (rbSpanish.isChecked()) selectedLang = "es";
            else if (rbFrench.isChecked()) selectedLang = "fr";
            else if (rbGerman.isChecked()) selectedLang = "de";
            else if (rbHindi.isChecked()) selectedLang = "hi";
            else if (rbChinese.isChecked()) selectedLang = "zh";
            else if (rbJapanese.isChecked()) selectedLang = "ja";
            else if (rbPortuguese.isChecked()) selectedLang = "pt";

            prefManager.setLanguage(selectedLang);
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selectedLang));
            dismiss();
        });
    }
}
