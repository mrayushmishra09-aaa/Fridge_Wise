package com.example.fridgewise.ui.fragments;

import android.os.Bundle;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fridgewise.R;
import com.example.fridgewise.adapter.CustomSpaceAdapter;
import com.example.fridgewise.data.AppDatabase;
import com.example.fridgewise.model.CustomSpace;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;
import com.example.fridgewise.util.AppExecutor;

import java.util.concurrent.ExecutorService;

public class ChamberDetailFragment extends Fragment {

    private String chamberName = "Work";
    private int chamberId = 0;
    private RecyclerView rvChamberSections;
    private CustomSpaceAdapter customSpaceAdapter;
    private View layoutEmptyState;
    private FloatingActionButton addCollectionFab;
    private final ExecutorService executor = AppExecutor.newSingleThreadExecutor();

    public ChamberDetailFragment() {
        // Required empty public constructor
    }

    public static ChamberDetailFragment newInstance(String chamberName, int chamberId) {
        ChamberDetailFragment fragment = new ChamberDetailFragment();
        Bundle args = new Bundle();
        args.putString("space_name", chamberName);
        args.putInt("chamber_id", chamberId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            String name = getArguments().getString("space_name");
            if (name != null && !name.isEmpty()) {
                chamberName = name;
            }
            chamberId = getArguments().getInt("chamber_id", 0);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chamber_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnBackSpaces = view.findViewById(R.id.btnBackSpaces);
        if (btnBackSpaces != null) {
            btnBackSpaces.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        }

        TextView tvSpaceTitle = view.findViewById(R.id.tvSpaceTitle);
        if (tvSpaceTitle != null) {
            tvSpaceTitle.setText(chamberName);
        }

        TextView tvEmptySubtitle = view.findViewById(R.id.tvEmptySubtitle);
        if (tvEmptySubtitle != null) {
            tvEmptySubtitle.setText("Start organizing your " + chamberName.toLowerCase() + " by adding your first collection.");
        }

        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        addCollectionFab = view.findViewById(R.id.addCollectionFab);

        rvChamberSections = view.findViewById(R.id.rvChamberSections);
        if (rvChamberSections != null) {
            rvChamberSections.setLayoutManager(new LinearLayoutManager(getContext()));
            customSpaceAdapter = new CustomSpaceAdapter(new CustomSpaceAdapter.OnSpaceClickListener() {
                @Override
                public void onSpaceClick(CustomSpace space) {
                    Bundle args = new Bundle();
                    args.putSerializable("space", space);
                    Navigation.findNavController(view).navigate(R.id.customSpaceInventoryFragment, args);
                }

                @Override
                public void onSpaceLongClick(CustomSpace space, View view) {
                    // Optional long click
                }
            });
            rvChamberSections.setAdapter(customSpaceAdapter);
        }

        MaterialButton btnAddCollection = view.findViewById(R.id.btnAddCollection);
        if (btnAddCollection != null) {
            btnAddCollection.setOnClickListener(v -> navigateToCreateSection(view));
        }

        if (addCollectionFab != null) {
            addCollectionFab.setOnClickListener(v -> navigateToCreateSection(view));
        }

        loadChamberContent();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadChamberContent();
    }

    private void navigateToCreateSection(View view) {
        android.content.Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(appContext);
            List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
            int targetId = chamberId;
            if (targetId == 0) {
                for (CustomSpace s : allSpaces) {
                    if (chamberName.equalsIgnoreCase(s.getName())) {
                        targetId = s.getId();
                        break;
                    }
                }
                if (targetId == 0) {
                    CustomSpace newChamber = new CustomSpace(chamberName, R.drawable.v02_img_icons_household, null);
                    newChamber.setChamber(true);
                    newChamber.setChamberId(0);
                    targetId = (int) db.customSpaceDao().insertSpace(newChamber);
                }
            }

            final int finalId = targetId;
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    Bundle args = new Bundle();
                    args.putInt("chamber_id", finalId);
                    Navigation.findNavController(view).navigate(R.id.createSpaceFragment, args);
                });
            }
        });
    }

    private void loadChamberContent() {
        if (customSpaceAdapter == null) return;
        android.content.Context appContext = requireContext().getApplicationContext();
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(appContext);
            List<CustomSpace> allSpaces = db.customSpaceDao().getAllSpacesSync();
            int targetId = chamberId;
            if (targetId == 0) {
                for (CustomSpace s : allSpaces) {
                    if (chamberName.equalsIgnoreCase(s.getName())) {
                        targetId = s.getId();
                        break;
                    }
                }
            }

            List<CustomSpace> chamberSections = db.customSpaceDao().getSectionsForChamberSync(targetId);

            SparseIntArray counts = new SparseIntArray();
            for (CustomSpace space : chamberSections) {
                int count = db.customSpaceDao().getItemCountForSpace(space.getId());
                counts.put(space.getId(), count);
            }

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    customSpaceAdapter.setSpaces(chamberSections, counts);
                    boolean isEmpty = chamberSections.isEmpty();
                    if (layoutEmptyState != null) {
                        layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                    }
                    if (rvChamberSections != null) {
                        rvChamberSections.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                    }
                    if (addCollectionFab != null) {
                        addCollectionFab.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                    }
                });
            }
        });
    }
}
