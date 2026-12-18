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

import com.google.android.material.chip.Chip;
import com.google.android.material.switchmaterial.SwitchMaterial;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.transition.TransitionManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import java.util.List;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executors;

public class AddSpaceItemFragment extends Fragment {

    private static final String ARG_SPACE_ID = "arg_space_id";
    private static final String ARG_ITEM = "arg_item";

    private int spaceId;
    private CustomSpace parentSpace;
    private CustomSpaceItem existingItem;
    private android.widget.AutoCompleteTextView etName;
    private EditText etQuantity, etUnit, etDate, etReminder, etNotes;
    private View layoutTracking, layoutAttachments, btnRemoveFile;
    private TextView tvFileName;
    private SwitchMaterial switchReminder;
    private String documentUri = null;
    private String documentName = null;
    private String documentMimeType = null;
    private Long selectedReminderTimestamp = null;

    private final ActivityResultLauncher<String> filePickerLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                saveFileLocally(uri);
            }
        });

    private final ActivityResultLauncher<Intent> barcodeLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                    String barcode = result.getData().getStringExtra("BARCODE_RESULT");
                    if (barcode != null && !barcode.isEmpty()) {
                        performProductLookup(barcode);
                    }
                }
            }
    );

    private final ProductLookupManager lookupManager = new ProductLookupManager();

    private void performProductLookup(String barcode) {
        if (getContext() != null) {
            Toast.makeText(getContext(), "Searching for product...", Toast.LENGTH_SHORT).show();
        }
        lookupManager.lookupProduct(barcode, new ProductLookupManager.ProductCallback() {
            @Override
            public void onProductFound(String name, String category) {
                if (isAdded()) {
                    etName.setText(name);
                    String currentNotes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";
                    String barcodeNote = "Barcode: " + barcode;
                    if (currentNotes.isEmpty()) {
                        etNotes.setText(barcodeNote);
                    } else if (!currentNotes.contains(barcodeNote)) {
                        etNotes.setText(currentNotes + "\n" + barcodeNote);
                    }
                    Toast.makeText(getContext(), "Product found: " + name, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onNotFound() {
                if (isAdded()) {
                    etNotes.setText("Barcode: " + barcode);
                    Toast.makeText(getContext(), "Product not found. Barcode added.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(Exception e) {
                if (isAdded()) {
                    etNotes.setText("Barcode: " + barcode);
                    Toast.makeText(getContext(), "Error looking up product.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    public static AddSpaceItemFragment newInstance(int spaceId, @Nullable CustomSpaceItem item) {
        AddSpaceItemFragment fragment = new AddSpaceItemFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_SPACE_ID, spaceId);
        if (item != null) {
            args.putSerializable(ARG_ITEM, item);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            spaceId = getArguments().getInt(ARG_SPACE_ID);
            existingItem = (CustomSpaceItem) getArguments().getSerializable(ARG_ITEM);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_space_item, container, false);

        etName = view.findViewById(R.id.etItemName);
        etQuantity = view.findViewById(R.id.etQuantity);
        etUnit = view.findViewById(R.id.etUnit);
        etDate = view.findViewById(R.id.etDate);
        etReminder = view.findViewById(R.id.etReminder);
        etNotes = view.findViewById(R.id.etNotes);
        
        switchReminder = view.findViewById(R.id.switchReminder);

        layoutTracking = view.findViewById(R.id.layoutTracking);
        layoutAttachments = view.findViewById(R.id.layoutAttachments);
        tvFileName = view.findViewById(R.id.tvFileName);
        btnRemoveFile = view.findViewById(R.id.btnRemoveFile);
        TextView tvTitle = view.findViewById(R.id.tvHeaderTitle);

        loadSpaceSettings();
        setupSmartSpaceItemAutoComplete(etName);

        if (existingItem != null) {
            tvTitle.setText("Edit Space Item");
            etName.setText(existingItem.getName());
            etQuantity.setText(String.valueOf(existingItem.getQuantity()));
            etUnit.setText(existingItem.getUnit());
            etDate.setText(existingItem.getDate());
            
            selectedReminderTimestamp = existingItem.getReminderTimestamp();
            if (selectedReminderTimestamp != null) {
                switchReminder.setChecked(true);
                view.findViewById(R.id.tilReminder).setVisibility(View.VISIBLE);
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault());
                etReminder.setText(sdf.format(new Date(selectedReminderTimestamp)));
            }
            
            etNotes.setText(existingItem.getNotes());
            documentUri = existingItem.getDocumentUri();
            documentName = existingItem.getDocumentName();
            documentMimeType = existingItem.getDocumentMimeType();
            if (documentName != null) {
                tvFileName.setText(documentName);
                btnRemoveFile.setVisibility(View.VISIBLE);
            }
        }

        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            TransitionManager.beginDelayedTransition((ViewGroup) view);
            View detailsView = view.findViewById(R.id.layoutReminderDetails);
            if (detailsView != null) {
                detailsView.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            }
            if (!isChecked) {
                selectedReminderTimestamp = null;
                etReminder.setText("");
            }
        });

        etDate.setOnClickListener(v -> showDatePicker());
        etReminder.setOnClickListener(v -> showCombinedDateTimePicker());
        
        view.findViewById(R.id.btnAttachFile).setOnClickListener(v -> {
            filePickerLauncher.launch("*/*");
        });

        btnRemoveFile.setOnClickListener(v -> {
            documentUri = null;
            documentName = null;
            tvFileName.setText("No file attached");
            btnRemoveFile.setVisibility(View.GONE);
        });

        // --- Note Editing Dialog & Eye Preview Wiring ---
        ImageView ivNotesEye = view.findViewById(R.id.ivNotesEye);

        Runnable updateNotesEye = () -> {
            String notesText = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";
            if (ivNotesEye != null) {
                ivNotesEye.setVisibility(notesText.isEmpty() ? View.GONE : View.VISIBLE);
            }
        };

        updateNotesEye.run();

        etNotes.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateNotesEye.run();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        if (ivNotesEye != null) {
            ivNotesEye.setOnClickListener(v -> {
                String currentNote = etNotes.getText() != null ? etNotes.getText().toString() : "";
                if (!currentNote.isEmpty()) {
                    NoteDetailBottomSheet noteSheet = NoteDetailBottomSheet.newInstance("Space Item Note", currentNote);
                    noteSheet.show(getParentFragmentManager(), "NoteDetailBottomSheet");
                }
            });
        }

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        view.findViewById(R.id.btnSave).setOnClickListener(v -> saveItem());

        return view;
    }

    private void loadSpaceSettings() {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());
            parentSpace = db.customSpaceDao().getSpaceByIdSync(spaceId);
            if (isAdded() && parentSpace != null) {
                requireActivity().runOnUiThread(() -> {
                    if (getView() == null) return;
                    
                    // Animate visibility changes
                    TransitionManager.beginDelayedTransition((ViewGroup) getView());

                    // Visibility logic for flat rows
                    boolean hasBarcode = parentSpace.isHasBarcode();
                    View btnScanBarcode = getView().findViewById(R.id.btnScanBarcode);
                    if (btnScanBarcode != null) {
                        btnScanBarcode.setVisibility(hasBarcode ? View.VISIBLE : View.GONE);
                        btnScanBarcode.setOnClickListener(v -> {
                            Intent intent = new Intent(requireContext(), BarcodeScannerActivity.class);
                            barcodeLauncher.launch(intent);
                        });
                    }

                    boolean hasQuantity = parentSpace.isHasQuantity() || hasBarcode;
                    View layoutQuantityRow = getView().findViewById(R.id.layoutQuantityRow);
                    View divider1 = getView().findViewById(R.id.divider1);
                    if (layoutQuantityRow != null) layoutQuantityRow.setVisibility(hasQuantity ? View.VISIBLE : View.GONE);
                    if (divider1 != null) divider1.setVisibility(hasQuantity ? View.VISIBLE : View.GONE);

                    boolean hasNotes = parentSpace.isHasNotes() || hasBarcode;
                    View layoutNotes = getView().findViewById(R.id.layoutNotes);
                    if (layoutNotes != null) {
                        layoutNotes.setVisibility(hasNotes ? View.VISIBLE : View.GONE);
                    }

                    boolean hasDate = parentSpace.isHasDate();
                    View tvLabelDate = getView().findViewById(R.id.tvLabelDate);
                    View containerDate = getView().findViewById(R.id.containerDate);
                    View layoutTrackingDivider = getView().findViewById(R.id.layoutTrackingDivider);
                    if (tvLabelDate != null) tvLabelDate.setVisibility(hasDate ? View.VISIBLE : View.GONE);
                    if (containerDate != null) containerDate.setVisibility(hasDate ? View.VISIBLE : View.GONE);
                    if (layoutTrackingDivider != null) layoutTrackingDivider.setVisibility(hasDate ? View.VISIBLE : View.GONE);

                    boolean hasReminder = parentSpace.isHasReminder();
                    View layoutReminderToggle = getView().findViewById(R.id.layoutReminderToggle);
                    View layoutReminderDetails = getView().findViewById(R.id.layoutReminderDetails);
                    if (layoutReminderToggle != null) layoutReminderToggle.setVisibility(hasReminder ? View.VISIBLE : View.GONE);
                    if (layoutReminderDetails != null && !hasReminder) layoutReminderDetails.setVisibility(View.GONE);

                    boolean hasAttachments = parentSpace.isHasAttachments();
                    View layoutAttachments = getView().findViewById(R.id.layoutAttachments);
                    View layoutAttachmentsDivider = getView().findViewById(R.id.layoutAttachmentsDivider);
                    if (layoutAttachments != null) layoutAttachments.setVisibility(hasAttachments ? View.VISIBLE : View.GONE);
                    if (layoutAttachmentsDivider != null) layoutAttachmentsDivider.setVisibility(hasAttachments ? View.VISIBLE : View.GONE);

                    // Dynamic Hints for Item Name
                    String spaceName = parentSpace.getName().toLowerCase();
                    if (spaceName.contains("tool")) {
                        etName.setHint("Tool Name (e.g. Electric Drill)");
                    } else if (spaceName.contains("grocery") || spaceName.contains("fridge")) {
                        etName.setHint("Item Name (e.g. Organic Milk)");
                    } else if (spaceName.contains("pet")) {
                        etName.setHint("Pet Item (e.g. Dog Food)");
                    } else if (spaceName.contains("doc") || spaceName.contains("file")) {
                        etName.setHint("Document Name (e.g. Health Insurance)");
                    } else if (parentSpace.isHasCheckbox()) {
                        etName.setHint("Task Name");
                    }
                });
            }
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            String date = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            etDate.setText(date);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void showCombinedDateTimePicker() {
        Calendar calendar = Calendar.getInstance();
        if (selectedReminderTimestamp != null) {
            calendar.setTimeInMillis(selectedReminderTimestamp);
        }

        DatePickerDialog dateDialog = new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            TimePickerDialog timeDialog = new TimePickerDialog(requireContext(), (v, hourOfDay, minute) -> {
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                calendar.set(Calendar.MINUTE, minute);
                calendar.set(Calendar.SECOND, 0);

                selectedReminderTimestamp = calendar.getTimeInMillis();
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault());
                etReminder.setText(sdf.format(calendar.getTime()));

            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false);
            timeDialog.show();

        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        dateDialog.show();
    }

    private void saveItem() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(getContext(), "Item name required", Toast.LENGTH_SHORT).show();
            return;
        }

        double quantity = 0;
        try {
            double parsed = Double.parseDouble(etQuantity.getText().toString().trim());
            quantity = Math.min(Math.max(parsed, 0.0), 999999.0);
        } catch (Exception ignored) {}

        String unit = etUnit.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        CustomSpaceItem item = new CustomSpaceItem(spaceId, name, quantity, unit, date, selectedReminderTimestamp, notes);
        item.setDocumentUri(documentUri);
        item.setDocumentName(documentName);
        item.setDocumentMimeType(documentMimeType);
        
        // Safety: default to unchecked when creating/editing from form per user request
        if (existingItem != null) {
            item.setChecked(existingItem.isChecked());
            item.setCompletionTimestamp(existingItem.getCompletionTimestamp());
            item.setId(existingItem.getId());
        } else {
            item.setChecked(false);
            item.setCompletionTimestamp(null);
        }

        // 2-Tier & 3-Stage Notification Configuration
        View currentView = getView();
        boolean isClockAlarm = false;
        int preOffsetMins = 0;
        int postOffsetMins = 0;

        if (currentView != null && switchReminder != null && switchReminder.isChecked()) {
            SwitchMaterial switchClock = currentView.findViewById(R.id.switchClockAlarm);
            isClockAlarm = switchClock != null && switchClock.isChecked();

            View chip30m = currentView.findViewById(R.id.chipPre30m);
            View chip1h = currentView.findViewById(R.id.chipPre1h);
            View chip1d = currentView.findViewById(R.id.chipPre1d);

            if (chip30m instanceof Chip && ((Chip) chip30m).isChecked()) {
                preOffsetMins = 30;
            } else if (chip1h instanceof Chip && ((Chip) chip1h).isChecked()) {
                preOffsetMins = 60;
            } else if (chip1d instanceof Chip && ((Chip) chip1d).isChecked()) {
                preOffsetMins = 1440;
            }

            SwitchMaterial switchPost = currentView.findViewById(R.id.switchPostNotif);
            if (switchPost != null && switchPost.isChecked()) {
                postOffsetMins = 60;
            }
        }

        item.setClockAlarmEnabled(isClockAlarm);
        item.setPreNotificationOffsetMinutes(preOffsetMins);
        item.setPostNotificationOffsetMinutes(postOffsetMins);

        final boolean finalIsClockAlarm = isClockAlarm;
        final int finalPreMins = preOffsetMins;
        final int finalPostMins = postOffsetMins;

        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());
            long rowId;
            if (existingItem != null) {
                db.customSpaceDao().updateItem(item);
                rowId = item.getId();
                db.activityDao().insert(new ActivityRecord("Custom Space", "Updated", name, System.currentTimeMillis(), R.drawable.ic_sparkle));
            } else {
                rowId = db.customSpaceDao().insertItem(item);
                db.activityDao().insert(new ActivityRecord("Custom Space", "Added", name, System.currentTimeMillis(), R.drawable.ic_sparkle));
            }

            if (parentSpace != null && parentSpace.isStreakEnabled()) {
                List<TodoItem> todos = db.todoDao().getAllTodos();
                TodoItem matching = null;
                for (TodoItem t : todos) {
                    if (t.getSpaceName() != null && t.getSpaceName().equalsIgnoreCase(parentSpace.getName()) &&
                        t.getTitle() != null && t.getTitle().equalsIgnoreCase(name)) {
                        matching = t;
                        break;
                    }
                }
                if (matching == null) {
                    matching = new TodoItem();
                    matching.setTitle(name);
                    matching.setSpaceName(parentSpace.getName());
                    matching.setCountTowardsStreak(true);
                }
                matching.setCompleted(item.isChecked());
                if (matching.getId() == 0) {
                    db.todoDao().insert(matching);
                } else {
                    db.todoDao().update(matching);
                }
            }

            if (selectedReminderTimestamp != null && selectedReminderTimestamp > System.currentTimeMillis()) {
                scheduleReminder(rowId, name, selectedReminderTimestamp, finalIsClockAlarm, finalPreMins, finalPostMins);
            }

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    if (getView() != null) Navigation.findNavController(getView()).popBackStack();
                });
            }
        });
    }

    private void scheduleReminder(long itemId, String itemName, long timeInMillis, boolean isClockAlarm, int preOffsetMins, int postOffsetMins) {
        ReminderCoordinator coordinator = new ReminderCoordinator(requireContext());
        coordinator.schedule3StageReminders("CUSTOM", (int) itemId,
                "Custom Space Target",
                itemName,
                timeInMillis,
                R.drawable.ic_sparkle,
                "group_custom_space",
                isClockAlarm,
                preOffsetMins,
                postOffsetMins);
    }

    private void saveFileLocally(Uri uri) {
        Context context = getContext();
        if (context == null) return;
        
        AppExecutor.newSingleThreadExecutor().execute(() -> {
            String name = FileUtil.getFileName(context, uri);
            String mime = FileUtil.getMimeType(context, uri);
            String localPath = FileUtil.saveToInternalStorage(context, uri);
            
            if (isAdded() && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (!localPath.isEmpty()) {
                        documentUri = localPath;
                        documentName = name;
                        documentMimeType = mime;
                        tvFileName.setText(documentName);
                        btnRemoveFile.setVisibility(View.VISIBLE);
                    } else {
                        Toast.makeText(context, "Error attaching file", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void setupSmartSpaceItemAutoComplete(android.widget.AutoCompleteTextView autoCompleteTextView) {
        if (!isAdded() || getContext() == null) return;
        AppDatabase db = AppDatabase.getInstance(requireContext());
        AppExecutor.newSingleThreadExecutor().execute(() -> {
            List<String> recentNames = db.customSpaceDao().getRecentCustomSpaceItemNames();
            if (isAdded() && getActivity() != null && recentNames != null && !recentNames.isEmpty()) {
                getActivity().runOnUiThread(() -> {
                    if (getContext() != null) {
                        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, recentNames);
                        autoCompleteTextView.setAdapter(adapter);
                    }
                });
            }
        });

        autoCompleteTextView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedName = (String) parent.getItemAtPosition(position);
            AppExecutor.newSingleThreadExecutor().execute(() -> {
                CustomSpaceItem lastItem = db.customSpaceDao().getLastCustomSpaceItemByName(selectedName);
                if (lastItem != null && isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (lastItem.getQuantity() > 0 && etQuantity != null) {
                            etQuantity.setText(String.valueOf(lastItem.getQuantity()));
                        }
                        if (lastItem.getUnit() != null && !lastItem.getUnit().isEmpty() && etUnit != null) {
                            etUnit.setText(lastItem.getUnit());
                        }
                        if (lastItem.getNotes() != null && !lastItem.getNotes().isEmpty() && etNotes != null) {
                            etNotes.setText(lastItem.getNotes());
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
                        List<String> matches = db.customSpaceDao().searchCustomSpaceItemNames(query);
                        if (isAdded() && getActivity() != null && matches != null && !matches.isEmpty()) {
                            getActivity().runOnUiThread(() -> {
                                if (getContext() != null) {
                                    android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, matches);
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
}
