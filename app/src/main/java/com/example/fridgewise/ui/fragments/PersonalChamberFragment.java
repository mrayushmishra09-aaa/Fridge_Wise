package com.example.fridgewise.ui.fragments;

import android.os.Bundle;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fridgewise.R;
import com.example.fridgewise.adapter.CustomSpaceAdapter;
import com.example.fridgewise.data.AppDatabase;
import com.example.fridgewise.model.CustomSpace;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import com.example.fridgewise.util.AppExecutor;

import java.util.List;
import java.util.concurrent.ExecutorService;

public class PersonalChamberFragment extends Fragment {

    private RecyclerView rvCustomSections;
    private CustomSpaceAdapter customSpaceAdapter;
    private final ExecutorService executor = AppExecutor.newSingleThreadExecutor();

    public PersonalChamberFragment() {
        // Required empty public constructor
    }

    public static PersonalChamberFragment newInstance() {
        return new PersonalChamberFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_personal_chamber, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnBackSpaces = view.findViewById(R.id.btnBackSpaces);
        if (btnBackSpaces != null) {
            btnBackSpaces.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        }

        View btnChamberOptions = view.findViewById(R.id.btnChamberOptions);
        if (btnChamberOptions != null) {
            btnChamberOptions.setOnClickListener(v -> Toast.makeText(getContext(), "Personal Chamber Options", Toast.LENGTH_SHORT).show());
        }

        MaterialCardView cardMedicine = view.findViewById(R.id.cardMedicine);
        if (cardMedicine != null) {
            cardMedicine.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.med_section));
        }

        MaterialCardView cardTodo = view.findViewById(R.id.cardTodo);
        if (cardTodo != null) {
            cardTodo.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.todoListFragment));
        }

        MaterialCardView cardInventory = view.findViewById(R.id.cardInventory);
        if (cardInventory != null) {
            cardInventory.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_inventory));
        }

        MaterialCardView cardShopping = view.findViewById(R.id.cardShopping);
        if (cardShopping != null) {
            cardShopping.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.shoppingListFragment));
        }

        MaterialCardView cardDocs = view.findViewById(R.id.cardDocs);
        if (cardDocs != null) {
            cardDocs.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.documentListFragment));
        }

        rvCustomSections = view.findViewById(R.id.rvCustomSections);
        if (rvCustomSections != null) {
            rvCustomSections.setLayoutManager(new LinearLayoutManager(getContext()));
            customSpaceAdapter = new CustomSpaceAdapter(new CustomSpaceAdapter.OnSpaceClickListener() {
                @Override
                public void onSpaceClick(CustomSpace space) {
                    Bundle args = new Bundle();
                    args.putSerializable("space", space);
                    Navigation.findNavController(view).navigate(R.id.customSpaceInventoryFragment, args);
                }

                @Override
                public void onSpaceLongClick(CustomSpace space, View view) {
                    // Optional
                }
            });
            rvCustomSections.setAdapter(customSpaceAdapter);
        }

        FloatingActionButton addCollectionFab = view.findViewById(R.id.addCollectionFab);
        if (addCollectionFab != null) {
            addCollectionFab.setOnClickListener(v -> {
                android.content.Context appContext = requireContext().getApplicationContext();
                executor.execute(() -> {
                    AppDatabase db = AppDatabase.getInstance(appContext);
                    List<CustomSpace> rootChambers = db.customSpaceDao().getAllSpacesSync();
                    int personalId = 0;
                    for (CustomSpace c : rootChambers) {
                        if ("Personal".equalsIgnoreCase(c.getName())) {
                            personalId = c.getId();
                            break;
                        }
                    }
                    if (personalId == 0) {
                        CustomSpace personal = new CustomSpace("Personal", R.drawable.ic_nav_home, null);
                        personal.setChamber(true);
                        personal.setChamberId(0);
                        personalId = (int) db.customSpaceDao().insertSpace(personal);
                    }
                    final int finalPersonalId = personalId;
                    FragmentActivity act = getActivity();
                    if (act != null && isAdded()) {
                        act.runOnUiThread(() -> {
                            Bundle args = new Bundle();
                            args.putInt("chamber_id", finalPersonalId);
                            Navigation.findNavController(view).navigate(R.id.createSpaceFragment, args);
                        });
                    }
                });
            });
        }

        updateCounts(view);
        loadCustomSections();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            updateCounts(getView());
            loadCustomSections();
        }
    }

    private void loadCustomSections() {
        if (customSpaceAdapter == null) return;
        android.content.Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(appContext);
            List<CustomSpace> rootChambers = db.customSpaceDao().getAllSpacesSync();
            int personalId = 0;
            for (CustomSpace c : rootChambers) {
                if ("Personal".equalsIgnoreCase(c.getName())) {
                    personalId = c.getId();
                    break;
                }
            }
            List<CustomSpace> sections = db.customSpaceDao().getSectionsForChamberSync(personalId);
            SparseIntArray counts = new SparseIntArray();
            for (CustomSpace space : sections) {
                int count = db.customSpaceDao().getItemCountForSpace(space.getId());
                counts.put(space.getId(), count);
            }
            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    customSpaceAdapter.setSpaces(sections, counts);
                });
            }
        });
    }

    private void updateCounts(View view) {
        if (view == null) return;

        TextView tvMedicineCount = view.findViewById(R.id.tvMedicineCount);
        TextView tvTodoCount = view.findViewById(R.id.tvTodoCount);
        TextView tvInventoryCount = view.findViewById(R.id.tvInventoryCount);
        TextView tvShoppingCount = view.findViewById(R.id.tvShoppingCount);
        TextView tvDocsCount = view.findViewById(R.id.tvDocsCount);

        android.content.Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(appContext);
            int medCount = db.medicineDao().getAllMedicines().size();
            int todoCount = db.todoDao().getAllTodos().size();
            int foodCount = db.foodItemDao().getAllItems().size();
            int shoppingCount = db.shoppingDao().getAllItems().size();
            int docsCount = db.documentDao().getAllDocuments().size();

            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    if (tvMedicineCount != null) tvMedicineCount.setText(medCount + (medCount == 1 ? " reminder" : " reminders"));
                    if (tvTodoCount != null) tvTodoCount.setText(todoCount + (todoCount == 1 ? " task" : " tasks"));
                    if (tvInventoryCount != null) tvInventoryCount.setText(foodCount + (foodCount == 1 ? " food item" : " food items"));
                    if (tvShoppingCount != null) tvShoppingCount.setText(shoppingCount + (shoppingCount == 1 ? " item" : " items"));
                    if (tvDocsCount != null) tvDocsCount.setText(docsCount + (docsCount == 1 ? " document" : " documents"));
                });
            }
        });
    }
}
