package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.ui.viewmodel.*;
import com.example.fridgewise.ui.activities.*;
import com.example.fridgewise.ui.bottomsheet.*;
import androidx.navigation.Navigation;

import com.example.fridgewise.R;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.TransitionManager;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ShoppingListFragment extends Fragment {

    private RecyclerView rvShoppingList;
    private ShoppingAdapter adapter;
    private List<ShoppingItem> shoppingItems = new ArrayList<>();
    private TextView tvItemCount, tvSelectionCount;
    private EditText etQuickAdd;
    private ImageButton btnQuickAdd, btnBack, btnShare;
    private View selectionToolbar, headerLayout;
    private FloatingActionButton fabAdd;
    private AppDatabase db;
    private View llEmptyState;
    private View layoutBatchSyncBar;
    private TextView tvBatchSyncCount;
    private com.google.android.material.button.MaterialButton btnBatchSyncAdd;
    private ImageView btnCloseBatchSync;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_shopping_list, container, false);

        db = AppDatabase.getInstance(requireContext());
        
        rvShoppingList = view.findViewById(R.id.rvShoppingList);
        tvItemCount = view.findViewById(R.id.tvItemCount);
        etQuickAdd = view.findViewById(R.id.etQuickAdd);
        btnQuickAdd = view.findViewById(R.id.btnQuickAdd);
        btnBack = view.findViewById(R.id.btnBack);
        btnShare = view.findViewById(R.id.btnShare);
        fabAdd = view.findViewById(R.id.fabAddShopping);
        llEmptyState = view.findViewById(R.id.ll_shopping_empty_state);
        selectionToolbar = view.findViewById(R.id.selectionToolbar);
        headerLayout = view.findViewById(R.id.layoutStandardHeader);
        tvSelectionCount = view.findViewById(R.id.tvSelectionCount);

        view.findViewById(R.id.btnCloseSelection).setOnClickListener(v -> exitSelectionMode());
        view.findViewById(R.id.btnBulkDelete).setOnClickListener(v -> bulkDelete());
        View btnBulkShare = view.findViewById(R.id.btnBulkShare);
        if (btnBulkShare != null) {
            btnBulkShare.setOnClickListener(v -> bulkShare());
        }

        ImageView btnSelectAllIcon = view.findViewById(R.id.btnSelectAllIcon);
        if (btnSelectAllIcon != null) {
            btnSelectAllIcon.setOnClickListener(v -> {
                HapticUtils.performHaptic(v);
                ViewAnimationUtils.animateCheck(v);
                boolean selectAll = adapter.getSelectedItems().size() < shoppingItems.size();
                if (selectAll) {
                    adapter.selectAll();
                    btnSelectAllIcon.setImageResource(R.drawable.ic_select_all);
                } else {
                    adapter.clearSelection();
                    btnSelectAllIcon.setImageResource(R.drawable.ic_select_all_off);
                }
            });
        }

        setupRecyclerView();
        loadItems();

        btnQuickAdd.setOnClickListener(v -> {
            String name = etQuickAdd.getText().toString().trim();
            if (!name.isEmpty()) {
                addQuickItem(name);
                etQuickAdd.setText("");
            } else {
                Toast.makeText(getContext(), "Please enter an item name", Toast.LENGTH_SHORT).show();
            }
        });

        btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        btnShare.setOnClickListener(v -> shareShoppingList());

        fabAdd.setOnClickListener(v -> showAddEditDialog(null));

        layoutBatchSyncBar = view.findViewById(R.id.layoutBatchInventorySyncBar);
        tvBatchSyncCount = view.findViewById(R.id.tvBatchSyncCount);
        btnBatchSyncAdd = view.findViewById(R.id.btnBatchSyncAdd);
        btnCloseBatchSync = view.findViewById(R.id.btnCloseBatchSync);

        if (btnCloseBatchSync != null) {
            btnCloseBatchSync.setOnClickListener(v -> {
                if (layoutBatchSyncBar != null) layoutBatchSyncBar.setVisibility(View.GONE);
            });
        }

        if (btnBatchSyncAdd != null) {
            btnBatchSyncAdd.setOnClickListener(v -> batchAddCheckedToInventory());
        }

        return view;
    }

    private void shareShoppingList() {
        if (shoppingItems.isEmpty()) {
            Toast.makeText(getContext(), "List is empty, nothing to share", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("🛒 My Shopping List from FridgeWise:\n\n");
        for (int i = 0; i < shoppingItems.size(); i++) {
            ShoppingItem item = shoppingItems.get(i);
            sb.append(i + 1).append(". ").append(item.getName());
            if (item.getQuantity() != null && !item.getQuantity().isEmpty()) {
                sb.append(" (").append(item.getQuantity());
                if (item.getUnit() != null && !item.getUnit().isEmpty()) {
                    sb.append(" ").append(item.getUnit());
                }
                sb.append(")");
            }
            if (item.isCompleted()) {
                sb.append(" ✅");
            }
            sb.append("\n");
        }

        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, "Share Shopping List via");
        startActivity(shareIntent);
    }

    private void setupRecyclerView() {
        adapter = new ShoppingAdapter();
        adapter.setOnItemClickListener(new ShoppingAdapter.OnItemClickListener() {
            @Override
            public void onEditClick(ShoppingItem item) {
                showAddEditDialog(item);
            }

            @Override
            public void onDeleteClick(ShoppingItem item) {
                deleteItem(item);
            }

            @Override
            public void onStatusChange(ShoppingItem item, boolean isCompleted) {
                updateItem(item);
                updateBatchSyncBarState();
            }

            @Override
            public void onSelectionModeChanged(boolean isSelectionMode) {
                if (isSelectionMode) enterSelectionMode();
                else exitSelectionMode();
            }

            @Override
            public void onSelectionCountChanged(int count) {
                if (tvSelectionCount != null) {
                    boolean isAll = count > 0 && count == shoppingItems.size();
                    tvSelectionCount.setText(isAll ? "All selected" : count + " selected");
                    ImageView btnIcon = getView() != null ? getView().findViewById(R.id.btnSelectAllIcon) : null;
                    if (btnIcon != null) btnIcon.setImageResource(isAll ? R.drawable.ic_select_all : R.drawable.ic_select_all_off);
                }
            }
        });
        rvShoppingList.setLayoutManager(new LinearLayoutManager(getContext()));
        rvShoppingList.setAdapter(adapter);

        setupSwipeToDelete();
    }

    private void setupSwipeToDelete() {
        new ItemTouchHelper(new SwipeToDeleteCallback(requireContext()) {
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && position < shoppingItems.size()) {
                    ShoppingItem itemToDelete = shoppingItems.get(position);
                    
                    deleteItem(itemToDelete);
                    Toast.makeText(requireContext(), itemToDelete.getName() + " deleted", Toast.LENGTH_SHORT).show();
                }
            }
        }).attachToRecyclerView(rvShoppingList);
    }

    private void enterSelectionMode() {
        if (selectionToolbar != null) selectionToolbar.setVisibility(View.VISIBLE);
        if (headerLayout != null) headerLayout.setVisibility(View.GONE);
        if (fabAdd != null) fabAdd.hide();
    }

    private void exitSelectionMode() {
        if (selectionToolbar != null) selectionToolbar.setVisibility(View.GONE);
        if (headerLayout != null) headerLayout.setVisibility(View.VISIBLE);
        if (adapter != null) adapter.clearSelection();
        if (fabAdd != null) fabAdd.show();
    }

    private void bulkDelete() {
        List<ShoppingItem> selectedItems = adapter.getSelectedItems();
        if (selectedItems.isEmpty()) return;

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Delete " + selectedItems.size() + " items?")
                .setMessage("This action cannot be undone.")
                .setPositiveButton("Delete Forever", (dialog, which) -> {
                    AppExecutor.newSingleThreadExecutor().execute(() -> {
                        for (ShoppingItem item : selectedItems) {
                            db.shoppingDao().delete(item);
                        }
                        if (isAdded() && getActivity() != null) {
                            requireActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Items deleted", Toast.LENGTH_SHORT).show();
                                exitSelectionMode();
                                loadItems();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateBatchSyncBarState() {
        if (layoutBatchSyncBar == null || tvBatchSyncCount == null || getView() == null) return;
        int checkedCount = 0;
        for (ShoppingItem item : shoppingItems) {
            if (item.isCompleted()) checkedCount++;
        }

        if (checkedCount > 0) {
            TransitionManager.beginDelayedTransition((ViewGroup) getView());
            layoutBatchSyncBar.setVisibility(View.VISIBLE);
            tvBatchSyncCount.setText(checkedCount + (checkedCount == 1 ? " item checked" : " items checked") + " ready for inventory");
        } else {
            TransitionManager.beginDelayedTransition((ViewGroup) getView());
            layoutBatchSyncBar.setVisibility(View.GONE);
        }
    }

    private void batchAddCheckedToInventory() {
        List<ShoppingItem> checkedItems = new ArrayList<>();
        for (ShoppingItem item : shoppingItems) {
            if (item.isCompleted()) {
                checkedItems.add(item);
            }
        }

        if (checkedItems.isEmpty()) {
            Toast.makeText(getContext(), "No completed items to add", Toast.LENGTH_SHORT).show();
            return;
        }

        android.content.Context context = getContext();
        if (context == null) return;

        AppExecutor.newSingleThreadExecutor().execute(() -> {
            AppDatabase database = AppDatabase.getInstance(context);
            java.util.Calendar cal = java.util.Calendar.getInstance();
            String purchaseDate = cal.get(java.util.Calendar.DAY_OF_MONTH) + "/" + (cal.get(java.util.Calendar.MONTH) + 1) + "/" + cal.get(java.util.Calendar.YEAR);
            cal.add(java.util.Calendar.DAY_OF_MONTH, 7);
            String expiryDate = cal.get(java.util.Calendar.DAY_OF_MONTH) + "/" + (cal.get(java.util.Calendar.MONTH) + 1) + "/" + cal.get(java.util.Calendar.YEAR);
            long timestamp = cal.getTimeInMillis();

            int addedCount = 0;
            for (ShoppingItem item : checkedItems) {
                double qty = 1.0;
                if (item.getQuantity() != null && !item.getQuantity().trim().isEmpty()) {
                    try {
                        qty = Double.parseDouble(item.getQuantity().trim());
                    } catch (Exception ignored) {
                        qty = 1.0;
                    }
                }

                String category = "Others";
                FoodItem food = new FoodItem(item.getName(), qty, item.getUnit() != null ? item.getUnit() : "pcs", category, purchaseDate, expiryDate);
                food.setExpiryTimestamp(timestamp);
                database.foodItemDao().insert(food);
                database.activityDao().insert(new ActivityRecord("Food Inventory", "Added from Shopping", item.getName(), System.currentTimeMillis(), CategoryUtils.getCategoryIcon(category)));
                addedCount++;
            }

            final int count = addedCount;
            if (isAdded() && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(context, "Added " + count + " items to Inventory! 🧊", Toast.LENGTH_LONG).show();
                    if (layoutBatchSyncBar != null) layoutBatchSyncBar.setVisibility(View.GONE);
                });
            }
        });
    }

    private void bulkShare() {
        List<ShoppingItem> selectedItems = adapter.getSelectedItems();
        if (selectedItems.isEmpty()) return;

        StringBuilder sb = new StringBuilder();
        sb.append("🛒 Shared Shopping Items from FridgeWise:\n\n");
        for (int i = 0; i < selectedItems.size(); i++) {
            ShoppingItem item = selectedItems.get(i);
            sb.append(i + 1).append(". ").append(item.getName());
            if (item.getQuantity() != null && !item.getQuantity().isEmpty()) {
                sb.append(" (").append(item.getQuantity());
                if (item.getUnit() != null && !item.getUnit().isEmpty()) {
                    sb.append(" ").append(item.getUnit());
                }
                sb.append(")");
            }
            if (item.isCompleted()) {
                sb.append(" ✅");
            }
            sb.append("\n");
        }

        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, "Share selected items via");
        startActivity(shareIntent);
    }

    private void loadItems() {
        new Thread(() -> {
            List<ShoppingItem> items = db.shoppingDao().getAllItems();
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    shoppingItems.clear();
                    shoppingItems.addAll(items);
                    adapter.setItems(shoppingItems);
                    updateHeader();
                    
                    if (llEmptyState != null) {
                        if (shoppingItems.isEmpty()) {
                            llEmptyState.setVisibility(View.VISIBLE);
                            rvShoppingList.setVisibility(View.GONE);
                        } else {
                            llEmptyState.setVisibility(View.GONE);
                            rvShoppingList.setVisibility(View.VISIBLE);
                        }
                    }
                });
            }
        }).start();
    }

    private void addQuickItem(String name) {
        ShoppingItem item = new ShoppingItem(name, "1", "", false);
        new Thread(() -> {
            db.shoppingDao().insert(item);
            loadItems();
        }).start();
    }

    private void updateItem(ShoppingItem item) {
        new Thread(() -> {
            db.shoppingDao().update(item);
            loadItems();
        }).start();
    }

    private void deleteItem(ShoppingItem item) {
        new Thread(() -> {
            db.shoppingDao().delete(item);
            loadItems();
        }).start();
    }

    private void updateHeader() {
        int count = shoppingItems.size();
        double totalBudget = 0.0;
        for (ShoppingItem item : shoppingItems) {
            totalBudget += item.getTotalPrice();
        }

        String countText = count + (count == 1 ? " item" : " items");
        if (totalBudget > 0) {
            tvItemCount.setText(String.format(Locale.getDefault(), "%s • Total Est: $%.2f", countText, totalBudget));
        } else {
            tvItemCount.setText(countText + " in your list");
        }
    }

    private void showAddEditDialog(ShoppingItem itemToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_shopping_item, null);
        builder.setView(dialogView);

        EditText etName = dialogView.findViewById(R.id.etItemName);
        EditText etQty = dialogView.findViewById(R.id.etItemQuantity);
        EditText etUnit = dialogView.findViewById(R.id.etItemUnit);
        EditText etPrice = dialogView.findViewById(R.id.etItemPrice);
        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);

        if (itemToEdit != null) {
            tvDialogTitle.setText("Edit Item");
            etName.setText(itemToEdit.getName());
            etQty.setText(itemToEdit.getQuantity());
            etUnit.setText(itemToEdit.getUnit());
            if (itemToEdit.getPrice() > 0) {
                etPrice.setText(String.valueOf(itemToEdit.getPrice()));
            }
        } else {
            tvDialogTitle.setText("Add New Item");
        }

        builder.setPositiveButton(itemToEdit == null ? "Add" : "Update", (dialog, which) -> {
            String name = etName.getText().toString().trim();
            String qty = etQty.getText().toString().trim();
            String unit = etUnit.getText().toString().trim();
            String priceStr = etPrice != null ? etPrice.getText().toString().trim() : "";
            double price = 0.0;
            if (!priceStr.isEmpty()) {
                try {
                    price = Double.parseDouble(priceStr);
                } catch (Exception ignored) {
                    price = 0.0;
                }
            }

            if (!name.isEmpty()) {
                if (itemToEdit == null) {
                    ShoppingItem newItem = new ShoppingItem(name, qty, unit, false, price);
                    new Thread(() -> {
                        db.shoppingDao().insert(newItem);
                        loadItems();
                    }).start();
                } else {
                    itemToEdit.setName(name);
                    itemToEdit.setQuantity(qty);
                    itemToEdit.setUnit(unit);
                    itemToEdit.setPrice(price);
                    updateItem(itemToEdit);
                }
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.create().show();
    }
}
