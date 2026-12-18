package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.ui.viewmodel.*;
import com.example.fridgewise.ui.activities.*;
import com.example.fridgewise.ui.bottomsheet.*;
import com.example.fridgewise.ui.dialog.SecurityAuthDialog;

import com.example.fridgewise.R;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Vibrator;
import android.content.Context;
import android.net.Uri;
import android.webkit.MimeTypeMap;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.transition.TransitionManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;

public class CustomSpaceInventoryFragment extends Fragment {

    private static final String ARG_SPACE = "space";
    private CustomSpace currentSpace;
    private CustomSpaceViewModel viewModel;
    private RecyclerView recyclerView;
    private CustomSpaceItemAdapter adapter;
    private List<CustomSpaceItem> allItems = new ArrayList<>();
    private boolean isGrid = false;
    private boolean isBannerCollapsed = false;
    
    private TextView tvBannerMsg, tvProgressPercent, tvSelectionCount;
    private LinearProgressIndicator progressOverall;
    private View layoutBanner, layoutEmptyState, layoutStandardHeader, layoutSelectionHeader;

    public static CustomSpaceInventoryFragment newInstance(CustomSpace space) {
        CustomSpaceInventoryFragment fragment = new CustomSpaceInventoryFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_SPACE, space);
        fragment.setArguments(args);
        return fragment;
    }

    private ActivityResultLauncher<String> multiFilePickerLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            currentSpace = (CustomSpace) getArguments().getSerializable(ARG_SPACE);
        }
        viewModel = new ViewModelProvider(this).get(CustomSpaceViewModel.class);
        if (currentSpace != null) {
            viewModel.setSpaceId(currentSpace.getId());
        }

        multiFilePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetMultipleContents(),
            uris -> {
                if (uris != null && !uris.isEmpty()) {
                    importMultipleSpaceFiles(uris);
                }
            }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_custom_space_inventory, container, false);

        tvBannerMsg = view.findViewById(R.id.tvBannerMsg);
        tvProgressPercent = view.findViewById(R.id.tvProgressPercent);
        progressOverall = view.findViewById(R.id.progressOverall);
        layoutBanner = view.findViewById(R.id.layoutBanner);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        layoutStandardHeader = view.findViewById(R.id.layoutStandardHeader);
        layoutSelectionHeader = view.findViewById(R.id.layoutSelectionHeader);
        tvSelectionCount = view.findViewById(R.id.tvSelectionCount);
        TextView tvTitle = view.findViewById(R.id.tvSpaceTitle);

        if (currentSpace == null) {
            tvTitle.setText(R.string.unknown_space);
            return view;
        }

        tvTitle.setText(currentSpace.getName());

        if (currentSpace.isProtected()) {
            com.example.fridgewise.util.SecurityManager sec = com.example.fridgewise.util.SecurityManager.getInstance(requireContext());
            if (!sec.isSpaceUnlockedInSession(currentSpace.getId())) {
                SecurityAuthDialog authDialog = SecurityAuthDialog.newInstance(currentSpace, new SecurityAuthDialog.AuthCallback() {
                    @Override
                    public void onAuthenticated() {
                        sec.unlockSpaceSession(currentSpace.getId());
                    }

                    @Override
                    public void onCanceled() {
                        if (isAdded()) {
                            Navigation.findNavController(view).popBackStack();
                        }
                    }
                });
                authDialog.show(getParentFragmentManager(), "inventory_auth_dialog");
            }
        }

        ImageView btnToggleBanner = view.findViewById(R.id.btnToggleBanner);
        btnToggleBanner.setOnClickListener(v -> {
            isBannerCollapsed = !isBannerCollapsed;
            if (getView() != null) {
                androidx.transition.TransitionManager.beginDelayedTransition((ViewGroup) getView());
            }
            int visibility = isBannerCollapsed ? View.GONE : View.VISIBLE;
            if (currentSpace != null && currentSpace.isHasCheckbox()) {
                progressOverall.setVisibility(visibility);
                tvProgressPercent.setVisibility(visibility);
            }
            btnToggleBanner.setRotation(isBannerCollapsed ? 90f : 270f);
        });
        
        // Professional Polish: Set banner color based on space theme
        if (currentSpace.getColorCode() != 0) {
            layoutBanner.setBackgroundTintList(ColorStateList.valueOf(currentSpace.getColorCode()));
            layoutBanner.setBackgroundTintMode(PorterDuff.Mode.SRC_ATOP);
        }
        
        // Hide progress elements if checkbox is not enabled for this space
        if (!currentSpace.isHasCheckbox()) {
            progressOverall.setVisibility(View.GONE);
            tvProgressPercent.setVisibility(View.GONE);
            view.findViewById(R.id.tvProgressLabel).setVisibility(View.GONE);
            tvBannerMsg.setText(String.format("Manage your %s effectively!", currentSpace.getName()));
        }

        recyclerView = view.findViewById(R.id.rvSpaceItems);
        PreferenceManager prefManager = new PreferenceManager(requireContext());
        
        adapter = new CustomSpaceItemAdapter(new CustomSpaceItemAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(CustomSpaceItem item) {
                if (Boolean.TRUE.equals(viewModel.getIsSelectionMode().getValue())) {
                    viewModel.toggleSelection(item.getId());
                } else {
                    Bundle args = new Bundle();
                    args.putInt("arg_space_id", currentSpace.getId());
                    args.putSerializable("arg_item", item);
                    if (getView() != null) {
                        Navigation.findNavController(getView()).navigate(R.id.addSpaceItemFragment, args);
                    }
                }
            }

            @Override
            public void onLongClick(CustomSpaceItem item) {
                if (!Boolean.TRUE.equals(viewModel.getIsSelectionMode().getValue())) {
                    provideHapticFeedback();
                    viewModel.enterSelectionMode(item.getId());
                }
            }

            @Override
            public void onDeleteClick(CustomSpaceItem item) {
                deleteItem(item, -1);
            }

            @Override
            public void onCheckChanged(CustomSpaceItem item, boolean isChecked) {
                item.setChecked(isChecked);
                if (isChecked) {
                    item.setCompletionTimestamp(System.currentTimeMillis());
                    provideHapticFeedback();
                } else {
                    item.setCompletionTimestamp(null);
                }
                viewModel.updateItem(item);
            }

            @Override
            public void onEyeClick(CustomSpaceItem item) {
                NoteDetailBottomSheet sheet = NoteDetailBottomSheet.newInstance(item.getName(), item.getNotes());
                sheet.show(getChildFragmentManager(), "note_detail");
            }
        });
        recyclerView.setAdapter(adapter);

        ImageView btnViewToggle = view.findViewById(R.id.btnViewToggle);
        String savedMode = prefManager.getCustomSpaceViewMode();
        int initialSpan = "EXPLORER".equals(savedMode) ? 3 : ("GRID".equals(savedMode) ? 2 : 1);
        updateViewMode(initialSpan, btnViewToggle);

        if (btnViewToggle != null) {
            btnViewToggle.setVisibility(View.VISIBLE);
            btnViewToggle.setOnClickListener(v -> {
                String mode = prefManager.getCustomSpaceViewMode();
                int nextSpan;
                if ("LIST".equals(mode) || mode.isEmpty()) nextSpan = 2;
                else if ("GRID".equals(mode)) nextSpan = 3;
                else nextSpan = 1;

                String nextModeStr = (nextSpan == 3) ? "EXPLORER" : ((nextSpan == 2) ? "GRID" : "LIST");
                prefManager.setCustomSpaceViewMode(nextModeStr);
                updateViewMode(nextSpan, btnViewToggle);
            });
        }

        setupQuickInputBar(view);

        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            allItems = items;
            applySortAndFilter();
            updateBannerProgress();
            toggleEmptyState();
        });

        viewModel.getIsSelectionMode().observe(getViewLifecycleOwner(), isSelectionMode -> {
            layoutStandardHeader.setVisibility(isSelectionMode ? View.GONE : View.VISIBLE);
            layoutSelectionHeader.setVisibility(isSelectionMode ? View.VISIBLE : View.GONE);
            adapter.setSelectionState(isSelectionMode, viewModel.getSelectedIds().getValue());
        });

        ImageView btnSelectAllIcon = view.findViewById(R.id.btnSelectAllIcon);

        viewModel.getSelectedIds().observe(getViewLifecycleOwner(), selectedIds -> {
            int count = selectedIds.size();
            boolean isAll = count > 0 && count == allItems.size();
            if (isAll) {
                tvSelectionCount.setText(R.string.all_selected);
                if (btnSelectAllIcon != null) btnSelectAllIcon.setImageResource(R.drawable.ic_select_all);
            } else {
                tvSelectionCount.setText(getString(R.string.items_selected, count));
                if (btnSelectAllIcon != null) btnSelectAllIcon.setImageResource(R.drawable.ic_select_all_off);
            }
            adapter.setSelectionState(Boolean.TRUE.equals(viewModel.getIsSelectionMode().getValue()), selectedIds);
        });

        if (btnSelectAllIcon != null) {
            btnSelectAllIcon.setOnClickListener(v -> {
                HapticUtils.performHaptic(v);
                ViewAnimationUtils.animateCheck(v);
                boolean selectAll = viewModel.getSelectedIds().getValue() == null || viewModel.getSelectedIds().getValue().size() < allItems.size();
                if (selectAll) {
                    viewModel.selectAll(allItems);
                    btnSelectAllIcon.setImageResource(R.drawable.ic_select_all);
                } else {
                    viewModel.deselectAll();
                    btnSelectAllIcon.setImageResource(R.drawable.ic_select_all_off);
                }
            });
        }

        viewModel.getCurrentSpace().observe(getViewLifecycleOwner(), space -> {
            if (space != null) {
                currentSpace = space;
                tvTitle.setText(currentSpace.getName());
                viewModel.autoRemoveExpiredItems(currentSpace.getAutoRemoveDuration());
            }
        });

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        view.findViewById(R.id.btnCloseSelection).setOnClickListener(v -> viewModel.exitSelectionMode());
        view.findViewById(R.id.btnDeleteSelected).setOnClickListener(v -> showBulkDeleteConfirmation());
        view.findViewById(R.id.btnDuplicateSelected).setOnClickListener(v -> duplicateSelectedItems());
        view.findViewById(R.id.btnShareSelected).setOnClickListener(v -> bulkShare());
        view.findViewById(R.id.btnMoreOptions).setOnClickListener(this::showMoreOptions);

        view.findViewById(R.id.fabAddItem).setOnClickListener(v -> {
            HapticUtils.performHaptic(v);
            if (currentSpace != null) {
                if (currentSpace.isHasAttachments()) {
                    String[] options = {"⚡ Quick Import Multiple Files / Photos", "📝 Add Item Details / Form"};
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Add to " + currentSpace.getName())
                            .setItems(options, (dialog, which) -> {
                                if (which == 0) {
                                    multiFilePickerLauncher.launch("*/*");
                                } else {
                                    Bundle args = new Bundle();
                                    args.putInt("arg_space_id", currentSpace.getId());
                                    Navigation.findNavController(v).navigate(R.id.addSpaceItemFragment, args);
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                } else {
                    Bundle args = new Bundle();
                    args.putInt("arg_space_id", currentSpace.getId());
                    Navigation.findNavController(v).navigate(R.id.addSpaceItemFragment, args);
                }
            }
        });

        View layoutCollapsibleSearch = view.findViewById(R.id.layoutCollapsibleSearch);
        ImageView btnSearchToggle = view.findViewById(R.id.btnSearchToggle);
        SearchView searchView = view.findViewById(R.id.searchView);

        if (btnSearchToggle != null && layoutCollapsibleSearch != null) {
            btnSearchToggle.setOnClickListener(v -> {
                TransitionManager.beginDelayedTransition((ViewGroup) view);
                if (layoutCollapsibleSearch.getVisibility() == View.VISIBLE) {
                    layoutCollapsibleSearch.setVisibility(View.GONE);
                    if (searchView != null) searchView.setQuery("", false);
                } else {
                    layoutCollapsibleSearch.setVisibility(View.VISIBLE);
                    if (searchView != null) {
                        searchView.setIconified(false);
                        searchView.requestFocus();
                    }
                }
            });
        }

        if (searchView != null) {
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    filterItems(query);
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    filterItems(newText);
                    return true;
                }
            });
        }

        setupSwipeToDelete();

        return view;
    }

    private void toggleEmptyState() {
        if (allItems.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            
            ImageView ivEmpty = layoutEmptyState.findViewById(R.id.ivEmptyIllustration);
            if (ivEmpty != null) {
                ivEmpty.setImageResource(currentSpace.getIconResId());
                if (currentSpace.getColorCode() != 0) {
                    ivEmpty.setImageTintList(ColorStateList.valueOf(currentSpace.getColorCode()));
                }
            }
        } else {
            layoutEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void setupSwipeToDelete() {
        SwipeToDeleteCallback swipeCallback = new SwipeToDeleteCallback(requireContext()) {
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int swipeDir) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && position < allItems.size()) {
                    CustomSpaceItem item = allItems.get(position);
                    deleteItem(item, position);
                }
            }

            @Override
            public int getSwipeDirs(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                if (Boolean.TRUE.equals(viewModel.getIsSelectionMode().getValue())) return 0;
                return super.getSwipeDirs(recyclerView, viewHolder);
            }
        };

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(swipeCallback);
        itemTouchHelper.attachToRecyclerView(recyclerView);
    }

    private void showBulkDeleteConfirmation() {
        int count = viewModel.getSelectedIds().getValue() != null ? viewModel.getSelectedIds().getValue().size() : 0;
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.delete_items_title, count))
                .setMessage(R.string.bulk_delete_message)
                .setPositiveButton(R.string.bulk_delete_confirm, (dialog, which) -> {
                    viewModel.deleteSelectedItems();
                    Toast.makeText(getContext(), count + " items deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .setIcon(R.drawable.outline_delete_24)
                .show();
    }

    private void bulkShare() {
        Set<Integer> selectedIds = viewModel.getSelectedIds().getValue();
        if (selectedIds == null || selectedIds.isEmpty()) return;

        List<CustomSpaceItem> selectedItems = new ArrayList<>();
        for (CustomSpaceItem item : allItems) {
            if (selectedIds.contains(item.getId())) {
                selectedItems.add(item);
            }
        }

        if (selectedItems.isEmpty()) return;

        StringBuilder sb = new StringBuilder();
        sb.append("📂 Items from Space: ").append(currentSpace.getName()).append("\n\n");
        for (int i = 0; i < selectedItems.size(); i++) {
            CustomSpaceItem item = selectedItems.get(i);
            sb.append(i + 1).append(". ").append(item.getName());
            sb.append(" (").append(item.getQuantity()).append(" ").append(item.getUnit()).append(")");
            if (item.getDate() != null && !item.getDate().isEmpty()) {
                sb.append(" - Date: ").append(item.getDate());
            }
            if (item.isChecked()) {
                sb.append(" ✅");
            }
            sb.append("\n");
            if (item.getNotes() != null && !item.getNotes().isEmpty()) {
                sb.append("   - ").append(item.getNotes()).append("\n");
            }
        }

        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, "Share space items via");
        startActivity(shareIntent);
    }

    private void duplicateSelectedItems() {
        Set<Integer> selectedIds = viewModel.getSelectedIds().getValue();
        if (selectedIds == null || selectedIds.isEmpty()) return;

        int count = 0;
        for (CustomSpaceItem item : allItems) {
            if (selectedIds.contains(item.getId())) {
                viewModel.duplicateItem(item);
                count++;
            }
        }
        viewModel.exitSelectionMode();
        Toast.makeText(getContext(), count == 1 ? "Item duplicated" : count + " items duplicated", Toast.LENGTH_SHORT).show();
    }

    private void provideHapticFeedback() {
        Vibrator v = (Vibrator) requireContext().getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null && v.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(50);
            }
        }
    }

    private void updateBannerProgress() {
        if (!currentSpace.isHasCheckbox()) {
            return;
        }

        if (allItems.isEmpty()) {
            progressOverall.setProgress(0);
            tvProgressPercent.setText("0% Completed");
            tvBannerMsg.setText(String.format("Add some items to your %s!", currentSpace.getName()));
            return;
        }

        int total = allItems.size();
        int completed = 0;
        for (CustomSpaceItem item : allItems) {
            if (item.isChecked()) completed++;
        }

        int percent = (completed * 100) / total;
        progressOverall.setProgress(percent);
        tvProgressPercent.setText(String.format("%d%% Completed", percent));

        // Dynamic Professional Messages
        if (percent == 0) {
            tvBannerMsg.setText(String.format("Get started with your %s tasks!", currentSpace.getName()));
        } else if (percent < 50) {
            tvBannerMsg.setText(String.format("You're making progress on your %s!", currentSpace.getName()));
        } else if (percent < 100) {
            tvBannerMsg.setText(String.format("Almost there! Keep going with your %s.", currentSpace.getName()));
        } else {
            tvBannerMsg.setText(String.format("Excellent! All %s tasks completed.", currentSpace.getName()));
            Toast.makeText(getContext(), "🎉 All tasks completed!", Toast.LENGTH_SHORT).show();
        }
    }

    private void showMoreOptions(View v) {
        PopupMenu popup = new PopupMenu(getContext(), v);
        popup.getMenu().add("Sort & Filter...");
        popup.getMenu().add("Edit Space");
        popup.getMenu().add("Delete Space");

        popup.setOnMenuItemClickListener(item -> {
            String title = item.getTitle() != null ? item.getTitle().toString() : "";
            if ("Sort & Filter...".equals(title)) {
                SortFilterBottomSheet sheet = SortFilterBottomSheet.newInstance(activeSortMode, activeSortLetter, (mode, letter) -> {
                    activeSortMode = mode;
                    activeSortLetter = letter;
                    applySortAndFilter();
                });
                sheet.show(getChildFragmentManager(), "sort_filter_sheet");
            } else if ("Edit Space".equals(title)) {
                Bundle args = new Bundle();
                args.putSerializable("custom_space", currentSpace);
                Navigation.findNavController(v).navigate(R.id.createSpaceFragment, args);
            } else if ("Delete Space".equals(title)) {
                deleteSpace();
            }
            return true;
        });
        popup.show();
    }

    private void setupQuickInputBar(View view) {
        View layoutQuickAdd = view.findViewById(R.id.layoutQuickAdd);
        EditText etQuickInputName = view.findViewById(R.id.etQuickInputName);
        View btnQuickAddPlus = view.findViewById(R.id.btnQuickAddPlus);

        if (currentSpace != null && currentSpace.isHasQuickInput()) {
            if (layoutQuickAdd != null) layoutQuickAdd.setVisibility(View.VISIBLE);

            Runnable performQuickAdd = () -> {
                if (etQuickInputName != null) {
                    String name = etQuickInputName.getText().toString().trim();
                    if (!name.isEmpty() && currentSpace != null) {
                        CustomSpaceItem newItem = new CustomSpaceItem(
                            currentSpace.getId(),
                            name,
                            1.0,
                            "pcs",
                            "",
                            null,
                            ""
                        );
                        viewModel.insertItem(newItem);
                        etQuickInputName.setText("");
                        Toast.makeText(getContext(), "Added: " + name, Toast.LENGTH_SHORT).show();
                    }
                }
            };

            if (btnQuickAddPlus != null) {
                btnQuickAddPlus.setOnClickListener(v -> performQuickAdd.run());
            }

            if (etQuickInputName != null) {
                etQuickInputName.setOnEditorActionListener((v, actionId, event) -> {
                    performQuickAdd.run();
                    return true;
                });
            }
        } else {
            if (layoutQuickAdd != null) layoutQuickAdd.setVisibility(View.GONE);
        }
    }

    private void updateViewMode(int spanCount, ImageView btnViewToggle) {
        if (spanCount == 3) {
            recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 3));
            if (adapter != null) adapter.setGridView(true);
            if (btnViewToggle != null) btnViewToggle.setImageResource(R.drawable.v02_img_icons_doccc);
        } else if (spanCount == 2) {
            recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 2));
            if (adapter != null) adapter.setGridView(true);
            if (btnViewToggle != null) btnViewToggle.setImageResource(R.drawable.ic_view_grid);
        } else {
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            if (adapter != null) adapter.setGridView(false);
            if (btnViewToggle != null) btnViewToggle.setImageResource(R.drawable.ic_view_list);
        }
    }

    private void deleteSpace() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Space")
                .setMessage("Are you sure you want to delete this entire space? All items inside will be lost.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    viewModel.deleteSpace(currentSpace);
                    Toast.makeText(getContext(), "Space deleted", Toast.LENGTH_SHORT).show();
                    if (getView() != null) {
                        Navigation.findNavController(getView()).popBackStack();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private SortFilterBottomSheet.SortMode activeSortMode = SortFilterBottomSheet.SortMode.AZ;
    private String activeSortLetter = "All";
    private String activeSearchQuery = "";

    private void filterItems(String query) {
        this.activeSearchQuery = query != null ? query : "";
        applySortAndFilter();
    }

    private void applySortAndFilter() {
        List<CustomSpaceItem> result = new ArrayList<>();
        if (allItems == null) return;

        for (CustomSpaceItem item : allItems) {
            String name = item.getName() != null ? item.getName() : "";
            boolean matchesSearch = activeSearchQuery.isEmpty() || name.toLowerCase().contains(activeSearchQuery.toLowerCase());
            
            boolean matchesLetter = "All".equalsIgnoreCase(activeSortLetter) || 
                    (!name.isEmpty() && String.valueOf(name.charAt(0)).equalsIgnoreCase(activeSortLetter));

            if (matchesSearch && matchesLetter) {
                result.add(item);
            }
        }

        if (activeSortMode == SortFilterBottomSheet.SortMode.ZA) {
            result.sort((a, b) -> (b.getName() != null ? b.getName() : "").compareToIgnoreCase(a.getName() != null ? a.getName() : ""));
        } else if (activeSortMode == SortFilterBottomSheet.SortMode.NEWEST) {
            result.sort((a, b) -> Integer.compare(b.getId(), a.getId()));
        } else if (activeSortMode == SortFilterBottomSheet.SortMode.PRIORITY) {
            result.sort((a, b) -> {
                long aTs = a.getReminderTimestamp() != null ? a.getReminderTimestamp() : Long.MAX_VALUE;
                long bTs = b.getReminderTimestamp() != null ? b.getReminderTimestamp() : Long.MAX_VALUE;
                return Long.compare(aTs, bTs);
            });
        } else {
            result.sort((a, b) -> (a.getName() != null ? a.getName() : "").compareToIgnoreCase(b.getName() != null ? b.getName() : ""));
        }

        if (adapter != null) {
            adapter.setItems(result, currentSpace);
        }
    }

    private void deleteItem(CustomSpaceItem item, int position) {
        viewModel.deleteItem(item);
        Toast.makeText(requireContext(), item.getName() + " deleted", Toast.LENGTH_SHORT).show();
    }

    private void importMultipleSpaceFiles(List<Uri> uris) {
        Context context = getContext();
        if (context == null || currentSpace == null || uris == null || uris.isEmpty()) return;

        Toast.makeText(context, "Importing " + uris.size() + " files...", Toast.LENGTH_SHORT).show();

        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);
            int count = 0;
            for (Uri uri : uris) {
                try {
                    String localPath = FileUtil.saveToInternalStorage(context, uri);
                    String fileName = getFileNameFromUri(context, uri);
                    CustomSpaceItem item = new CustomSpaceItem(currentSpace.getId(), fileName, 1.0, "file", "", null, "Imported file");
                    item.setDocumentUri(localPath);
                    item.setDocumentName(fileName);
                    item.setDocumentMimeType(context.getContentResolver().getType(uri));
                    db.customSpaceDao().insertItem(item);
                    count++;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            final int imported = count;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "Imported " + imported + " files successfully!", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private String getFileNameFromUri(Context context, Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            try (android.database.Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (index != -1) result = cursor.getString(index);
                }
            } catch (Exception ignored) {}
        }
        if (result == null) {
            result = uri.getPath();
            if (result != null) {
                int cut = result.lastIndexOf('/');
                if (cut != -1) result = result.substring(cut + 1);
            }
        }
        return (result != null && !result.isEmpty()) ? result : "Space_Item_" + System.currentTimeMillis();
    }
}
