package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.ui.bottomsheet.*;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SearchView;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executor;

public class AlertsFragment extends Fragment {

    private RecyclerView rvAlerts;
    private AttentionAdapter adapter;
    private ChipGroup chipGroup;
    private LinearLayout emptyState;
    private SearchView searchView;
    private ImageView btnBack;
    private TextView tvExpiredCount, tvSoonCount, tvMedsCount, tvTasksCount;

    private List<AttentionItem> allAttentionItems = new ArrayList<>();
    private String currentQuery = "";
    private final Executor executor = AppExecutor.newSingleThreadExecutor();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("d/M/yyyy", Locale.US);

    public AlertsFragment() {
        // Required empty public constructor
    }

    public static AlertsFragment newInstance() {
        return new AlertsFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_alerts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvAlerts = view.findViewById(R.id.rvAlerts);
        chipGroup = view.findViewById(R.id.chipGroupFilters);
        emptyState = view.findViewById(R.id.emptyStateLayout);
        searchView = view.findViewById(R.id.searchView);
        btnBack = view.findViewById(R.id.btnBack);

        tvExpiredCount = view.findViewById(R.id.tvExpiredCount);
        tvSoonCount = view.findViewById(R.id.tvSoonCount);
        tvMedsCount = view.findViewById(R.id.tvMedsCount);
        tvTasksCount = view.findViewById(R.id.tvTasksCount);

        btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        rvAlerts.setLayoutManager(new GridLayoutManager(getContext(), 2));
        adapter = new AttentionAdapter(getContext(), item -> {
            // Handle attention item click
            if (item.getType() == AttentionItem.Type.FOOD) {
                try {
                    int id = Integer.parseInt(item.getId());
                    AppDatabase db = AppDatabase.getInstance(requireContext());
                    executor.execute(() -> {
                        FoodItem food = db.foodItemDao().getAllItems().stream().filter(f -> f.getId() == id).findFirst().orElse(null);
                        if (food != null && getView() != null) {
                            requireActivity().runOnUiThread(() -> {
                                Bundle args = new Bundle();
                                args.putSerializable("arg_item", food);
                                Navigation.findNavController(getView()).navigate(R.id.addItemFragment, args);
                            });
                        }
                    });
                } catch (Exception ignored) {}
            } else if (item.getType() == AttentionItem.Type.MEDICINE) {
                Navigation.findNavController(view).navigate(R.id.med_section);
            } else if (item.getType() == AttentionItem.Type.TODO) {
                Navigation.findNavController(view).navigate(R.id.todoListFragment);
            } else if (item.getType() == AttentionItem.Type.SPACE) {
                Navigation.findNavController(view).navigate(R.id.customSpaceInventoryFragment);
            }
        });
        rvAlerts.setAdapter(adapter);

        androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback touchHelperCallback = new androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(0, androidx.recyclerview.widget.ItemTouchHelper.LEFT | androidx.recyclerview.widget.ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    AttentionItem item = adapter.getItemAt(position);
                    if (item != null) {
                        HapticUtils.performHaptic(view);
                        PreferenceManager prefManager = new PreferenceManager(requireContext());
                        prefManager.toggleAttentionPin(item.getId());
                        item.setPinned(!item.isPinned());

                        allAttentionItems.sort((a, b) -> {
                            if (a.isPinned() && !b.isPinned()) return -1;
                            if (!a.isPinned() && b.isPinned()) return 1;
                            return Long.compare(b.getPriorityScore(), a.getPriorityScore());
                        });
                        filterAndDisplay();

                        String msg = item.isPinned() ? "Pinned item to top" : "Unpinned item";
                        android.widget.Toast.makeText(requireContext(), msg, android.widget.Toast.LENGTH_SHORT).show();
                    }
                }
            }
        };
        new androidx.recyclerview.widget.ItemTouchHelper(touchHelperCallback).attachToRecyclerView(rvAlerts);

        chipGroup.setOnCheckedChangeListener((group, checkedId) -> filterAndDisplay());

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                currentQuery = query != null ? query.trim().toLowerCase() : "";
                filterAndDisplay();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText != null ? newText.trim().toLowerCase() : "";
                filterAndDisplay();
                return true;
            }
        });

        loadAllAttentionItems();
    }

    private void loadAllAttentionItems() {
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());
            PreferenceManager prefManager = new PreferenceManager(requireContext());
            ArrayList<AttentionItem> attentionItems = new ArrayList<>();
            Calendar calNow = Calendar.getInstance();

            // 1. Food Items
            List<FoodItem> foodItems = db.foodItemDao().getAllItems();
            Date today = resetTime(calNow.getTime());

            for (FoodItem item : foodItems) {
                try {
                    Date expiry = dateFormat.parse(item.getExpiryDate());
                    if (expiry != null) {
                        expiry = resetTime(expiry);
                        long targetTs = item.getExpiryTimestamp() > 0 ? item.getExpiryTimestamp() : getEndOfDayTimestamp(expiry);
                        if (expiry.before(today)) {
                            long diffDays = (today.getTime() - expiry.getTime()) / (24 * 60 * 60 * 1000);
                            if (diffDays <= 30) {
                                AttentionItem ai = new AttentionItem(String.valueOf(item.getId()), item.getName(), "Expired", item.getCategory(), "Has expired!", "View", AttentionItem.Type.FOOD);
                                ai.setPriorityScore(10 + (30 - (int)diffDays));
                                ai.setTargetTimestamp(targetTs);
                                ai.setImageResId(CategoryUtils.getCategoryIcon(item.getCategory()));
                                ai.setBadgeTextColor(ContextCompat.getColor(requireContext(), R.color.badge_red_text));
                                ai.setStatusColor(ContextCompat.getColor(requireContext(), R.color.red_expired));
                                attentionItems.add(ai);
                            }
                        } else if (expiry.equals(today)) {
                            AttentionItem ai = new AttentionItem(String.valueOf(item.getId()), item.getName(), "Expires today", item.getCategory(), "Use today!", "View", AttentionItem.Type.FOOD);
                            ai.setPriorityScore(50);
                            ai.setTargetTimestamp(targetTs);
                            ai.setImageResId(CategoryUtils.getCategoryIcon(item.getCategory()));
                            ai.setBadgeTextColor(ContextCompat.getColor(requireContext(), R.color.attention_badge_orange_text));
                            ai.setStatusColor(ContextCompat.getColor(requireContext(), R.color.attention_badge_orange_text));
                            attentionItems.add(ai);
                        } else {
                            long diff = (expiry.getTime() - today.getTime()) / (24 * 60 * 60 * 1000);
                            if (diff <= 7) {
                                String badgeText = diff == 1 ? "Expires tomorrow" : "Expires in " + diff + " days";
                                AttentionItem ai = new AttentionItem(String.valueOf(item.getId()), item.getName(), badgeText, item.getCategory(), "Use soon.", "View", AttentionItem.Type.FOOD);
                                ai.setPriorityScore(30);
                                ai.setTargetTimestamp(targetTs);
                                ai.setImageResId(CategoryUtils.getCategoryIcon(item.getCategory()));
                                ai.setBadgeTextColor(ContextCompat.getColor(requireContext(), R.color.attention_badge_orange_text));
                                ai.setStatusColor(ContextCompat.getColor(requireContext(), R.color.attention_badge_orange_text));
                                attentionItems.add(ai);
                            }
                        }
                    }
                } catch (ParseException e) { }
            }

            // 2. Medicines
            List<MedicineEntity> medicines = db.medicineDao().getAllMedicines();
            String todayStr = dateFormat.format(calNow.getTime());
            for (MedicineEntity med : medicines) {
                boolean isTaken = todayStr.equals(med.getLastTakenDate());
                if (med.isReminderOn() && !isTaken) {
                    AttentionItem ai = new AttentionItem(String.valueOf(med.getId()), med.getMedicineName(), med.getStartTime(), "Medicine", "Time for meds.", "View", AttentionItem.Type.MEDICINE);
                    ai.setPriorityScore(100);
                    ai.setTargetTimestamp(parseMedicineTimestamp(med.getStartTime()));
                    ai.setImageResId(med.getIconResId());
                    ai.setBadgeBgColor(ContextCompat.getColor(requireContext(), R.color.badge_purple_bg));
                    ai.setBadgeTextColor(ContextCompat.getColor(requireContext(), R.color.badge_purple_text));
                    ai.setStatusColor(ContextCompat.getColor(requireContext(), R.color.purple_primary));
                    attentionItems.add(ai);
                }
            }

            // 3. Todos
            List<TodoItem> todos = db.todoDao().getPendingTodos();
            for (TodoItem todo : todos) {
                int score = "High".equalsIgnoreCase(todo.getPriority()) ? 80 : 40;
                AttentionItem ai = new AttentionItem(String.valueOf(todo.getId()), todo.getTitle(), todo.getTime() != null ? todo.getTime() : "Today", "To-Do", "Task reminder.", "View", AttentionItem.Type.TODO);
                ai.setPriorityScore(score);
                ai.setTargetTimestamp(parseTodoTimestamp(todo.getDate(), todo.getTime()));
                ai.setImageResId(CategoryUtils.getPriorityIcon(todo.getPriority()));
                ai.setBadgeBgColor(ContextCompat.getColor(requireContext(), R.color.card_blue));
                ai.setBadgeTextColor(ContextCompat.getColor(requireContext(), R.color.doc_primary));
                ai.setStatusColor(ContextCompat.getColor(requireContext(), R.color.doc_primary));
                attentionItems.add(ai);
            }

            // 4. Custom Spaces
            try {
                List<CustomSpaceItem> spaceItems = db.customSpaceDao().getAllCustomSpaceItemsSync();
                for (CustomSpaceItem spaceItem : spaceItems) {
                    if (spaceItem.isChecked()) continue;
                    CustomSpace parentSpace = db.customSpaceDao().getSpaceByIdSync(spaceItem.getSpaceId());
                    String spaceName = parentSpace != null ? parentSpace.getName() : "Custom Space";
                    AttentionItem ai = new AttentionItem(
                        parentSpace != null ? parentSpace.getId() + "_" + spaceItem.getId() : String.valueOf(spaceItem.getId()),
                        spaceItem.getName(),
                        "Space",
                        spaceName,
                        "Space Item",
                        "View",
                        AttentionItem.Type.SPACE
                    );
                    ai.setPriorityScore(70);
                    ai.setImageResId(R.drawable.ic_nav_spaces);
                    attentionItems.add(ai);
                }
            } catch (Exception ignored) {}

            // Set Pinned State & Sort
            Set<String> pinnedIds = prefManager.getPinnedAttentionIds();
            for (AttentionItem ai : attentionItems) {
                ai.setPinned(pinnedIds.contains(ai.getId()));
            }

            attentionItems.sort((a, b) -> {
                if (a.isPinned() && !b.isPinned()) return -1;
                if (!a.isPinned() && b.isPinned()) return 1;
                return Long.compare(b.getPriorityScore(), a.getPriorityScore());
            });

            allAttentionItems = attentionItems;

            int expiredCount = 0;
            int soonCount = 0;
            int medsCount = 0;
            int tasksCount = 0;
            for (AttentionItem ai : attentionItems) {
                String badge = ai.getBadgeText();
                if ("Expired".equals(badge) || (badge != null && badge.contains("Expired"))) {
                    expiredCount++;
                } else if (badge != null && (badge.contains("today") || badge.contains("days") || badge.contains("tomorrow"))) {
                    soonCount++;
                }
                if (ai.getType() == AttentionItem.Type.MEDICINE) medsCount++;
                if (ai.getType() == AttentionItem.Type.TODO) tasksCount++;
            }

            final int fExpired = expiredCount;
            final int fSoon = soonCount;
            final int fMeds = medsCount;
            final int fTasks = tasksCount;

            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    if (tvExpiredCount != null) tvExpiredCount.setText(String.valueOf(fExpired));
                    if (tvSoonCount != null) tvSoonCount.setText(String.valueOf(fSoon));
                    if (tvMedsCount != null) tvMedsCount.setText(String.valueOf(fMeds));
                    if (tvTasksCount != null) tvTasksCount.setText(String.valueOf(fTasks));
                    filterAndDisplay();
                });
            }
        });
    }

    private void filterAndDisplay() {
        int checkedId = chipGroup.getCheckedChipId();
        List<AttentionItem> filtered = new ArrayList<>();

        for (AttentionItem item : allAttentionItems) {
            // Search query filter
            if (!currentQuery.isEmpty() && !item.getName().toLowerCase().contains(currentQuery) && !item.getLocation().toLowerCase().contains(currentQuery)) {
                continue;
            }

            // Chip filter
            if (checkedId == R.id.chipPinned) {
                if (item.isPinned()) filtered.add(item);
            } else if (checkedId == R.id.chipExpired) {
                if ("Expired".equals(item.getBadgeText()) || (item.getBadgeText() != null && item.getBadgeText().contains("Expired"))) {
                    filtered.add(item);
                }
            } else if (checkedId == R.id.chipMeds) {
                if (item.getType() == AttentionItem.Type.MEDICINE) filtered.add(item);
            } else if (checkedId == R.id.chipTasks) {
                if (item.getType() == AttentionItem.Type.TODO) filtered.add(item);
            } else if (checkedId == R.id.chipRed) {
                TimeProgressUtils.ProgressState pState = TimeProgressUtils.calculateState(item.getTargetTimestamp(), item.getCreationTimestamp());
                if (pState.getProgressPercent() >= 85 || ("Expired".equals(item.getBadgeText()) || (item.getBadgeText() != null && item.getBadgeText().contains("Expired")))) {
                    filtered.add(item);
                }
            } else if (checkedId == R.id.chipYellow) {
                TimeProgressUtils.ProgressState pState = TimeProgressUtils.calculateState(item.getTargetTimestamp(), item.getCreationTimestamp());
                if (pState.getProgressPercent() >= 50 && pState.getProgressPercent() < 85) {
                    filtered.add(item);
                }
            } else if (checkedId == R.id.chipGreen) {
                TimeProgressUtils.ProgressState pState = TimeProgressUtils.calculateState(item.getTargetTimestamp(), item.getCreationTimestamp());
                if (pState.getProgressPercent() < 50) {
                    filtered.add(item);
                }
            } else {
                // All
                filtered.add(item);
            }
        }

        adapter.submitList(filtered);
        if (filtered.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rvAlerts.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            rvAlerts.setVisibility(View.VISIBLE);
        }
    }

    private Date resetTime(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private long getEndOfDayTimestamp(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        return cal.getTimeInMillis();
    }

    private long parseMedicineTimestamp(String startTime) {
        try {
            String[] parts = startTime.split(":");
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
            cal.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return System.currentTimeMillis();
        }
    }

    private long parseTodoTimestamp(String dateStr, String timeStr) {
        try {
            Date d = dateFormat.parse(dateStr);
            Calendar cal = Calendar.getInstance();
            if (d != null) cal.setTime(d);
            if (timeStr != null && timeStr.contains(":")) {
                String[] parts = timeStr.split(":");
                cal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
                cal.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
            }
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return System.currentTimeMillis();
        }
    }
}
