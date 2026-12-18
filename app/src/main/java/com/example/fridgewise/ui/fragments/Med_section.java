package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.ui.viewmodel.*;
import com.example.fridgewise.ui.activities.*;
import com.example.fridgewise.ui.bottomsheet.*;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;

import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.navigation.Navigation;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Med_section extends Fragment {

    private MedicineAdapter adaptor;
    private List<MedicineEntity> medicineList = new ArrayList<>();
    private TextView tvProgressDoses, tvSelectionCount;
    private LinearProgressIndicator progressDoses;
    private View llEmptyState, selectionToolbar, layoutStandardHeader;
    private RecyclerView rvMedicine;
    private FloatingActionButton btnAddMedicine;

    public Med_section() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_med_section, container, false);

        ImageView backBtn = view.findViewById(R.id.backBtn_medsec);
        backBtn.setOnClickListener(v -> {
            Navigation.findNavController(v).popBackStack();
        });

        btnAddMedicine = view.findViewById(R.id.btnAddMedicine);
        btnAddMedicine.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.medicineAddFragment);
        });

        View btnInfo = view.findViewById(R.id.btnInfo_med);
        btnInfo.setOnClickListener(v -> {
            AboutMedicineBottomSheet bottomSheet = new AboutMedicineBottomSheet();
            bottomSheet.show(getChildFragmentManager(), "AboutMedicineBottomSheet");
        });

        // Selection Toolbar Setup
        selectionToolbar = view.findViewById(R.id.selectionToolbar);
        layoutStandardHeader = view.findViewById(R.id.layoutStandardHeader);
        tvSelectionCount = view.findViewById(R.id.tvSelectionCount);

        view.findViewById(R.id.btnCloseSelection).setOnClickListener(v -> exitSelectionMode());
        view.findViewById(R.id.btnBulkDelete).setOnClickListener(v -> bulkDelete());
        View btnSelectAllIcon = view.findViewById(R.id.btnSelectAllIcon);
        if (btnSelectAllIcon != null) {
            btnSelectAllIcon.setOnClickListener(v -> {
                if (adaptor != null) adaptor.selectAll();
            });
        }

        rvMedicine = view.findViewById(R.id.rvMedicine);
        llEmptyState = view.findViewById(R.id.ll_med_empty_state);
        rvMedicine.setLayoutManager(new LinearLayoutManager(requireContext()));

        adaptor = new MedicineAdapter(medicineList, new MedicineAdapter.OnMedicineClickListener() {
            @Override
            public void onReminderToggle(MedicineEntity medicine, boolean isChecked) {
                medicine.setReminderOn(isChecked);
                updateMedicine(medicine);
            }

            @Override
            public void onTakeDose(MedicineEntity medicine) {
                logDose(medicine);
            }

            @Override
            public void onEditClick(MedicineEntity medicine) {
                Bundle args = new Bundle();
                args.putSerializable(MedicineAddFragment.ARG_MEDICINE, medicine);
                Navigation.findNavController(view).navigate(R.id.medicineAddFragment, args);
            }

            @Override
            public void onDeleteClick(MedicineEntity medicine) {
                deleteMedicine(medicine);
            }

            @Override
            public void onSelectionModeChanged(boolean isSelectionMode) {
                if (isSelectionMode) enterSelectionMode();
                else exitSelectionMode();
            }

            @Override
            public void onSelectionCountChanged(int count) {
                if (tvSelectionCount != null) {
                    tvSelectionCount.setText(count + " selected");
                }
            }
        });
        rvMedicine.setAdapter(adaptor);

        setupSwipeToDelete();

        tvProgressDoses = view.findViewById(R.id.tvProgressDoses);
        progressDoses = view.findViewById(R.id.progressDoses);

        loadMedicines();

        return view;
    }

    private void setupSwipeToDelete() {
        new ItemTouchHelper(new SwipeToDeleteCallback(requireContext()) {
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (adaptor != null && position != RecyclerView.NO_POSITION && position < medicineList.size()) {
                    MedicineEntity itemToDelete = medicineList.get(position);
                    deleteMedicine(itemToDelete);
                    Toast.makeText(requireContext(), "Medicine deleted", Toast.LENGTH_SHORT).show();
                }
            }
        }).attachToRecyclerView(rvMedicine);
    }

    private void enterSelectionMode() {
        if (selectionToolbar != null) selectionToolbar.setVisibility(View.VISIBLE);
        if (layoutStandardHeader != null) layoutStandardHeader.setVisibility(View.GONE);
        if (btnAddMedicine != null) btnAddMedicine.hide();
    }

    private void exitSelectionMode() {
        if (selectionToolbar != null) selectionToolbar.setVisibility(View.GONE);
        if (layoutStandardHeader != null) layoutStandardHeader.setVisibility(View.VISIBLE);
        if (adaptor != null) adaptor.clearSelection();
        if (btnAddMedicine != null) btnAddMedicine.show();
    }

    private void bulkDelete() {
        List<MedicineEntity> selectedItems = adaptor.getSelectedMedicines();
        if (selectedItems.isEmpty()) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete " + selectedItems.size() + " medicines?")
                .setMessage("This action cannot be undone.")
                .setPositiveButton("Delete Forever", (dialog, which) -> {
                    new Thread(() -> {
                        Context context = requireContext();
                        for (MedicineEntity medicine : selectedItems) {
                            AppDatabase.getInstance(context).medicineDao().delete(medicine);

                            // Cancel scheduled alarm
                            int notificationId = NotificationHelper.generateId("MEDICINE", medicine.getId());
                            NotificationHelper.cancelNotification(context, notificationId);
                        }
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Medicines deleted", Toast.LENGTH_SHORT).show();
                                exitSelectionMode();
                                loadMedicines();
                            });
                        }
                    }).start();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void logDose(MedicineEntity medicine) {
        Context context = getContext();
        if (context == null) return;

        String today = new SimpleDateFormat("d/M/yyyy", Locale.getDefault()).format(new Date());
        medicine.setLastTakenDate(today);

        // Update inventory
        try {
            double currentQty = Double.parseDouble(medicine.getQuantity());
            double dosage = Double.parseDouble(medicine.getDosage());
            if (currentQty >= dosage) {
                medicine.setQuantity(String.valueOf(currentQty - dosage));
            }
        } catch (Exception e) {
            // If parsing fails, we just don't update quantity
        }

        new Thread(() -> {
            AppDatabase.getInstance(context).medicineDao().update(medicine);
            if (isAdded()) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(context, "Dose logged for " + medicine.getMedicineName(), Toast.LENGTH_SHORT).show();
                    loadMedicines(); // Refresh UI
                });
            }
        }).start();
    }

    private void updateMedicine(MedicineEntity medicine) {
        Context context = getContext();
        if (context == null) return;
        new Thread(() -> {
            AppDatabase.getInstance(context).medicineDao().update(medicine);
        }).start();
    }

    private void deleteMedicine(MedicineEntity medicine) {
        Context context = getContext();
        if (context == null) return;
        new Thread(() -> {
            AppDatabase.getInstance(context).medicineDao().delete(medicine);
            
            // Cancel scheduled alarm
            int notificationId = NotificationHelper.generateId("MEDICINE", medicine.getId());
            NotificationHelper.cancelNotification(context, notificationId);

            if (isAdded()) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(context, "Medicine deleted", Toast.LENGTH_SHORT).show();
                    loadMedicines();
                });
            }
        }).start();
    }

    private void loadMedicines() {
        Context context = getContext();
        if (context == null) return;
        new Thread(() -> {
            List<MedicineEntity> list = AppDatabase.getInstance(context).medicineDao().getAllMedicines();
            
            // Smart Sorting: Not taken first, then taken
            String today = new SimpleDateFormat("d/M/yyyy", Locale.getDefault()).format(new Date());
            list.sort((m1, m2) -> {
                boolean t1 = today.equals(m1.getLastTakenDate());
                boolean t2 = today.equals(m2.getLastTakenDate());
                
                if (t1 != t2) {
                    return t1 ? 1 : -1; // Not taken (false) comes before taken (true)
                }
                
                // Secondary sort: By Time
                return m1.getStartTime().compareToIgnoreCase(m2.getStartTime());
            });

            if (isAdded()) {
                getActivity().runOnUiThread(() -> {
                    medicineList.clear();
                    medicineList.addAll(list);
                    adaptor.updateList(medicineList);
                    updateProgress();
                    
                    if (llEmptyState != null && rvMedicine != null) {
                        if (medicineList.isEmpty()) {
                            llEmptyState.setVisibility(View.VISIBLE);
                            rvMedicine.setVisibility(View.GONE);
                        } else {
                            llEmptyState.setVisibility(View.GONE);
                            rvMedicine.setVisibility(View.VISIBLE);
                        }
                    }
                });
            }
        }).start();
    }

    private void updateProgress() {
        if (medicineList == null || tvProgressDoses == null || progressDoses == null) return;

        int totalDoses = medicineList.size();
        int takenDoses = 0;
        String today = new SimpleDateFormat("d/M/yyyy", Locale.getDefault()).format(new Date());

        for (MedicineEntity medicine : medicineList) {
            if (today.equals(medicine.getLastTakenDate())) {
                takenDoses++;
            }
        }

        tvProgressDoses.setText(takenDoses + " of " + totalDoses + " doses taken");
        if (totalDoses > 0) {
            int progress = (int) ((takenDoses / (float) totalDoses) * 100);
            progressDoses.setProgress(progress, true);
        } else {
            progressDoses.setProgress(0, true);
        }
    }
}
