package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;

public class Memory extends Fragment {

    private RecyclerView rvSpacesGrid, rvCustomSections;
    private SpacesGridAdapter spacesGridAdapter;
    private CustomSpaceAdapter customSpaceAdapter;
    private View layoutCoreView, layoutChambersView, layoutDefaultCoreCards;
    private View layoutWorkspaceSelector, layoutChambersSelectionHeader;
    private TextView titleMemory, tvCustomSectionsTitle, tvSelectionCount;
    private ImageView btnChambersGrid;
    private MaterialButton btnDeleteSelectedChambers;

    private int currentActiveChamberId = 0;
    private int personalChamberId = 0;
    private boolean isGridMode = false;
    private final ExecutorService executor = AppExecutor.newSingleThreadExecutor();

    public Memory() {
        // Required empty public constructor
    }

    public static Memory newInstance() {
        return new Memory();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_memory, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutCoreView = view.findViewById(R.id.layoutCoreView);
        layoutChambersView = view.findViewById(R.id.layoutChambersView);
        layoutDefaultCoreCards = view.findViewById(R.id.layoutDefaultCoreCards);
        layoutWorkspaceSelector = view.findViewById(R.id.layoutWorkspaceSelector);
        layoutChambersSelectionHeader = view.findViewById(R.id.layoutChambersSelectionHeader);
        titleMemory = view.findViewById(R.id.titleMemory);
        tvCustomSectionsTitle = view.findViewById(R.id.tvCustomSectionsTitle);
        tvSelectionCount = view.findViewById(R.id.tvSelectionCount);
        btnChambersGrid = view.findViewById(R.id.btnChambersGrid);
        btnDeleteSelectedChambers = view.findViewById(R.id.btnDeleteSelectedChambers);

        if (layoutWorkspaceSelector != null) {
            layoutWorkspaceSelector.setOnClickListener(v -> showChamberPickerBottomSheet());
        }

        if (btnChambersGrid != null) {
            btnChambersGrid.setOnClickListener(v -> {
                isGridMode = !isGridMode;
                if (isGridMode) {
                    if (layoutCoreView != null) layoutCoreView.setVisibility(View.GONE);
                    if (layoutChambersView != null) layoutChambersView.setVisibility(View.VISIBLE);
                    btnChambersGrid.setImageResource(R.drawable.ic_view_list);
                    if (spacesGridAdapter != null) spacesGridAdapter.setSelectionMode(false);
                    loadSpaces();
                } else {
                    if (layoutCoreView != null) layoutCoreView.setVisibility(View.VISIBLE);
                    if (layoutChambersView != null) layoutChambersView.setVisibility(View.GONE);
                    btnChambersGrid.setImageResource(R.drawable.ic_view_grid);
                    loadCustomSections();
                }
            });
        }

        if (btnDeleteSelectedChambers != null) {
            btnDeleteSelectedChambers.setOnClickListener(v -> performBulkDeleteChambers());
        }

        View btnCloseChamberSelection = view.findViewById(R.id.btnCloseChamberSelection);
        if (btnCloseChamberSelection != null) {
            btnCloseChamberSelection.setOnClickListener(v -> {
                if (spacesGridAdapter != null) spacesGridAdapter.setSelectionMode(false);
            });
        }

        // Core Section Cards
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

        // Custom Sections RecyclerView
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
                public void onSpaceLongClick(CustomSpace space, View viewRef) {
                    // Optional long click
                }
            });
            rvCustomSections.setAdapter(customSpaceAdapter);
        }

        // Spaces Grid RecyclerView
        rvSpacesGrid = view.findViewById(R.id.rvSpacesGrid);
        if (rvSpacesGrid != null) {
            GridLayoutManager glm = new GridLayoutManager(getContext(), 2);
            rvSpacesGrid.setLayoutManager(glm);

            spacesGridAdapter = new SpacesGridAdapter(new SpacesGridAdapter.OnSpaceClickListener() {
                @Override
                public void onSpaceClick(SpacesGridAdapter.SpaceItem item) {
                    if (spacesGridAdapter != null && spacesGridAdapter.isSelectionMode()) {
                        if (!"Personal".equalsIgnoreCase(item.name) && !item.isCreateTile) {
                            spacesGridAdapter.toggleSelection(item.name);
                        }
                        return;
                    }

                    if ("Personal".equalsIgnoreCase(item.name)) {
                        currentActiveChamberId = personalChamberId;
                        isGridMode = false;
                        if (layoutCoreView != null) layoutCoreView.setVisibility(View.VISIBLE);
                        if (layoutChambersView != null) layoutChambersView.setVisibility(View.GONE);
                        if (btnChambersGrid != null) btnChambersGrid.setImageResource(R.drawable.ic_view_grid);
                        updateCoreVisibilityAndTitles(true, "Personal");
                        loadCustomSections();
                    } else {
                        executor.execute(() -> {
                            Context ctx = getContext();
                            if (ctx == null) return;
                            AppDatabase db = AppDatabase.getInstance(ctx);
                            List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
                            int targetId = 0;
                            String foundName = item.name;
                            for (CustomSpace s : allSpaces) {
                                if (item.name.equalsIgnoreCase(s.getName())) {
                                    targetId = s.getId();
                                    foundName = s.getName();
                                    break;
                                }
                            }
                            final int finalId = targetId;
                            final String finalName = foundName;
                            FragmentActivity act = getActivity();
                            if (act != null && isAdded()) {
                                act.runOnUiThread(() -> {
                                    if (finalId != 0) {
                                        currentActiveChamberId = finalId;
                                        isGridMode = false;
                                        if (layoutCoreView != null) layoutCoreView.setVisibility(View.VISIBLE);
                                        if (layoutChambersView != null) layoutChambersView.setVisibility(View.GONE);
                                        if (btnChambersGrid != null) btnChambersGrid.setImageResource(R.drawable.ic_view_grid);
                                        updateCoreVisibilityAndTitles(false, finalName);
                                        loadCustomSections();
                                    } else {
                                        Bundle args = new Bundle();
                                        args.putString("space_name", item.name);
                                        Navigation.findNavController(view).navigate(R.id.chamberDetailFragment, args);
                                    }
                                });
                            }
                        });
                    }
                }

                @Override
                public void onSpaceLongClick(SpacesGridAdapter.SpaceItem item, View v) {
                    if (!"Personal".equalsIgnoreCase(item.name) && !item.isCreateTile) {
                        if (spacesGridAdapter != null) {
                            spacesGridAdapter.setSelectionMode(true);
                            spacesGridAdapter.toggleSelection(item.name);
                        }
                    } else {
                        showChamberOptionsDialog(item, v);
                    }
                }

                @Override
                public void onCreateSpaceClick() {
                    createNewSpace(view);
                }

                @Override
                public void onSelectionChanged(int selectedCount) {
                    if (layoutChambersSelectionHeader != null && tvSelectionCount != null) {
                        if (selectedCount > 0) {
                            layoutChambersSelectionHeader.setVisibility(View.VISIBLE);
                            tvSelectionCount.setText(selectedCount + " selected");
                        } else {
                            layoutChambersSelectionHeader.setVisibility(View.GONE);
                            if (spacesGridAdapter != null) spacesGridAdapter.setSelectionMode(false);
                        }
                    }
                }
            });
            rvSpacesGrid.setAdapter(spacesGridAdapter);
        }

        // Add Collection FAB
        FloatingActionButton addCollectionFab = view.findViewById(R.id.addCollectionFab);
        if (addCollectionFab != null) {
            addCollectionFab.setOnClickListener(v -> navigateToCreateSection(view));
        }

        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void performBulkDeleteChambers() {
        if (spacesGridAdapter == null) return;
        Set<String> selected = spacesGridAdapter.getSelectedNames();
        if (selected.isEmpty()) return;

        Context context = getContext();
        if (context == null) return;

        new AlertDialog.Builder(context)
                .setTitle("Delete Selected Chambers")
                .setMessage("Are you sure you want to delete " + selected.size() + " chambers and all their nested sections?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    executor.execute(() -> {
                        AppDatabase db = AppDatabase.getInstance(context);
                        List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
                        for (CustomSpace s : allSpaces) {
                            if (selected.contains(s.getName())) {
                                List<CustomSpace> childSections = db.customSpaceDao().getSectionsForChamberSync(s.getId());
                                for (CustomSpace child : childSections) {
                                    db.customSpaceDao().deleteSpace(child);
                                }
                                db.customSpaceDao().deleteSpace(s);
                            }
                        }

                        currentActiveChamberId = personalChamberId;

                        FragmentActivity act = getActivity();
                        if (act != null && isAdded()) {
                            act.runOnUiThread(() -> {
                                Toast.makeText(context, selected.size() + " chambers deleted", Toast.LENGTH_SHORT).show();
                                spacesGridAdapter.setSelectionMode(false);
                                if (layoutChambersSelectionHeader != null) {
                                    layoutChambersSelectionHeader.setVisibility(View.GONE);
                                }
                                loadData();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showChamberPickerBottomSheet() {
        Context context = getContext();
        if (context == null) return;

        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(context);
            List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
            List<String> chamberNames = new ArrayList<>();
            List<Integer> chamberIds = new ArrayList<>();

            int pId = 0;
            for (CustomSpace s : allSpaces) {
                if ("Personal".equalsIgnoreCase(s.getName())) {
                    pId = s.getId();
                    break;
                }
            }
            if (pId == 0) {
                CustomSpace personal = new CustomSpace("Personal", R.drawable.ic_nav_home, null);
                personal.setChamber(true);
                personal.setChamberId(0);
                pId = (int) db.customSpaceDao().insertSpace(personal);
                allSpaces = db.customSpaceDao().getAllSpacesSync();
            }

            final int finalPersonalId = pId;
            chamberNames.add("Personal (Core Workspace)");
            chamberIds.add(finalPersonalId);

            for (CustomSpace s : allSpaces) {
                if (!"Personal".equalsIgnoreCase(s.getName()) && s.getChamberId() == 0) {
                    chamberNames.add(s.getName());
                    chamberIds.add(s.getId());
                }
            }
            chamberNames.add("+ Create New Chamber");
            chamberIds.add(-1);

            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    AlertDialog.Builder builder = new AlertDialog.Builder(context);
                    builder.setTitle("Select Chamber / Workspace");
                    builder.setItems(chamberNames.toArray(new String[0]), (dialog, which) -> {
                        int selectedId = chamberIds.get(which);
                        if (selectedId == -1) {
                            createNewSpace(getView());
                        } else {
                            currentActiveChamberId = selectedId;
                            boolean isPersonal = (selectedId == finalPersonalId);
                            String selectedName = chamberNames.get(which).split(" \\(")[0];
                            updateCoreVisibilityAndTitles(isPersonal, selectedName);
                            isGridMode = false;
                            if (layoutCoreView != null) layoutCoreView.setVisibility(View.VISIBLE);
                            if (layoutChambersView != null) layoutChambersView.setVisibility(View.GONE);
                            if (btnChambersGrid != null) btnChambersGrid.setImageResource(R.drawable.ic_view_grid);
                            loadCustomSections();
                        }
                    });
                    builder.show();
                });
            }
        });
    }

    private void updateCoreVisibilityAndTitles(boolean isPersonal, String chamberName) {
        if (titleMemory != null) {
            titleMemory.setText(chamberName);
        }
        if (layoutDefaultCoreCards != null) {
            layoutDefaultCoreCards.setVisibility(isPersonal ? View.VISIBLE : View.GONE);
        }
        if (tvCustomSectionsTitle != null) {
            if (isPersonal) {
                tvCustomSectionsTitle.setText("Custom Sections (Personal)");
            } else {
                tvCustomSectionsTitle.setText("Sections in " + chamberName);
            }
        }
    }

    private void loadData() {
        View view = getView();
        if (view != null) {
            updateCounts(view);
            loadCustomSections();
        }
        loadSpaces();
    }

    private void navigateToCreateSection(View view) {
        Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(appContext);
            List<CustomSpace> rootChambers = db.customSpaceDao().getAllSpacesSync();
            int pId = 0;
            for (CustomSpace c : rootChambers) {
                if ("Personal".equalsIgnoreCase(c.getName())) {
                    pId = c.getId();
                    break;
                }
            }
            if (pId == 0) {
                CustomSpace personal = new CustomSpace("Personal", R.drawable.ic_nav_home, null);
                personal.setChamber(true);
                personal.setChamberId(0);
                pId = (int) db.customSpaceDao().insertSpace(personal);
            }
            final int finalPersonalId = currentActiveChamberId != 0 ? currentActiveChamberId : pId;
            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    Bundle args = new Bundle();
                    args.putInt("chamber_id", finalPersonalId);
                    Navigation.findNavController(view).navigate(R.id.createSpaceFragment, args);
                });
            }
        });
    }

    private void loadCustomSections() {
        if (customSpaceAdapter == null) return;
        Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(appContext);
            List<CustomSpace> rootChambers = db.customSpaceDao().getAllSpacesSync();
            int pId = 0;
            for (CustomSpace c : rootChambers) {
                if ("Personal".equalsIgnoreCase(c.getName())) {
                    pId = c.getId();
                    break;
                }
            }
            if (personalChamberId == 0) {
                personalChamberId = pId != 0 ? pId : 1;
            }
            if (currentActiveChamberId == 0) {
                currentActiveChamberId = personalChamberId;
            }

            String activeName = "Personal";
            boolean isPersonal = true;
            for (CustomSpace c : rootChambers) {
                if (c.getId() == currentActiveChamberId) {
                    activeName = c.getName();
                    isPersonal = "Personal".equalsIgnoreCase(activeName);
                    break;
                }
            }

            List<CustomSpace> sections = db.customSpaceDao().getSectionsForChamberSync(currentActiveChamberId);
            SparseIntArray counts = new SparseIntArray();
            for (CustomSpace space : sections) {
                int count = db.customSpaceDao().getItemCountForSpace(space.getId());
                counts.put(space.getId(), count);
            }

            final boolean finalIsPersonal = isPersonal;
            final String finalActiveName = activeName;

            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    updateCoreVisibilityAndTitles(finalIsPersonal, finalActiveName);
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

        Context appContext = requireContext().getApplicationContext();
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

    private void showChamberOptionsDialog(SpacesGridAdapter.SpaceItem item, View view) {
        Context context = getContext();
        if (context == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_chamber_options, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogView.findViewById(R.id.optionRename).setOnClickListener(v -> {
            dialog.dismiss();
            showRenameDialog(item);
        });

        dialogView.findViewById(R.id.optionColor).setOnClickListener(v -> {
            dialog.dismiss();
            showColorPickerModal(item);
        });

        dialogView.findViewById(R.id.optionDelete).setOnClickListener(v -> {
            dialog.dismiss();
            if ("Personal".equalsIgnoreCase(item.name)) {
                Toast.makeText(getContext(), "Personal is a default space", Toast.LENGTH_SHORT).show();
            } else {
                deleteSpaceByName(item.name);
            }
        });

        dialog.show();
    }

    private void showRenameDialog(SpacesGridAdapter.SpaceItem item) {
        Context context = getContext();
        if (context == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Rename Chamber");
        
        final EditText input = new EditText(context);
        input.setText(item.name);
        input.setSelection(item.name.length());
        builder.setView(input);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                executor.execute(() -> {
                    Context ctx = getContext();
                    if (ctx == null) return;
                    AppDatabase db = AppDatabase.getInstance(ctx);
                    List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
                    for (CustomSpace s : allSpaces) {
                        if (item.name.equalsIgnoreCase(s.getName())) {
                            s.setName(newName);
                            db.customSpaceDao().updateSpace(s);
                            break;
                        }
                    }
                    FragmentActivity act = getActivity();
                    if (act != null && isAdded()) {
                        act.runOnUiThread(() -> {
                            Toast.makeText(ctx, "Renamed to " + newName, Toast.LENGTH_SHORT).show();
                            loadSpaces();
                            loadCustomSections();
                        });
                    }
                });
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void showColorPickerModal(SpacesGridAdapter.SpaceItem item) {
        Context context = getContext();
        if (context == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_chamber_color, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvSubtitle = dialogView.findViewById(R.id.tvColorSubtitle);
        if (tvSubtitle != null) {
            tvSubtitle.setText("Choose an accent for " + item.name);
        }

        final int[] selectedColorHolder = {0};

        dialogView.findViewById(R.id.swatchBlue).setOnClickListener(v -> selectedColorHolder[0] = Color.parseColor("#4A90E2"));
        dialogView.findViewById(R.id.swatchGreen).setOnClickListener(v -> selectedColorHolder[0] = Color.parseColor("#2D6A4F"));
        dialogView.findViewById(R.id.swatchPurple).setOnClickListener(v -> selectedColorHolder[0] = Color.parseColor("#7B61FF"));
        dialogView.findViewById(R.id.swatchAmber).setOnClickListener(v -> selectedColorHolder[0] = Color.parseColor("#FFB347"));
        dialogView.findViewById(R.id.swatchRose).setOnClickListener(v -> selectedColorHolder[0] = Color.parseColor("#FF6B6B"));
        dialogView.findViewById(R.id.swatchTeal).setOnClickListener(v -> selectedColorHolder[0] = Color.parseColor("#4ECDC4"));
        dialogView.findViewById(R.id.swatchGrey).setOnClickListener(v -> selectedColorHolder[0] = Color.parseColor("#95A5A6"));
        dialogView.findViewById(R.id.swatchDefault).setOnClickListener(v -> selectedColorHolder[0] = 0);

        dialogView.findViewById(R.id.btnResetColor).setOnClickListener(v -> {
            dialog.dismiss();
            saveChamberColor(item.name, 0);
        });

        dialogView.findViewById(R.id.btnDoneColor).setOnClickListener(v -> {
            dialog.dismiss();
            saveChamberColor(item.name, selectedColorHolder[0]);
        });

        dialog.show();
    }

    private void saveChamberColor(String spaceName, int colorCode) {
        executor.execute(() -> {
            Context ctx = getContext();
            if (ctx == null) return;
            if ("Personal".equalsIgnoreCase(spaceName)) {
                new PreferenceManager(ctx).setPersonalSpaceColor(colorCode);
            } else {
                AppDatabase db = AppDatabase.getInstance(ctx);
                List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
                for (CustomSpace s : allSpaces) {
                    if (spaceName.equalsIgnoreCase(s.getName())) {
                        s.setColorCode(colorCode);
                        db.customSpaceDao().updateSpace(s);
                        break;
                    }
                }
            }
            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    Toast.makeText(ctx, "Chamber colour updated", Toast.LENGTH_SHORT).show();
                    loadSpaces();
                    loadCustomSections();
                });
            }
        });
    }

    private void createNewSpace(View view) {
        executor.execute(() -> {
            Context ctx = getContext();
            if (ctx == null) return;
            AppDatabase db = AppDatabase.getInstance(ctx);
            List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
            
            int index = allSpaces.size() + 1;
            String spaceName = "Space " + index;
            boolean exists = true;
            while (exists) {
                exists = false;
                for (CustomSpace s : allSpaces) {
                    if (s.getName() != null && s.getName().equalsIgnoreCase(spaceName)) {
                        index++;
                        spaceName = "Space " + index;
                        exists = true;
                        break;
                    }
                }
            }
            
            final String finalSpaceName = spaceName;
            CustomSpace newSpace = new CustomSpace(finalSpaceName, R.drawable.v02_img_icons_household, null);
            newSpace.setChamber(true);
            newSpace.setChamberId(0);
            long newId = db.customSpaceDao().insertSpace(newSpace);

            currentActiveChamberId = (int) newId;
            isGridMode = false;

            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    Toast.makeText(ctx, finalSpaceName + " created & selected", Toast.LENGTH_SHORT).show();
                    if (layoutCoreView != null) layoutCoreView.setVisibility(View.VISIBLE);
                    if (layoutChambersView != null) layoutChambersView.setVisibility(View.GONE);
                    if (btnChambersGrid != null) btnChambersGrid.setImageResource(R.drawable.ic_view_grid);
                    loadData();
                });
            }
        });
    }

    private void deleteSpaceByName(String name) {
        executor.execute(() -> {
            Context ctx = getContext();
            if (ctx == null) return;
            AppDatabase db = AppDatabase.getInstance(ctx);
            List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
            CustomSpace targetSpace = null;
            for (CustomSpace s : allSpaces) {
                if (name.equalsIgnoreCase(s.getName())) {
                    targetSpace = s;
                    break;
                }
            }
            if (targetSpace != null) {
                List<CustomSpace> childSections = db.customSpaceDao().getSectionsForChamberSync(targetSpace.getId());
                for (CustomSpace child : childSections) {
                    db.customSpaceDao().deleteSpace(child);
                }
                db.customSpaceDao().deleteSpace(targetSpace);
            }

            currentActiveChamberId = personalChamberId;
            isGridMode = false;

            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    Toast.makeText(ctx, name + " deleted", Toast.LENGTH_SHORT).show();
                    if (layoutCoreView != null) layoutCoreView.setVisibility(View.VISIBLE);
                    if (layoutChambersView != null) layoutChambersView.setVisibility(View.GONE);
                    if (btnChambersGrid != null) btnChambersGrid.setImageResource(R.drawable.ic_view_grid);
                    loadData();
                });
            }
        });
    }

    private void loadSpaces() {
        if (spacesGridAdapter == null) return;
        executor.execute(() -> {
            Context ctx = getContext();
            if (ctx == null) return;
            AppDatabase db = AppDatabase.getInstance(ctx);
            List<CustomSpace> userSpaces = db.customSpaceDao().getAllSpacesSync();

            List<SpacesGridAdapter.SpaceItem> items = new ArrayList<>();
            
            // 1. Personal
            List<String> personalCollections = new ArrayList<>();
            personalCollections.add("Medicine");
            personalCollections.add("To-do");
            personalCollections.add("Shopping");
            personalCollections.add("Documents");
            personalCollections.add("Inventory");
            personalCollections.add("Reminders");
            int personalColor = new PreferenceManager(ctx).getPersonalSpaceColor();
            items.add(new SpacesGridAdapter.SpaceItem("Personal", personalCollections, personalColor, false));

            // 2. User created spaces from Room
            for (CustomSpace space : userSpaces) {
                if (!"Personal".equalsIgnoreCase(space.getName()) &&
                    space.getChamberId() == 0) {
                    List<CustomSpace> children = db.customSpaceDao().getSectionsForChamberSync(space.getId());
                    List<String> childNames = new ArrayList<>();
                    for (CustomSpace child : children) childNames.add(child.getName());
                    items.add(new SpacesGridAdapter.SpaceItem(space.getName(), childNames, space.getColorCode(), false));
                }
            }

            // 3. Create Space Tile
            items.add(new SpacesGridAdapter.SpaceItem("Create Space", new ArrayList<>(), 0, true));

            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    spacesGridAdapter.setItems(items);
                });
            }
        });
    }
}
