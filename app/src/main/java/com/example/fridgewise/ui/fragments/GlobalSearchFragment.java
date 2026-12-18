package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.util.SecurityManager;
import com.example.fridgewise.ui.viewmodel.*;
import com.example.fridgewise.ui.activities.*;
import com.example.fridgewise.ui.bottomsheet.*;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class GlobalSearchFragment extends Fragment {

    private SearchView searchView;
    private RecyclerView rvFood, rvMed, rvDoc, rvShopping, rvTodo, rvSpace;
    private TextView tvFoodHeader, tvMedHeader, tvDocHeader, tvShoppingHeader, tvTodoHeader, tvSpaceHeader, tvEmptyMessage;
    private LinearLayout llEmptyState;

    private FoodAdapter foodAdapter;
    private MedicineAdapter medAdapter;
    private DocumentAdapter docAdapter;
    private ShoppingAdapter shoppingAdapter;
    private TodoAdapter todoAdapter;
    private CustomSpaceItemAdapter spaceAdapter;

    private List<FoodItem> allFood = new ArrayList<>();
    private List<MedicineEntity> allMeds = new ArrayList<>();
    private List<DocumentItem> allDocs = new ArrayList<>();
    private List<ShoppingItem> allShopping = new ArrayList<>();
    private List<TodoItem> allTodos = new ArrayList<>();
    private List<CustomSpaceItem> allSpaceItems = new ArrayList<>();
    private Map<Integer, CustomSpace> spaceMap = new HashMap<>();

    public GlobalSearchFragment() {
        // Required empty public constructor
    }

    public static GlobalSearchFragment newInstance() {
        return new GlobalSearchFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_global_search, container, false);

        searchView = view.findViewById(R.id.searchView);
        rvFood = view.findViewById(R.id.rvFoodResults);
        rvMed = view.findViewById(R.id.rvMedResults);
        rvDoc = view.findViewById(R.id.rvDocResults);
        rvShopping = view.findViewById(R.id.rvShoppingResults);
        rvTodo = view.findViewById(R.id.rvTodoResults);
        rvSpace = view.findViewById(R.id.rvSpaceResults);

        tvFoodHeader = view.findViewById(R.id.tvFoodHeader);
        tvMedHeader = view.findViewById(R.id.tvMedHeader);
        tvDocHeader = view.findViewById(R.id.tvDocHeader);
        tvShoppingHeader = view.findViewById(R.id.tvShoppingHeader);
        tvTodoHeader = view.findViewById(R.id.tvTodoHeader);
        tvSpaceHeader = view.findViewById(R.id.tvSpaceHeader);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        llEmptyState = view.findViewById(R.id.llEmptyState);

        setupAdapters();
        setupSearchListeners(view);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAllData();
    }

    private void setupAdapters() {
        foodAdapter = new FoodAdapter(new FoodAdapter.onItemClickListener() {
            @Override
            public void onEditClick(FoodItem foodItem) { navigateToEdit(foodItem); }
            @Override
            public void onDeleteClick(FoodItem foodItem) { navigateToEdit(foodItem); }
            @Override
            public void onInfoClick(FoodItem foodItem) {
                FoodInfoBottomSheet sheet = FoodInfoBottomSheet.newInstance(foodItem);
                sheet.show(getChildFragmentManager(), "food_info");
            }
            @Override public void onSelectionModeChanged(boolean isSelectionMode) {}
            @Override public void onSelectionCountChanged(int count) {}
        });
        rvFood.setLayoutManager(new LinearLayoutManager(getContext()));
        rvFood.setAdapter(foodAdapter);

        medAdapter = new MedicineAdapter(new ArrayList<>(), new MedicineAdapter.OnMedicineClickListener()  {
            @Override public void onReminderToggle(MedicineEntity medicine, boolean isChecked) { medicine.setReminderOn(isChecked); updateMedicine(medicine); }
            @Override public void onTakeDose(MedicineEntity medicine) {}
            @Override public void onEditClick(MedicineEntity medicine) { navigateToEditMed(medicine); }
            @Override public void onDeleteClick(MedicineEntity medicine) { navigateToEditMed(medicine); }
            @Override public void onSelectionModeChanged(boolean isSelectionMode) {}
            @Override public void onSelectionCountChanged(int count) {}
        });
        rvMed.setLayoutManager(new LinearLayoutManager(getContext()));
        rvMed.setAdapter(medAdapter);

        docAdapter = new DocumentAdapter(new DocumentAdapter.OnDocumentClickListener() {
            @Override public void onEditClick(DocumentItem document) { navigateToEditDoc(document); }
            @Override public void onDeleteClick(DocumentItem document) { navigateToEditDoc(document); }
            @Override public void onDownloadClick(DocumentItem document) {}
            @Override public void onSelectionModeChanged(boolean isSelectionMode) {}
            @Override public void onSelectionCountChanged(int count) {}
        });
        rvDoc.setLayoutManager(new LinearLayoutManager(getContext()));
        rvDoc.setAdapter(docAdapter);

        shoppingAdapter = new ShoppingAdapter();
        shoppingAdapter.setOnItemClickListener(new ShoppingAdapter.OnItemClickListener() {
            @Override public void onEditClick(ShoppingItem item) { Navigation.findNavController(getView()).navigate(R.id.shoppingListFragment); }
            @Override public void onDeleteClick(ShoppingItem item) { Navigation.findNavController(getView()).navigate(R.id.shoppingListFragment); }
            @Override public void onStatusChange(ShoppingItem item, boolean isCompleted) { updateShopping(item); }
            @Override public void onSelectionModeChanged(boolean isSelectionMode) {}
            @Override public void onSelectionCountChanged(int count) {}
        });
        rvShopping.setLayoutManager(new LinearLayoutManager(getContext()));
        rvShopping.setAdapter(shoppingAdapter);

        todoAdapter = new TodoAdapter(new ArrayList<>());
        todoAdapter.setOnTodoItemClickListener(new TodoAdapter.OnTodoItemClickListener() {
            @Override public void onEditClick(TodoItem item) { Navigation.findNavController(getView()).navigate(R.id.todoListFragment); }
            @Override public void onDeleteClick(TodoItem item) { Navigation.findNavController(getView()).navigate(R.id.todoListFragment); }
            @Override public void onStatusChange(TodoItem item, boolean isCompleted) { updateTodo(item, isCompleted); }
            @Override public void onSelectionModeChanged(boolean isSelectionMode) {}
            @Override public void onSelectionCountChanged(int count) {}
        });
        rvTodo.setLayoutManager(new LinearLayoutManager(getContext()));
        rvTodo.setAdapter(todoAdapter);

        spaceAdapter = new CustomSpaceItemAdapter(new CustomSpaceItemAdapter.OnItemClickListener() {
            @Override public void onItemClick(CustomSpaceItem item) { navigateToEditSpaceItem(item); }
            @Override public void onDeleteClick(CustomSpaceItem item) { deleteSpaceItem(item); }
            @Override public void onCheckChanged(CustomSpaceItem item, boolean isChecked) { item.setChecked(isChecked); updateSpaceItem(item); }
            @Override public void onLongClick(CustomSpaceItem item) {}
            @Override public void onEyeClick(CustomSpaceItem item) {
                NoteDetailBottomSheet sheet = NoteDetailBottomSheet.newInstance(item.getName(), item.getNotes());
                sheet.show(getChildFragmentManager(), "note_detail");
            }
        });
        rvSpace.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSpace.setAdapter(spaceAdapter);
    }

    private void loadAllData() {
        AppDatabase db = AppDatabase.getInstance(requireContext());
        Executors.newSingleThreadExecutor().execute(() -> {
            allFood = db.foodItemDao().getAllItems();
            allMeds = db.medicineDao().getAllMedicines();
            allDocs = db.documentDao().getAllDocuments();
            allShopping = db.shoppingDao().getAllItems();
            allTodos = db.todoDao().getAllTodos();
            allSpaceItems = db.customSpaceDao().getAllCustomSpaceItemsSync();

            List<CustomSpace> spaces = db.customSpaceDao().getAllSpacesSync();
            spaceMap.clear();
            for (CustomSpace s : spaces) {
                spaceMap.put(s.getId(), s);
            }

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    if (searchView != null) {
                        performSearch(searchView.getQuery().toString());
                    }
                });
            }
        });
    }

    private void performSearch(String query) {
        if (query.trim().isEmpty()) {
            hideAll();
            llEmptyState.setVisibility(View.VISIBLE);
            tvEmptyMessage.setText(R.string.type_to_find_anything);
            return;
        }

        String q = query.toLowerCase().trim();
        SecurityManager sec = SecurityManager.getInstance(requireContext());

        boolean showFood = true, showMed = true, showDoc = true, showShopping = true, showTodo = true, showSpace = true;
        View viewRoot = getView();
        if (viewRoot != null) {
            ChipGroup chipGroup = viewRoot.findViewById(R.id.chipGroupSearchFilter);
            if (chipGroup != null) {
                int checkedId = chipGroup.getCheckedChipId();
                if (checkedId == R.id.chipFood) {
                    showMed = false; showDoc = false; showShopping = false; showTodo = false; showSpace = false;
                } else if (checkedId == R.id.chipMedicine) {
                    showFood = false; showDoc = false; showShopping = false; showTodo = false; showSpace = false;
                } else if (checkedId == R.id.chipShopping) {
                    showFood = false; showMed = false; showDoc = false; showTodo = false; showSpace = false;
                } else if (checkedId == R.id.chipTodo) {
                    showFood = false; showMed = false; showDoc = false; showShopping = false; showSpace = false;
                }
            }
        }

        List<FoodItem> filteredFood = showFood ? allFood.stream()
                .filter(i -> i.getName().toLowerCase().contains(q) || i.getCategory().toLowerCase().contains(q))
                .collect(Collectors.toList()) : new ArrayList<>();

        List<MedicineEntity> filteredMeds = showMed ? allMeds.stream()
                .filter(i -> i.getMedicineName().toLowerCase().contains(q) || i.getMedicineType().toLowerCase().contains(q))
                .collect(Collectors.toList()) : new ArrayList<>();

        List<DocumentItem> filteredDocs = showDoc ? allDocs.stream()
                .filter(i -> i.getName().toLowerCase().contains(q) || i.getCategory().toLowerCase().contains(q))
                .collect(Collectors.toList()) : new ArrayList<>();

        List<ShoppingItem> filteredShopping = showShopping ? allShopping.stream()
                .filter(i -> i.getName().toLowerCase().contains(q))
                .collect(Collectors.toList()) : new ArrayList<>();

        List<TodoItem> filteredTodos = showTodo ? allTodos.stream()
                .filter(i -> i.getTitle().toLowerCase().contains(q) || i.getNote().toLowerCase().contains(q))
                .collect(Collectors.toList()) : new ArrayList<>();

        List<CustomSpaceItem> filteredSpace = showSpace ? allSpaceItems.stream()
                .filter(i -> {
                    CustomSpace parent = spaceMap.get(i.getSpaceId());
                    if (parent != null) {
                        if (parent.isHidden() && !sec.isSpaceUnlockedInSession(parent.getId())) {
                            return false;
                        }
                        if (parent.isProtected() && !sec.isSpaceUnlockedInSession(parent.getId())) {
                            return false;
                        }
                    }
                    return i.getName().toLowerCase().contains(q) || (i.getNotes() != null && i.getNotes().toLowerCase().contains(q));
                })
                .collect(Collectors.toList()) : new ArrayList<>();

        updateUI(filteredFood, filteredMeds, filteredDocs, filteredShopping, filteredTodos, filteredSpace);
    }

    private void updateUI(List<FoodItem> food, List<MedicineEntity> meds, List<DocumentItem> docs, List<ShoppingItem> shopping, List<TodoItem> todos, List<CustomSpaceItem> spaces) {
        boolean hasResults = !food.isEmpty() || !meds.isEmpty() || !docs.isEmpty() || !shopping.isEmpty() || !todos.isEmpty() || !spaces.isEmpty();

        tvFoodHeader.setVisibility(food.isEmpty() ? View.GONE : View.VISIBLE);
        rvFood.setVisibility(food.isEmpty() ? View.GONE : View.VISIBLE);
        foodAdapter.setFoodList(food);

        tvMedHeader.setVisibility(meds.isEmpty() ? View.GONE : View.VISIBLE);
        rvMed.setVisibility(meds.isEmpty() ? View.GONE : View.VISIBLE);
        medAdapter.updateList(meds);

        tvDocHeader.setVisibility(docs.isEmpty() ? View.GONE : View.VISIBLE);
        rvDoc.setVisibility(docs.isEmpty() ? View.GONE : View.VISIBLE);
        docAdapter.setDocs(docs);

        tvShoppingHeader.setVisibility(shopping.isEmpty() ? View.GONE : View.VISIBLE);
        rvShopping.setVisibility(shopping.isEmpty() ? View.GONE : View.VISIBLE);
        shoppingAdapter.setItems(shopping);

        tvTodoHeader.setVisibility(todos.isEmpty() ? View.GONE : View.VISIBLE);
        rvTodo.setVisibility(todos.isEmpty() ? View.GONE : View.VISIBLE);
        todoAdapter.updateList(todos);

        tvSpaceHeader.setVisibility(spaces.isEmpty() ? View.GONE : View.VISIBLE);
        rvSpace.setVisibility(spaces.isEmpty() ? View.GONE : View.VISIBLE);
        spaceAdapter.setItems(spaces, null);

        if (hasResults) {
            llEmptyState.setVisibility(View.GONE);
        } else {
            llEmptyState.setVisibility(View.VISIBLE);
            tvEmptyMessage.setText(R.string.no_items_found);
        }
    }

    private void hideAll() {
        tvFoodHeader.setVisibility(View.GONE); rvFood.setVisibility(View.GONE);
        tvMedHeader.setVisibility(View.GONE); rvMed.setVisibility(View.GONE);
        tvDocHeader.setVisibility(View.GONE); rvDoc.setVisibility(View.GONE);
        tvShoppingHeader.setVisibility(View.GONE); rvShopping.setVisibility(View.GONE);
        tvTodoHeader.setVisibility(View.GONE); rvTodo.setVisibility(View.GONE);
        tvSpaceHeader.setVisibility(View.GONE); rvSpace.setVisibility(View.GONE);
    }

    private void setupSearchListeners(View view) {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) { performSearch(query); return true; }
            @Override public boolean onQueryTextChange(String newText) { performSearch(newText); return true; }
        });

        ChipGroup chipGroup = view.findViewById(R.id.chipGroupSearchFilter);
        if (chipGroup != null) {
            chipGroup.setOnCheckedChangeListener((group, checkedId) -> performSearch(searchView.getQuery().toString()));
        }
    }

    private void navigateToEdit(FoodItem food) {
        Bundle args = new Bundle(); args.putSerializable("foodItem", food);
        Navigation.findNavController(getView()).navigate(R.id.addItemFragment, args);
    }

    private void navigateToEditMed(MedicineEntity med) {
        Bundle args = new Bundle(); args.putSerializable(MedicineAddFragment.ARG_MEDICINE, med);
        Navigation.findNavController(getView()).navigate(R.id.medicineAddFragment, args);
    }

    private void navigateToEditDoc(DocumentItem doc) {
        Bundle args = new Bundle(); args.putSerializable("document", doc);
        Navigation.findNavController(getView()).navigate(R.id.addDocumentFragment, args);
    }

    private void navigateToEditSpaceItem(CustomSpaceItem item) {
        Bundle args = new Bundle(); args.putSerializable("space_item", item);
        Navigation.findNavController(getView()).navigate(R.id.addSpaceItemFragment, args);
    }

    private void updateMedicine(MedicineEntity med) {
        android.content.Context appContext = requireContext().getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> AppDatabase.getInstance(appContext).medicineDao().update(med));
    }

    private void updateShopping(ShoppingItem item) {
        android.content.Context appContext = requireContext().getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> AppDatabase.getInstance(appContext).shoppingDao().update(item));
    }

    private void updateTodo(TodoItem item, boolean isCompleted) {
        item.setCompleted(isCompleted);
        android.content.Context appContext = requireContext().getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> AppDatabase.getInstance(appContext).todoDao().update(item));
    }

    private void updateSpaceItem(CustomSpaceItem item) {
        android.content.Context appContext = requireContext().getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> AppDatabase.getInstance(appContext).customSpaceDao().updateItem(item));
    }

    private void deleteSpaceItem(CustomSpaceItem item) {
        android.content.Context appContext = requireContext().getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase.getInstance(appContext).customSpaceDao().deleteItem(item);
            if (isAdded()) requireActivity().runOnUiThread(() -> loadAllData());
        });
    }
}
