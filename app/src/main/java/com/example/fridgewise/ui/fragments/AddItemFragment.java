package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.ui.viewmodel.*;
import com.example.fridgewise.ui.activities.*;
import com.example.fridgewise.ui.bottomsheet.*;
import com.example.fridgewise.ui.dialog.NoteEditorDialogFragment;
import androidx.navigation.Navigation;

import com.google.android.material.textfield.TextInputLayout;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class AddItemFragment extends Fragment {

    public static class ItemDraft {
        public String name = "";
        public String quantity = "1";
        public String unit = "";
        public String category = "";
        public String purchaseDate = "";
        public String expiryDate = "";
        public String notes = "";
        public String barcode = null;
    }

    private List<ItemDraft> drafts = new ArrayList<>();
    private int currentIndex = 0;
    private View llBatchNavHeader;
    private ImageView btnPrevForm, btnNextForm, btnAddForm;
    private TextView tvFormIndicator;

    private ImageView img_01, add_item_photo;
    private FoodItem editingItem = null; // Track if we are editing
    private ProductLookupManager lookupManager;
    private ActivityResultLauncher<Intent> scannerLauncher;
    private String currentBarcode = null;
    
    private AutoCompleteTextView itemNameEditText;
    private AutoCompleteTextView categoryDropdown;
    private AutoCompleteTextView unitDropdown;
    private EditText notesEditText;
    private EditText quantityEditText;
    private TextView purchaseDateText, expiry_DateText;
    private Button saveButton;

    public AddItemFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        lookupManager = new ProductLookupManager();
        
        scannerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        String barcode = result.getData().getStringExtra("BARCODE_RESULT");
                        if (barcode != null) {
                            performProductLookup(barcode);
                        }
                    }
                }
        );
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_item, container, false);

        // --- View Initializations ---
        img_01 = view.findViewById(R.id.back_arrow);
        add_item_photo = view.findViewById(R.id.add_item_photo);
        itemNameEditText = view.findViewById(R.id.itemNameEditText);
        quantityEditText = view.findViewById(R.id.quantityEditText);
        notesEditText = view.findViewById(R.id.notesEditText);
        categoryDropdown = view.findViewById(R.id.categoryDropdown);
        unitDropdown = view.findViewById(R.id.unitDropdown);
        purchaseDateText = view.findViewById(R.id.purchaseDateText);
        expiry_DateText = view.findViewById(R.id.expiry_DateText);
        saveButton = view.findViewById(R.id.save_button);

        llBatchNavHeader = view.findViewById(R.id.llBatchNavHeader);
        btnPrevForm = view.findViewById(R.id.btnPrevForm);
        btnNextForm = view.findViewById(R.id.btnNextForm);
        btnAddForm = view.findViewById(R.id.btnAddForm);
        tvFormIndicator = view.findViewById(R.id.tvFormIndicator);

        TextInputLayout tilItemName = view.findViewById(R.id.tilItemName);
        if (tilItemName != null) {
            tilItemName.setEndIconOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), BarcodeScannerActivity.class);
                scannerLauncher.launch(intent);
            });
        }

        // --- Check for Edit Mode ---
        TextInputLayout tilNotes = view.findViewById(R.id.tilNotes);
        if (getArguments() != null && getArguments().containsKey("foodItem")) {
            editingItem = (FoodItem) getArguments().getSerializable("foodItem");
            if (editingItem != null) {
                // Populate fields with existing data
                itemNameEditText.setText(editingItem.getName());
                quantityEditText.setText(String.valueOf(editingItem.getQuantity()));
                categoryDropdown.setText(editingItem.getCategory(), false);
                purchaseDateText.setText(editingItem.getPurchaseDate());
                expiry_DateText.setText(editingItem.getExpiryDate());
                notesEditText.setText(editingItem.getNotes());
                updateCategoryIcon(editingItem.getCategory());
                saveButton.setText("Update Item");
                if (llBatchNavHeader != null) llBatchNavHeader.setVisibility(View.GONE);
            }
        }

        if (editingItem == null) {
            if (llBatchNavHeader != null) llBatchNavHeader.setVisibility(View.VISIBLE);
            drafts.clear();
            ItemDraft firstDraft = new ItemDraft();
            Calendar c = Calendar.getInstance();
            String today = c.get(Calendar.DAY_OF_MONTH) + "/" + (c.get(Calendar.MONTH) + 1) + "/" + c.get(Calendar.YEAR);
            firstDraft.purchaseDate = today;
            drafts.add(firstDraft);
            currentIndex = 0;
            loadDraftFields(0);
        }

        if (btnPrevForm != null) {
            btnPrevForm.setOnClickListener(v -> {
                saveCurrentDraftFields();
                if (currentIndex > 0) {
                    currentIndex--;
                    loadDraftFields(currentIndex);
                    HapticUtils.performHaptic(view);
                }
            });
        }

        if (btnNextForm != null) {
            btnNextForm.setOnClickListener(v -> {
                saveCurrentDraftFields();
                if (currentIndex < drafts.size() - 1) {
                    currentIndex++;
                    loadDraftFields(currentIndex);
                    HapticUtils.performHaptic(view);
                }
            });
        }

        if (btnAddForm != null) {
            btnAddForm.setOnClickListener(v -> {
                saveCurrentDraftFields();
                ItemDraft current = drafts.get(currentIndex);
                // Inherit previous values into new draft as intelligent suggestions
                ItemDraft newDraft = new ItemDraft();
                Calendar c = Calendar.getInstance();
                String today = c.get(Calendar.DAY_OF_MONTH) + "/" + (c.get(Calendar.MONTH) + 1) + "/" + c.get(Calendar.YEAR);
                newDraft.purchaseDate = today;
                newDraft.quantity = current.quantity;
                newDraft.unit = current.unit;
                newDraft.category = current.category;
                newDraft.expiryDate = current.expiryDate;
                newDraft.notes = current.notes;

                drafts.add(newDraft);
                currentIndex = drafts.size() - 1;
                loadDraftFields(currentIndex);
                HapticUtils.performHaptic(view);
                Toast.makeText(requireContext(), "Created Form [" + (currentIndex + 1) + "] with smart suggestions", Toast.LENGTH_SHORT).show();
            });
        }

        // --- Direct In-Line Note Typing & Eye Preview Wiring ---
        updateNotesEyeIcon(tilNotes, notesEditText.getText() != null ? notesEditText.getText().toString() : "");

        notesEditText.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateNotesEyeIcon(tilNotes, s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        if (tilNotes != null) {
            tilNotes.setEndIconOnClickListener(v -> {
                String currentNote = notesEditText.getText() != null ? notesEditText.getText().toString() : "";
                if (!currentNote.isEmpty()) {
                    NoteDetailBottomSheet noteSheet = NoteDetailBottomSheet.newInstance("Item Note", currentNote);
                    noteSheet.show(getParentFragmentManager(), "NoteDetailBottomSheet");
                }
            });
        }

        // --- Setup Dropdowns/Spinners ---
        String[] categories = getResources().getStringArray(R.array.category_array);
        categoryDropdown.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, categories));
        categoryDropdown.setOnClickListener(v -> categoryDropdown.showDropDown());
        
        ArrayAdapter<CharSequence> unitAdapter = ArrayAdapter.createFromResource(requireContext(), R.array.quantity_units, android.R.layout.simple_dropdown_item_1line);
        unitDropdown.setAdapter(unitAdapter);
        unitDropdown.setOnClickListener(v -> unitDropdown.showDropDown());

        categoryDropdown.setOnItemClickListener((parent, view1, position, id) -> {
            String selectedCategory = categories[position];
            updateCategoryIcon(selectedCategory);
            autoSelectUnit(selectedCategory, unitDropdown, unitAdapter);
            applyCategorySmartDefaults(selectedCategory, expiry_DateText);
        });

        // Setup Smart Autocomplete & Auto-Fill from History
        setupSmartItemNameAutoComplete(itemNameEditText, quantityEditText, expiry_DateText, unitAdapter);

        // Select correct unit if editing
        if (editingItem != null) {
            unitDropdown.setText(editingItem.getUnit(), false);
        }

        // --- Date Pickers ---
        View.OnClickListener datePickerListener = v -> {
            boolean isPurchase = v.getId() == R.id.purchaseDateText;
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(requireContext(), (view1, year, month, day) -> {
                String date = day + "/" + (month + 1) + "/" + year;
                if (isPurchase) purchaseDateText.setText(date);
                else expiry_DateText.setText(date);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        };
        purchaseDateText.setOnClickListener(datePickerListener);
        expiry_DateText.setOnClickListener(datePickerListener);

        if (img_01 != null) img_01.setOnClickListener(v -> requireActivity().onBackPressed());

        // --- Save / Update Logic ---
        saveButton.setOnClickListener(v -> {
            saveCurrentDraftFields();

            if (editingItem == null) {
                for (int i = 0; i < drafts.size(); i++) {
                    ItemDraft d = drafts.get(i);
                    if (d.name.isEmpty()) {
                        currentIndex = i;
                        loadDraftFields(currentIndex);
                        if (tilItemName != null) tilItemName.setError("Item name is required");
                        Toast.makeText(requireContext(), "Form [" + (i + 1) + "] is missing an item name", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (d.quantity.isEmpty() || d.category.isEmpty() || d.expiryDate.isEmpty()) {
                        currentIndex = i;
                        loadDraftFields(currentIndex);
                        Toast.makeText(requireContext(), "Form [" + (i + 1) + "] has missing required fields", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
            } else {
                ItemDraft d = drafts.get(0);
                if (d.name.isEmpty()) {
                    if (tilItemName != null) tilItemName.setError("Item name is required");
                    return;
                }
            }

            Context context = getContext();
            if (context == null) return;
            AppDatabase database = AppDatabase.getInstance(context);

            Executors.newSingleThreadExecutor().execute(() -> {
                if (editingItem == null) {
                    for (ItemDraft d : drafts) {
                        double qty = 1.0;
                        try { qty = Double.parseDouble(d.quantity); } catch (Exception ignored) {}
                        FoodItem newItem = new FoodItem(d.name, qty, d.unit, d.category, d.purchaseDate, d.expiryDate);
                        newItem.setNotes(d.notes);
                        newItem.setBarcode(d.barcode);
                        newItem.setExpiryTimestamp(parseDateToTimestamp(d.expiryDate));
                        long id = database.foodItemDao().insert(newItem);
                        newItem.setId((int) id);
                        database.activityDao().insert(new ActivityRecord("Food Inventory", "Added", d.name, System.currentTimeMillis(), CategoryUtils.getCategoryIcon(d.category)));
                        scheduleFoodNotification(context, newItem);
                    }
                } else {
                    ItemDraft d = drafts.get(0);
                    double qty = 1.0;
                    try { qty = Double.parseDouble(d.quantity); } catch (Exception ignored) {}
                    editingItem.setName(d.name);
                    editingItem.setQuantity(qty);
                    editingItem.setUnit(d.unit);
                    editingItem.setCategory(d.category);
                    editingItem.setPurchaseDate(d.purchaseDate);
                    editingItem.setExpiryDate(d.expiryDate);
                    editingItem.setExpiryTimestamp(parseDateToTimestamp(d.expiryDate));
                    editingItem.setNotes(d.notes);
                    database.foodItemDao().update(editingItem);
                    database.activityDao().insert(new ActivityRecord("Food Inventory", "Updated", d.name, System.currentTimeMillis(), CategoryUtils.getCategoryIcon(d.category)));
                    scheduleFoodNotification(context, editingItem);
                }

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        try {
                            Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
                            if (vibrator != null && vibrator.hasVibrator()) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
                                } else {
                                    vibrator.vibrate(50);
                                }
                            }
                        } catch (Exception ignored) {}

                        String msg = editingItem != null ? "Item updated" : (drafts.size() > 1 ? ("Added " + drafts.size() + " items successfully!") : "Item added");
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                        if (getView() != null) Navigation.findNavController(getView()).popBackStack();
                    });
                }
            });
        });

        return view;
    }

    private void saveCurrentDraftFields() {
        if (currentIndex >= 0 && currentIndex < drafts.size()) {
            ItemDraft draft = drafts.get(currentIndex);
            ItemDraft prevDraft = (currentIndex > 0) ? drafts.get(currentIndex - 1) : null;

            String typedName = itemNameEditText.getText() != null ? itemNameEditText.getText().toString().trim() : "";
            draft.name = !typedName.isEmpty() ? typedName : (prevDraft != null ? prevDraft.name : "");

            String typedQty = quantityEditText.getText() != null ? quantityEditText.getText().toString().trim() : "";
            draft.quantity = !typedQty.isEmpty() ? typedQty : (prevDraft != null ? prevDraft.quantity : "1");

            String typedUnit = unitDropdown.getText() != null ? unitDropdown.getText().toString().trim() : "";
            draft.unit = !typedUnit.isEmpty() ? typedUnit : (prevDraft != null ? prevDraft.unit : "pcs");

            String typedCat = categoryDropdown.getText() != null ? categoryDropdown.getText().toString().trim() : "";
            draft.category = !typedCat.isEmpty() ? typedCat : (prevDraft != null ? prevDraft.category : "Others");

            String typedExp = expiry_DateText.getText() != null ? expiry_DateText.getText().toString().trim() : "";
            draft.expiryDate = !typedExp.isEmpty() ? typedExp : (prevDraft != null ? prevDraft.expiryDate : "");

            String typedNotes = notesEditText.getText() != null ? notesEditText.getText().toString().trim() : "";
            draft.notes = !typedNotes.isEmpty() ? typedNotes : (prevDraft != null ? prevDraft.notes : "");

            draft.barcode = currentBarcode;
        }
    }

    private void loadDraftFields(int index) {
        if (index >= 0 && index < drafts.size()) {
            ItemDraft draft = drafts.get(index);
            ItemDraft prevDraft = (index > 0) ? drafts.get(index - 1) : null;

            itemNameEditText.setText(draft.name);
            if (draft.name.isEmpty() && prevDraft != null && !prevDraft.name.isEmpty()) {
                itemNameEditText.setHint(prevDraft.name);
            } else {
                itemNameEditText.setHint("Item name");
            }

            quantityEditText.setText(draft.quantity);
            if (draft.quantity.isEmpty() && prevDraft != null && !prevDraft.quantity.isEmpty()) {
                quantityEditText.setHint(prevDraft.quantity);
            } else {
                quantityEditText.setHint("1");
            }

            categoryDropdown.setText(draft.category, false);
            if (draft.category.isEmpty() && prevDraft != null && !prevDraft.category.isEmpty()) {
                categoryDropdown.setHint(prevDraft.category);
            }

            unitDropdown.setText(draft.unit, false);
            if (draft.unit.isEmpty() && prevDraft != null && !prevDraft.unit.isEmpty()) {
                unitDropdown.setHint(prevDraft.unit);
            }

            expiry_DateText.setText(draft.expiryDate);
            if (draft.expiryDate.isEmpty() && prevDraft != null && !prevDraft.expiryDate.isEmpty()) {
                expiry_DateText.setHint(prevDraft.expiryDate);
            }

            notesEditText.setText(draft.notes);
            if (draft.notes.isEmpty() && prevDraft != null && !prevDraft.notes.isEmpty()) {
                notesEditText.setHint(prevDraft.notes);
            }

            currentBarcode = draft.barcode;
            updateCategoryIcon(!draft.category.isEmpty() ? draft.category : (prevDraft != null ? prevDraft.category : "Others"));
            updateFormIndicator();
        }
    }

    private void updateFormIndicator() {
        if (tvFormIndicator != null) {
            tvFormIndicator.setText("Form [" + (currentIndex + 1) + " of " + drafts.size() + "]");
        }
        if (btnPrevForm != null) {
            boolean hasPrev = currentIndex > 0;
            btnPrevForm.setEnabled(hasPrev);
            btnPrevForm.setAlpha(hasPrev ? 1.0f : 0.4f);
        }
        if (btnNextForm != null) {
            boolean hasNext = currentIndex < drafts.size() - 1;
            btnNextForm.setEnabled(hasNext);
            btnNextForm.setAlpha(hasNext ? 1.0f : 0.4f);
        }
        if (saveButton != null) {
            if (drafts.size() > 1) {
                saveButton.setText("Save All (" + drafts.size() + " Items)");
            } else {
                saveButton.setText("Save Item");
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (lookupManager != null) {
            lookupManager.cancel();
        }
    }

    private long parseDateToTimestamp(String dateStr) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("d/M/yyyy", Locale.getDefault());
            Date date = sdf.parse(dateStr);
            return date != null ? date.getTime() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private void scheduleFoodNotification(Context context, FoodItem item) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("d/M/yyyy", Locale.US);
            Date expiryDate = sdf.parse(item.getExpiryDate());
            if (expiryDate != null) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(expiryDate);
                cal.set(Calendar.HOUR_OF_DAY, 8);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);

                if (cal.getTimeInMillis() > System.currentTimeMillis()) {
                    ReminderCoordinator coordinator = new ReminderCoordinator(context);
                    coordinator.schedule("FOOD", item.getId(),
                            "Food Expiry",
                            item.getName() + " expires today. Don't forget to use it!",
                            cal.getTimeInMillis(),
                            CategoryUtils.getCategoryIcon(item.getCategory()),
                            "group_food");
                }
            }
        } catch (Exception e) {
            Log.e("AddItemFragment", "Error scheduling notification", e);
        }
    }

    private void updateCategoryIcon(String category) {
        if (add_item_photo == null) return;
        int resId = CategoryUtils.getAddItemPlaceholderIcon(category);
        add_item_photo.setImageResource(resId);
        add_item_photo.setPadding(0, 0, 0, 0);
        add_item_photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
    }

    private void autoSelectUnit(String category, AutoCompleteTextView dropdown, ArrayAdapter<CharSequence> adapter) {
        String defaultUnit = "pcs";
        switch (category.toLowerCase()) {
            case "dairy":
                defaultUnit = "L";
                break;
            case "vegetable":
            case "fruits":
            case "non-veg":
                defaultUnit = "kg";
                break;
            case "drinks":
                defaultUnit = "ml";
                break;
            case "frozen-food":
            case "snacks":
            case "bakery":
                defaultUnit = "pkt";
                break;
            case "others":
                defaultUnit = "kg";
                break;
        }
        dropdown.setText(defaultUnit, false);
    }

    private void showAboutBottomSheet() {
        AboutAddItemBottomSheet bottomSheet = new AboutAddItemBottomSheet();
        bottomSheet.show(getChildFragmentManager(), "AboutAddItemBottomSheet");
    }

    private void performProductLookup(String barcode) {
        this.currentBarcode = barcode;
        if (getContext() != null) {
            Toast.makeText(getContext(), "Searching for product...", Toast.LENGTH_SHORT).show();
        }
        lookupManager.lookupProduct(barcode, new ProductLookupManager.ProductCallback() {
            @Override
            public void onProductFound(String name, String category) {
                if (isAdded()) {
                    itemNameEditText.setText(name);
                    String appCategory = mapApiCategoryToApp(category);
                    categoryDropdown.setText(appCategory, false);
                    updateCategoryIcon(appCategory);
                    
                    String currentNotes = notesEditText.getText().toString().trim();
                    String barcodeNote = "Barcode: " + barcode;
                    if (currentNotes.isEmpty()) {
                        notesEditText.setText(barcodeNote);
                    } else if (!currentNotes.contains(barcodeNote)) {
                        notesEditText.setText(currentNotes + "\n" + barcodeNote);
                    }
                    
                    ArrayAdapter<CharSequence> unitAdapter = (ArrayAdapter<CharSequence>) unitDropdown.getAdapter();
                    autoSelectUnit(appCategory, unitDropdown, unitAdapter);
                    
                    Toast.makeText(getContext(), "Product found: " + name, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onNotFound() {
                if (isAdded()) {
                    Toast.makeText(getContext(), "Product not found in database.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    Toast.makeText(getContext(), "Error looking up product.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private String mapApiCategoryToApp(String apiCategory) {
        if (apiCategory == null || apiCategory.isEmpty()) return "others";
        String lower = apiCategory.toLowerCase();
        if (lower.contains("dairy") || lower.contains("milk") || lower.contains("cheese") || lower.contains("yogurt"))
            return "Dairy";
        if (lower.contains("vegetable") || lower.contains("plant")) 
            return "Vegetable";
        if (lower.contains("fruit")) 
            return "Fruits";
        if (lower.contains("meat") || lower.contains("chicken") || lower.contains("fish") || lower.contains("beef")) 
            return "Non-veg";
        if (lower.contains("drink") || lower.contains("beverage") || lower.contains("soda") || lower.contains("juice")) 
            return "Drinks";
        if (lower.contains("frozen")) 
            return "Frozen-Food";
        if (lower.contains("snack") || lower.contains("chip") || lower.contains("candy")) 
            return "Snacks";
        if (lower.contains("bakery") || lower.contains("bread") || lower.contains("cake")) 
            return "Bakery";
        return "others";
    }

    private void setupSmartItemNameAutoComplete(AutoCompleteTextView autoCompleteTextView, EditText quantityEditText, TextView expiryDateText, ArrayAdapter<CharSequence> unitAdapter) {
        if (!isAdded() || getContext() == null) return;
        AppDatabase db = AppDatabase.getInstance(requireContext());
        AppExecutor.newSingleThreadExecutor().execute(() -> {
            List<String> recentNames = db.foodItemDao().getRecentItemNames();
            if (isAdded() && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (recentNames != null && !recentNames.isEmpty() && getContext() != null) {
                        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, recentNames);
                        autoCompleteTextView.setAdapter(adapter);
                    }
                });
            }
        });

        autoCompleteTextView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedName = (String) parent.getItemAtPosition(position);
            AppExecutor.newSingleThreadExecutor().execute(() -> {
                FoodItem lastItem = db.foodItemDao().getLastItemByName(selectedName);
                if (lastItem != null && isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (lastItem.getQuantity() > 0 && quantityEditText != null) {
                            quantityEditText.setText(String.valueOf(lastItem.getQuantity()));
                        }
                        if (lastItem.getCategory() != null && !lastItem.getCategory().isEmpty() && categoryDropdown != null) {
                            categoryDropdown.setText(lastItem.getCategory(), false);
                            updateCategoryIcon(lastItem.getCategory());
                            applyCategorySmartDefaults(lastItem.getCategory(), expiryDateText);
                        }
                        if (lastItem.getUnit() != null && !lastItem.getUnit().isEmpty() && unitDropdown != null) {
                            unitDropdown.setText(lastItem.getUnit(), false);
                        }
                    });
                }
            });
        });

        autoCompleteTextView.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && s.length() >= 1 && isAdded() && getContext() != null) {
                    String query = s.toString().trim();
                    AppExecutor.newSingleThreadExecutor().execute(() -> {
                        List<String> matches = db.foodItemDao().searchItemNames(query);
                        if (isAdded() && getActivity() != null && matches != null && !matches.isEmpty()) {
                            getActivity().runOnUiThread(() -> {
                                if (getContext() != null) {
                                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, matches);
                                    autoCompleteTextView.setAdapter(adapter);
                                    if (autoCompleteTextView.hasFocus()) {
                                        autoCompleteTextView.showDropDown();
                                    }
                                }
                            });
                        }
                    });
                }
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void applyCategorySmartDefaults(String category, TextView expiryDateText) {
        if (expiryDateText == null || editingItem != null) return;
        int defaultDays = 7;
        if (category == null) category = "";
        String catLower = category.toLowerCase(Locale.ROOT);
        if (catLower.contains("dairy") || catLower.contains("milk")) {
            defaultDays = 5;
        } else if (catLower.contains("meat") || catLower.contains("fish") || catLower.contains("non-veg") || catLower.contains("seafood")) {
            defaultDays = 3;
        } else if (catLower.contains("frozen")) {
            defaultDays = 30;
        } else if (catLower.contains("bakery") || catLower.contains("bread")) {
            defaultDays = 4;
        } else if (catLower.contains("drink") || catLower.contains("beverage")) {
            defaultDays = 14;
        } else if (catLower.contains("fruit") || catLower.contains("veg")) {
            defaultDays = 7;
        }

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, defaultDays);
        String formattedDate = cal.get(Calendar.DAY_OF_MONTH) + "/" + (cal.get(Calendar.MONTH) + 1) + "/" + cal.get(Calendar.YEAR);
        expiryDateText.setText(formattedDate);
    }

    private void updateNotesEyeIcon(TextInputLayout tilNotes, String noteText) {
        if (tilNotes != null) {
            boolean hasContent = noteText != null && !noteText.trim().isEmpty();
            tilNotes.setEndIconVisible(hasContent);
        }
    }
}
