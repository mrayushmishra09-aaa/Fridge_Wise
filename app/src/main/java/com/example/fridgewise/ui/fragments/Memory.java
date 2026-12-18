package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.navigation.Navigation;

import java.util.ArrayList;
import java.util.List;
import com.example.fridgewise.util.AppExecutor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

public class Memory extends Fragment {

    private RecyclerView rvSpacesGrid;
    private SpacesGridAdapter spacesGridAdapter;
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
        View view = inflater.inflate(R.layout.fragment_memory, container, false);

        rvSpacesGrid = view.findViewById(R.id.rvSpacesGrid);
        if (rvSpacesGrid != null) {
            GridLayoutManager glm = new GridLayoutManager(getContext(), 2);
            rvSpacesGrid.setLayoutManager(glm);

            spacesGridAdapter = new SpacesGridAdapter(new SpacesGridAdapter.OnSpaceClickListener() {
                @Override
                public void onSpaceClick(SpacesGridAdapter.SpaceItem item) {
                    if ("Personal".equalsIgnoreCase(item.name)) {
                        Navigation.findNavController(view).navigate(R.id.personalChamberFragment);
                    } else {
                        Bundle args = new Bundle();
                        args.putString("space_name", item.name);
                        Navigation.findNavController(view).navigate(R.id.chamberDetailFragment, args);
                    }
                }

                @Override
                public void onSpaceLongClick(SpacesGridAdapter.SpaceItem item, View v) {
                    showChamberOptionsDialog(item, v);
                }

                @Override
                public void onCreateSpaceClick() {
                    createNewSpace(view);
                }
            });
            rvSpacesGrid.setAdapter(spacesGridAdapter);
        }

        View addCollectionBtn = view.findViewById(R.id.addCollectionBtn);
        if (addCollectionBtn != null) {
            addCollectionBtn.setOnClickListener(v -> createNewSpace(view));
        }

        loadSpaces();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadSpaces();
    }

    private void showChamberOptionsDialog(SpacesGridAdapter.SpaceItem item, View view) {
        Context context = getContext();
        if (context == null) return;

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_chamber_options, null);
        builder.setView(dialogView);
        android.app.AlertDialog dialog = builder.create();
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

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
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

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_chamber_color, null);
        builder.setView(dialogView);
        android.app.AlertDialog dialog = builder.create();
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
            db.customSpaceDao().insertSpace(newSpace);

            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    Toast.makeText(ctx, finalSpaceName + " created", Toast.LENGTH_SHORT).show();
                    loadSpaces();
                    Bundle args = new Bundle();
                    args.putString("space_name", finalSpaceName);
                    Navigation.findNavController(view).navigate(R.id.chamberDetailFragment, args);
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
            FragmentActivity act = getActivity();
            if (act != null && isAdded()) {
                act.runOnUiThread(() -> {
                    Toast.makeText(ctx, name + " deleted", Toast.LENGTH_SHORT).show();
                    loadSpaces();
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
