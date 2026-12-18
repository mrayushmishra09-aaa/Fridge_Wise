package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.SecurityManager;
import com.example.fridgewise.ui.viewmodel.*;
import com.example.fridgewise.ui.activities.*;
import com.example.fridgewise.ui.bottomsheet.*;
import com.example.fridgewise.ui.dialog.*;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputLayout;
import androidx.appcompat.widget.SwitchCompat;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.transition.TransitionManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import java.util.concurrent.Executors;

public class CreateSpaceFragment extends Fragment {

    private EditText etName;
    private TextView tvNameCount;
    private ImageView ivSelectedIcon, ivCustomPhoto, ivAdvancedChevron;
    private MaterialCardView layoutAdvanced;
    private View btnOptCheckbox, btnOptReminder, btnOptNotes, btnOptQuantity, btnOptDate, btnOptAttachments, btnOptStreak, btnOptBarcode, btnOptQuickInput;
    private MaterialCardView cardOptCheckbox, cardOptReminder, cardOptNotes, cardOptQuantity, cardOptDate, cardOptAttachments, cardOptStreak, cardOptBarcode, cardOptQuickInput;
    private boolean hasCheckbox, hasReminder, hasNotes, hasQuantity, hasDate, hasAttachments, hasBarcode, hasQuickInput, isStreakEnabled = true;
    private Spinner spinnerAutoRemove;
    private SwitchCompat switchProtectedSpace, switchHiddenSpace;
    private TextInputLayout tilSpaceName;
    private int selectedIconRes = R.drawable.round_camera_alt_24;
    private int selectedColor = Color.parseColor("#2D6A4F"); // Default Green
    private String customImageUri = null;
    private CustomSpace editingSpace = null;
    private int parentChamberId = 0;



    private final String[] availableColors = {
        "#2D6A4F", // Green
        "#4A90E2", // Blue
        "#7B61FF", // Purple
        "#A061FF", // Light Purple
        "#FF6B6B", // Red/Pink
        "#FFB347", // Orange
        "#4ECDC4"  // Cyan
    };

    public static CreateSpaceFragment newInstance(CustomSpace space) {
        CreateSpaceFragment fragment = new CreateSpaceFragment();
        if (space != null) {
            Bundle args = new Bundle();
            args.putSerializable("custom_space", space);
            fragment.setArguments(args);
        }
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_create_space, container, false);

        if (getArguments() != null) {
            if (getArguments().containsKey("custom_space")) {
                editingSpace = (CustomSpace) getArguments().getSerializable("custom_space");
            }
            if (getArguments().containsKey("chamber_id")) {
                parentChamberId = getArguments().getInt("chamber_id", 0);
            }
        }

        initializeViews(view);
        setupQuickTemplates(view);
        setupIconPicker(view);
        setupColorPicker(view);
        setupCharacterCounters();
        setupAdvancedToggle(view);
        setupProtectionSwitches();
        setupScrollBehavior(view);

        if (editingSpace != null) {
            populateEditingData(view);
        }

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        view.findViewById(R.id.btnCreateSpace).setOnClickListener(v -> validateAndSave());

        return view;
    }

    private void initializeViews(View view) {
        etName = view.findViewById(R.id.etSpaceName);
        tvNameCount = view.findViewById(R.id.tvNameCount);
        ivSelectedIcon = view.findViewById(R.id.ivSpaceIcon);
        ivCustomPhoto = view.findViewById(R.id.ivCustomPhoto);
        ivAdvancedChevron = view.findViewById(R.id.ivAdvancedChevron);
        layoutAdvanced = view.findViewById(R.id.layoutAdvanced);
        
        btnOptCheckbox = view.findViewById(R.id.btnOptCheckbox);
        btnOptReminder = view.findViewById(R.id.btnOptReminder);
        btnOptNotes = view.findViewById(R.id.btnOptNotes);
        btnOptQuantity = view.findViewById(R.id.btnOptQuantity);
        btnOptDate = view.findViewById(R.id.btnOptDate);
        btnOptAttachments = view.findViewById(R.id.btnOptAttachments);
        btnOptStreak = view.findViewById(R.id.btnOptStreak);
        btnOptBarcode = view.findViewById(R.id.btnOptBarcode);
        btnOptQuickInput = view.findViewById(R.id.btnOptQuickInput);
        
        cardOptCheckbox = view.findViewById(R.id.cardOptCheckbox);
        cardOptReminder = view.findViewById(R.id.cardOptReminder);
        cardOptNotes = view.findViewById(R.id.cardOptNotes);
        cardOptQuantity = view.findViewById(R.id.cardOptQuantity);
        cardOptDate = view.findViewById(R.id.cardOptDate);
        cardOptAttachments = view.findViewById(R.id.cardOptAttachments);
        cardOptStreak = view.findViewById(R.id.cardOptStreak);
        cardOptBarcode = view.findViewById(R.id.cardOptBarcode);
        cardOptQuickInput = view.findViewById(R.id.cardOptQuickInput);

        switchProtectedSpace = view.findViewById(R.id.switchProtectedSpace);
        switchHiddenSpace = view.findViewById(R.id.switchHiddenSpace);
        
        tilSpaceName = view.findViewById(R.id.tilSpaceName);
        
        setupCapabilityButtons();
        
        spinnerAutoRemove = view.findViewById(R.id.spinnerAutoRemove);
    }

    private void setupProtectionSwitches() {
        if (switchProtectedSpace != null) {
            switchProtectedSpace.setOnClickListener(v -> {
                if (switchProtectedSpace.isChecked()) {
                    com.example.fridgewise.util.SecurityManager sec = com.example.fridgewise.util.SecurityManager.getInstance(requireContext());
                    if (!sec.isMasterLockEnabled()) {
                        switchProtectedSpace.setChecked(false);
                        SetupPinDialog dialog = SetupPinDialog.newInstance("Set Master PIN for Protection", new SetupPinDialog.SetupPinCallback() {
                            @Override
                            public void onPinCreated(String pin, String salt, String hash) {
                                sec.setupMasterPin(pin);
                                switchProtectedSpace.setChecked(true);
                                Toast.makeText(requireContext(), "Master PIN set up and space protected", Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onCanceled() {
                                switchProtectedSpace.setChecked(false);
                            }
                        });
                        dialog.show(getParentFragmentManager(), "setup_pin_create_space");
                    }
                }
            });
        }
    }

    private void setupCapabilityButtons() {
        if (btnOptCheckbox != null) btnOptCheckbox.setOnClickListener(v -> toggleCapability("checkbox"));
        if (btnOptReminder != null) btnOptReminder.setOnClickListener(v -> toggleCapability("reminder"));
        if (btnOptNotes != null) btnOptNotes.setOnClickListener(v -> toggleCapability("notes"));
        if (btnOptQuantity != null) btnOptQuantity.setOnClickListener(v -> toggleCapability("quantity"));
        if (btnOptDate != null) btnOptDate.setOnClickListener(v -> toggleCapability("date"));
        if (btnOptAttachments != null) btnOptAttachments.setOnClickListener(v -> toggleCapability("attachments"));
        if (btnOptStreak != null) btnOptStreak.setOnClickListener(v -> toggleCapability("streak"));
        if (btnOptBarcode != null) btnOptBarcode.setOnClickListener(v -> toggleCapability("barcode"));
        if (btnOptQuickInput != null) btnOptQuickInput.setOnClickListener(v -> toggleCapability("quickInput"));
    }

    private void toggleCapability(String type) {
        switch (type) {
            case "checkbox": 
                hasCheckbox = !hasCheckbox; 
                if (hasCheckbox) {
                    hasAttachments = false;
                    updateButtonState(btnOptAttachments, false);
                }
                updateButtonState(btnOptCheckbox, hasCheckbox); 
                break;
            case "reminder": hasReminder = !hasReminder; updateButtonState(btnOptReminder, hasReminder); break;
            case "notes": hasNotes = !hasNotes; updateButtonState(btnOptNotes, hasNotes); break;
            case "quantity": hasQuantity = !hasQuantity; updateButtonState(btnOptQuantity, hasQuantity); break;
            case "date": hasDate = !hasDate; updateButtonState(btnOptDate, hasDate); break;
            case "attachments": 
                hasAttachments = !hasAttachments; 
                if (hasAttachments) {
                    hasCheckbox = false;
                    isStreakEnabled = false;
                    updateButtonState(btnOptCheckbox, false);
                    updateButtonState(btnOptStreak, false);
                }
                updateButtonState(btnOptAttachments, hasAttachments); 
                break;
            case "streak": 
                isStreakEnabled = !isStreakEnabled; 
                if (isStreakEnabled) {
                    hasCheckbox = true;
                    hasAttachments = false;
                    updateButtonState(btnOptCheckbox, true);
                    updateButtonState(btnOptAttachments, false);
                }
                updateButtonState(btnOptStreak, isStreakEnabled); 
                break;
            case "barcode":
                hasBarcode = !hasBarcode;
                if (hasBarcode) {
                    hasQuantity = true;
                    hasNotes = true;
                    updateButtonState(btnOptQuantity, true);
                    updateButtonState(btnOptNotes, true);
                }
                updateButtonState(btnOptBarcode, hasBarcode);
                break;
            case "quickInput":
                hasQuickInput = !hasQuickInput;
                updateButtonState(btnOptQuickInput, hasQuickInput);
                break;
        }
    }

    private void updateButtonState(View view, boolean active) {
        if (view == null) return;
        view.setAlpha(active ? 1.0f : 0.5f);
        view.animate().scaleX(active ? 1.05f : 1.0f).scaleY(active ? 1.05f : 1.0f).setDuration(200).start();
        
        MaterialCardView card = null;
        if (view.getId() == R.id.btnOptCheckbox) card = cardOptCheckbox;
        else if (view.getId() == R.id.btnOptReminder) card = cardOptReminder;
        else if (view.getId() == R.id.btnOptNotes) card = cardOptNotes;
        else if (view.getId() == R.id.btnOptQuantity) card = cardOptQuantity;
        else if (view.getId() == R.id.btnOptDate) card = cardOptDate;
        else if (view.getId() == R.id.btnOptAttachments) card = cardOptAttachments;
        else if (view.getId() == R.id.btnOptStreak) card = cardOptStreak;
        else if (view.getId() == R.id.btnOptBarcode) card = cardOptBarcode;
        else if (view.getId() == R.id.btnOptQuickInput) card = cardOptQuickInput;
        
        if (card != null) {
            card.setStrokeWidth(active ? 4 : 1);
            if (active && selectedColor != 0) {
                card.setStrokeColor(ColorStateList.valueOf(selectedColor));
            } else {
                card.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.divider_color)));
            }
        }
    }

    private void setupCharacterCounters() {
        etName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int length = s.length();
                tvNameCount.setText(getString(R.string.char_count_30, length));
                if (length >= 30) {
                    tvNameCount.setTextColor(Color.RED);
                    tilSpaceName.setError("Limit reached");
                } else {
                    tvNameCount.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_light));
                    tilSpaceName.setError(null);
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupIconPicker(View view) {
        LinearLayout iconPicker = view.findViewById(R.id.iconPickerLayout);
        if (iconPicker == null) return;
        iconPicker.removeAllViews();

        java.util.List<com.example.fridgewise.util.IconRegistry.IconItem> featuredIcons = com.example.fridgewise.util.IconRegistry.getFeaturedIcons();
        for (com.example.fridgewise.util.IconRegistry.IconItem item : featuredIcons) {
            ImageView iv = new ImageView(getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(110, 110);
            lp.setMargins(0, 0, 20, 0);
            iv.setLayoutParams(lp);
            iv.setPadding(22, 22, 22, 22);
            iv.setImageResource(item.getResId());
            
            int defaultTint = Color.parseColor(item.getDefaultColorHex());
            iv.setImageTintList(ColorStateList.valueOf(defaultTint));

            boolean isSelected = (item.getResId() == selectedIconRes);
            iv.setBackgroundResource(isSelected ? R.drawable.bg_icon_tile_selected : R.drawable.bg_icon_tile);
            iv.setScaleX(isSelected ? 1.1f : 1.0f);
            iv.setScaleY(isSelected ? 1.1f : 1.0f);

            iv.setOnClickListener(v -> {
                selectedIconRes = item.getResId();
                selectedColor = defaultTint;
                ivSelectedIcon.setImageResource(item.getResId());
                ivSelectedIcon.setImageTintList(ColorStateList.valueOf(selectedColor));
                customImageUri = null;
                ivCustomPhoto.setVisibility(View.GONE);
                setupIconPicker(view);
            });
            iconPicker.addView(iv);
        }

        // Add "More Icons" tile
        ImageView ivMore = new ImageView(getContext());
        LinearLayout.LayoutParams lpMore = new LinearLayout.LayoutParams(110, 110);
        lpMore.setMargins(0, 0, 20, 0);
        ivMore.setLayoutParams(lpMore);
        ivMore.setPadding(22, 22, 22, 22);
        ivMore.setImageResource(R.drawable.ic_add);
        ivMore.setImageTintList(ColorStateList.valueOf(Color.parseColor("#555555")));
        ivMore.setBackgroundResource(R.drawable.bg_icon_tile);

        ivMore.setOnClickListener(v -> {
            com.example.fridgewise.ui.bottomsheet.IconPickerBottomSheet sheet = com.example.fridgewise.ui.bottomsheet.IconPickerBottomSheet.newInstance(selectedIconRes, selectedItem -> {
                selectedIconRes = selectedItem.getResId();
                selectedColor = Color.parseColor(selectedItem.getDefaultColorHex());
                ivSelectedIcon.setImageResource(selectedItem.getResId());
                ivSelectedIcon.setImageTintList(ColorStateList.valueOf(selectedColor));
                customImageUri = null;
                ivCustomPhoto.setVisibility(View.GONE);
                setupIconPicker(view);
            });
            sheet.show(getChildFragmentManager(), "icon_picker_sheet");
        });
        iconPicker.addView(ivMore);
    }

    private void setupScrollBehavior(View view) {
        android.widget.ScrollView scrollView = view.findViewById(R.id.scrollView);
        View btnCreateSpace = view.findViewById(R.id.btnCreateSpace);

        if (scrollView != null && btnCreateSpace != null) {
            scrollView.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                int dy = scrollY - oldScrollY;
                if (dy > 12 && btnCreateSpace.getTranslationY() == 0f) {
                    btnCreateSpace.animate()
                            .translationY(btnCreateSpace.getHeight() + 100)
                            .setDuration(250)
                            .start();
                } else if (dy < -12 && btnCreateSpace.getTranslationY() != 0f) {
                    btnCreateSpace.animate()
                            .translationY(0f)
                            .setDuration(200)
                            .start();
                }
            });
        }
    }

    private void setupColorPicker(View view) {
        LinearLayout colorPicker = view.findViewById(R.id.colorPickerLayout);
        if (colorPicker == null) return;
        colorPicker.removeAllViews();

        for (String colorStr : availableColors) {
            int color = Color.parseColor(colorStr);
            View colorDot = new View(getContext());
            boolean isSelected = (color == selectedColor);
            
            int size = isSelected ? 90 : 80;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(0, 0, 24, 0);
            colorDot.setLayoutParams(lp);
            
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(color);
            if (isSelected) {
                dot.setStroke(8, Color.WHITE);
            }
            colorDot.setBackground(dot);
            colorDot.setElevation(isSelected ? 8f : 2f);
            
            colorDot.setOnClickListener(v -> {
                selectedColor = color;
                ivSelectedIcon.setImageTintList(ColorStateList.valueOf(selectedColor));
                MaterialCardView spaceImageCard = view.findViewById(R.id.spaceImageCard);
                if (spaceImageCard != null) {
                    spaceImageCard.setStrokeColor(selectedColor);
                }
                setupColorPicker(view);
            });
            colorPicker.addView(colorDot);
        }
    }

    private void setupAdvancedToggle(View view) {
        view.findViewById(R.id.btnAdvancedOptions).setOnClickListener(v -> {
            TransitionManager.beginDelayedTransition((ViewGroup) view);
            if (layoutAdvanced.getVisibility() == View.VISIBLE) {
                layoutAdvanced.setVisibility(View.GONE);
                ivAdvancedChevron.setRotation(0);
            } else {
                layoutAdvanced.setVisibility(View.VISIBLE);
                ivAdvancedChevron.setRotation(90);
            }
        });
    }

    private void populateEditingData(View view) {
        etName.setText(editingSpace.getName());
        selectedIconRes = editingSpace.getIconResId();
        selectedColor = editingSpace.getColorCode();
        customImageUri = editingSpace.getImageUri();

        hasCheckbox = editingSpace.isHasCheckbox();
        hasReminder = editingSpace.isHasReminder();
        hasNotes = editingSpace.isHasNotes();
        hasQuantity = editingSpace.isHasQuantity();
        hasDate = editingSpace.isHasDate();
        hasAttachments = editingSpace.isHasAttachments();
        isStreakEnabled = editingSpace.isStreakEnabled();
        hasBarcode = editingSpace.isHasBarcode();
        hasQuickInput = editingSpace.isHasQuickInput();

        if (switchProtectedSpace != null) switchProtectedSpace.setChecked(editingSpace.isProtected());
        if (switchHiddenSpace != null) switchHiddenSpace.setChecked(editingSpace.isHidden());
        
        updateButtonState(btnOptCheckbox, hasCheckbox);
        updateButtonState(btnOptReminder, hasReminder);
        updateButtonState(btnOptNotes, hasNotes);
        updateButtonState(btnOptQuantity, hasQuantity);
        updateButtonState(btnOptDate, hasDate);
        updateButtonState(btnOptAttachments, hasAttachments);
        updateButtonState(btnOptStreak, isStreakEnabled);
        updateButtonState(btnOptBarcode, hasBarcode);
        updateButtonState(btnOptQuickInput, hasQuickInput);
        
        int duration = editingSpace.getAutoRemoveDuration();
        if (duration == 0) spinnerAutoRemove.setSelection(0);
        else if (duration == 1) spinnerAutoRemove.setSelection(1);
        else if (duration == 7) spinnerAutoRemove.setSelection(2);

        ivSelectedIcon.setImageResource(selectedIconRes);
        if (selectedColor != 0) {
            ivSelectedIcon.setImageTintList(ColorStateList.valueOf(selectedColor));
        }
        
        TextView tvTitle = view.findViewById(R.id.tvTitle);
        MaterialButton btnCreate = view.findViewById(R.id.btnCreateSpace);
        if (tvTitle != null) tvTitle.setText("Update Space");
        if (btnCreate != null) btnCreate.setText("Update Space");
    }

    private void validateAndSave() {
        String name = etName.getText().toString().trim();
        
        if (name.isEmpty()) {
            Toast.makeText(getContext(), "Please enter a space name", Toast.LENGTH_SHORT).show();
            return;
        }
        saveSpace(name);
    }

    private void saveSpace(String name) {
        int autoRemoveDuration = 0;
        int selection = spinnerAutoRemove.getSelectedItemPosition();
        if (selection == 1) autoRemoveDuration = 1;
        else if (selection == 2) autoRemoveDuration = 7;

        if (isStreakEnabled) {
            hasCheckbox = true;
        }

        boolean isProtected = switchProtectedSpace != null && switchProtectedSpace.isChecked();
        boolean isHidden = switchHiddenSpace != null && switchHiddenSpace.isChecked();

        int finalAutoRemoveDuration = autoRemoveDuration;
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());
            if (editingSpace == null) {
                CustomSpace space = new CustomSpace(name, selectedIconRes, customImageUri);
                space.setColorCode(selectedColor);
                space.setChamber(false);
                space.setChamberId(parentChamberId);
                space.setHasCheckbox(hasCheckbox);
                space.setHasReminder(hasReminder);
                space.setHasNotes(hasNotes);
                space.setHasQuantity(hasQuantity);
                space.setHasDate(hasDate);
                space.setHasAttachments(hasAttachments);
                space.setStreakEnabled(isStreakEnabled);
                space.setHasBarcode(hasBarcode);
                space.setHasQuickInput(hasQuickInput);
                space.setAutoRemoveDuration(finalAutoRemoveDuration);

                space.setProtected(isProtected);
                space.setHidden(isHidden);
                space.setProtectionType(isProtected ? "MASTER_PIN" : "NONE");

                db.customSpaceDao().insertSpace(space);
            } else {
                editingSpace.setName(name);
                editingSpace.setIconResId(selectedIconRes);
                editingSpace.setColorCode(selectedColor);
                editingSpace.setImageUri(customImageUri);
                editingSpace.setHasCheckbox(hasCheckbox);
                editingSpace.setHasReminder(hasReminder);
                editingSpace.setHasNotes(hasNotes);
                editingSpace.setHasQuantity(hasQuantity);
                editingSpace.setHasDate(hasDate);
                editingSpace.setHasAttachments(hasAttachments);
                editingSpace.setStreakEnabled(isStreakEnabled);
                editingSpace.setHasBarcode(hasBarcode);
                editingSpace.setHasQuickInput(hasQuickInput);
                editingSpace.setAutoRemoveDuration(finalAutoRemoveDuration);

                editingSpace.setProtected(isProtected);
                editingSpace.setHidden(isHidden);
                if (isProtected && "NONE".equals(editingSpace.getProtectionType())) {
                    editingSpace.setProtectionType("MASTER_PIN");
                } else if (!isProtected) {
                    editingSpace.setProtectionType("NONE");
                }

                db.customSpaceDao().updateSpace(editingSpace);
            }

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    if (getView() != null) Navigation.findNavController(getView()).popBackStack();
                });
            }
        });
    }

    private void setupQuickTemplates(View view) {
        View chipDocs = view.findViewById(R.id.chipTemplateDocs);
        View chipProvisions = view.findViewById(R.id.chipTemplateProvisions);
        View chipHealth = view.findViewById(R.id.chipTemplateHealth);
        View chipStudy = view.findViewById(R.id.chipTemplateStudy);
        View chipDorm = view.findViewById(R.id.chipTemplateDorm);

        if (chipDocs != null) {
            chipDocs.setOnClickListener(v -> applyTemplate("Document Vault", R.drawable.v02_img_icons_doccc, "#1565C0", false, false, true, false, true, true, false, false));
        }
        if (chipProvisions != null) {
            chipProvisions.setOnClickListener(v -> applyTemplate("Pantry & Provisions", R.drawable.ic_quick_fridge, "#2E7D32", false, false, true, true, true, false, false, true));
        }
        if (chipHealth != null) {
            chipHealth.setOnClickListener(v -> applyTemplate("Health & RX", R.drawable.ic_quick_medicine, "#D32F2F", false, true, true, true, true, false, false, false));
        }
        if (chipStudy != null) {
            chipStudy.setOnClickListener(v -> applyTemplate("Study & Work", R.drawable.ic_brain_memory, "#7C4DFF", true, true, true, false, true, false, true, false));
        }
        if (chipDorm != null) {
            chipDorm.setOnClickListener(v -> applyTemplate("Home & Dorm Assets", R.drawable.ic_box, "#E65100", false, false, true, true, false, false, false, true));
        }
    }

    private void applyTemplate(String name, int iconRes, String colorHex, boolean chk, boolean rem, boolean notes, boolean qty, boolean date, boolean attach, boolean streak, boolean barcode) {
        etName.setText(name);
        selectedIconRes = iconRes;
        selectedColor = Color.parseColor(colorHex);
        if (ivSelectedIcon != null) {
            ivSelectedIcon.setImageResource(iconRes);
            ivSelectedIcon.setImageTintList(ColorStateList.valueOf(selectedColor));
        }
        MaterialCardView spaceImageCard = getView() != null ? getView().findViewById(R.id.spaceImageCard) : null;
        if (spaceImageCard != null) {
            spaceImageCard.setStrokeColor(selectedColor);
        }
        
        hasCheckbox = chk; updateButtonState(btnOptCheckbox, chk);
        hasReminder = rem; updateButtonState(btnOptReminder, rem);
        hasNotes = notes; updateButtonState(btnOptNotes, notes);
        hasQuantity = qty; updateButtonState(btnOptQuantity, qty);
        hasDate = date; updateButtonState(btnOptDate, date);
        hasAttachments = attach; updateButtonState(btnOptAttachments, attach);
        isStreakEnabled = streak; updateButtonState(btnOptStreak, streak);
        hasBarcode = barcode; updateButtonState(btnOptBarcode, barcode);
        
        Toast.makeText(getContext(), name + " template applied!", Toast.LENGTH_SHORT).show();
    }
}
