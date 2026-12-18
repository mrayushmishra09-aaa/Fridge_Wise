package com.example.fridgewise.ui.fragments;

import com.example.fridgewise.R;
import com.example.fridgewise.data.*;
import com.example.fridgewise.model.*;
import com.example.fridgewise.adapter.*;
import com.example.fridgewise.util.*;
import com.example.fridgewise.ui.viewmodel.*;
import com.example.fridgewise.ui.activities.*;
import com.example.fridgewise.ui.bottomsheet.*;
import com.example.fridgewise.util.PermissionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.provider.Settings;
import android.transition.AutoTransition;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;
import android.transition.TransitionManager;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.Navigation;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import androidx.core.content.ContextCompat;

import android.text.Editable;
import android.text.TextWatcher;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.ImageButton;
import com.google.android.material.chip.ChipGroup;

import android.content.res.ColorStateList;

public class HomeFragment extends Fragment {

    private HomeViewModel viewModel;
    private AttentionAdapter attentionAdapter;


    public HomeFragment() {
        // Required empty public constructor
    }

    public static HomeFragment newInstance() {
        return new HomeFragment();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        setupDashboard(view);
        setupNavigation(view);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refreshDashboard();
        }
        checkReminderHealth(getView());
    }

    private void checkReminderHealth(View view) {
        if (view == null) return;
        MaterialCardView cvHealth = view.findViewById(R.id.cv_health_check);
        View btnFix = view.findViewById(R.id.btn_fix_reminders);
        ImageView ivIcon = view.findViewById(R.id.iv_health_check_icon);
        TextView tvTitle = view.findViewById(R.id.tv_health_check_title);
        TextView tvSubtitle = view.findViewById(R.id.tv_health_check_subtitle);
        
        if (cvHealth == null || btnFix == null) return;
        
        boolean hasNotification = PermissionManager.hasNotificationPermission(requireContext());
        boolean canScheduleAlarms = PermissionManager.canScheduleExactAlarms(requireContext());
        
        if (hasNotification && canScheduleAlarms) {
            cvHealth.setVisibility(View.GONE);
        } else {
            cvHealth.setVisibility(View.VISIBLE);
            if (!hasNotification) {
                cvHealth.setCardBackgroundColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.card_red)));
                cvHealth.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.badge_red_text)));
                if (ivIcon != null) {
                    ivIcon.setImageResource(R.drawable.ic_attention_red);
                    ivIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.badge_red_text)));
                }
                if (tvTitle != null) {
                    tvTitle.setText("Notifications are Disabled");
                    tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_red_text));
                }
                if (tvSubtitle != null) {
                    tvSubtitle.setText("Enable permissions to get alerts and reminders.");
                }
                
                btnFix.setOnClickListener(v -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    Uri uri = Uri.fromParts("package", requireContext().getPackageName(), null);
                    intent.setData(uri);
                    startActivity(intent);
                });
            } else {
                cvHealth.setCardBackgroundColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.card_orange)));
                cvHealth.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.badge_orange_text)));
                if (ivIcon != null) {
                    ivIcon.setImageResource(R.drawable.ic_attention_red);
                    ivIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.badge_orange_text)));
                }
                if (tvTitle != null) {
                    tvTitle.setText("Alarms & Reminders are Blocked");
                    tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_orange_text));
                }
                if (tvSubtitle != null) {
                    tvSubtitle.setText("Allow exact alarms in Special App Access for precise alerts.");
                }
                
                btnFix.setOnClickListener(v -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        intent.setData(Uri.fromParts("package", requireContext().getPackageName(), null));
                        startActivity(intent);
                    } else {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        Uri uri = Uri.fromParts("package", requireContext().getPackageName(), null);
                        intent.setData(uri);
                        startActivity(intent);
                    }
                });
            }
        }
    }

    private void setupDashboard(View view) {
        SwipeRefreshLayout swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout);
        if (swipeRefreshLayout != null) {
            swipeRefreshLayout.setOnRefreshListener(() -> viewModel.refreshDashboard());
            swipeRefreshLayout.setColorSchemeResources(R.color.green_primary);
        }

        LinearLayout llAttentionSection = view.findViewById(R.id.ll_attention_section);
        RecyclerView rvAttention = view.findViewById(R.id.rv_attention);
        TextView tvAttentionCount = view.findViewById(R.id.tv_attention_count);
        TextView tvUserMessage = view.findViewById(R.id.tv_user_message);
        

        
        // Setup Attention RecyclerView
        attentionAdapter = new AttentionAdapter(getContext(), item -> {
            // Handle click
            handleAttentionClick(item);
        });
        if (rvAttention != null) {
            rvAttention.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
            rvAttention.setAdapter(attentionAdapter);
        }



        View cvTodayInsight = view.findViewById(R.id.cv_today_insight);
        TextView tvInsightTitle = view.findViewById(R.id.tv_insight_title);
        TextView tvInsightDesc = view.findViewById(R.id.tv_insight_description);
        View btnInsightAction = view.findViewById(R.id.btn_insight_action);
        View btnViewAllAttention = view.findViewById(R.id.tv_view_all_attention);

        if (btnViewAllAttention != null) {
            btnViewAllAttention.setOnClickListener(v -> {
                NavHostFragment navHostFragment = (NavHostFragment) requireActivity().getSupportFragmentManager()
                        .findFragmentById(R.id.fragmentContainerView2);
                if (navHostFragment != null) {
                    navHostFragment.getNavController().navigate(R.id.alertsFragment);
                }
            });
        }

        Context context = getContext();
        if (context == null) return;

        viewModel.getUiState().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;

            if (swipeRefreshLayout != null) {
                swipeRefreshLayout.setRefreshing(state.isLoading);
            }

            // Update Greeting & Name
            if (tvUserMessage != null && state.greeting != null) {
                if (!state.greeting.equals(tvUserMessage.getText().toString())) {
                    tvUserMessage.setAlpha(0f);
                    tvUserMessage.setText(state.greeting);
                    tvUserMessage.animate().alpha(1f).setDuration(500).start();
                }
            }
            
            TextView tvUserName = view.findViewById(R.id.tv_user_name);
            if (tvUserName != null && state.userName != null) {
                PreferenceManager pm = new PreferenceManager(requireContext());
                if (pm.getUserId() != null) {
                    tvUserName.setText("Hello, " + pm.getUserId());
                } else {
                    tvUserName.setText("Hello, " + state.userName);
                }
            }


            


            // Update Attention Section
            if (state.attentionItems != null && !state.attentionItems.isEmpty()) {
                if (llAttentionSection != null) llAttentionSection.setVisibility(View.VISIBLE);
                if (rvAttention != null) rvAttention.setVisibility(View.VISIBLE);
                attentionAdapter.submitList(new ArrayList<>(state.attentionItems));

                View emptyView = view.findViewById(R.id.cv_attention_empty);
                if (emptyView != null) emptyView.setVisibility(View.GONE);

                if (tvAttentionCount != null) tvAttentionCount.setText(state.attentionItems.size() + " things need attention");
            } else {
                View emptyView = view.findViewById(R.id.cv_attention_empty);
                if (emptyView != null) emptyView.setVisibility(View.VISIBLE);
                if (rvAttention != null) rvAttention.setVisibility(View.GONE);
                if (tvAttentionCount != null) tvAttentionCount.setText("Everything is in order");
            }

            // Update Insight Card
            if (cvTodayInsight != null) {
                cvTodayInsight.setVisibility(View.VISIBLE);
                if (state.isLoading) {
                    tvInsightTitle.setText("Thinking...");
                    tvInsightDesc.setText("Analyzing your fridge data...");
                    if (btnInsightAction != null) btnInsightAction.setVisibility(View.GONE);
                } else {
                    tvInsightTitle.setText(state.insightTitle != null ? state.insightTitle : "Fridge Insight");
                    tvInsightDesc.setText(state.insightDescription != null ? state.insightDescription : "Analyzing...");
                    
                    if (btnInsightAction != null) {
                        btnInsightAction.setVisibility(state.hasActionableItems ? View.VISIBLE : View.GONE);
                        btnInsightAction.setOnClickListener(v -> {
                             viewModel.autoAddActionableToShoppingList();
                        });
                    }
                }
            }
        });

        viewModel.getActionMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleAttentionClick(AttentionItem item) {
        if (item == null || !isAdded()) return;
        
        Context context = getContext();
        if (context == null) return;

        String action = item.getActionText();
        if ("+ Add to Shopping".equals(action)) {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Add to Shopping List? 🛒")
                    .setMessage("Would you like to add '" + item.getName() + "' to your Shopping List?")
                    .setPositiveButton("Add", (d, w) -> {
                        AppExecutor.newSingleThreadExecutor().execute(() -> {
                            AppDatabase db = AppDatabase.getInstance(context);
                            ShoppingItem shop = new ShoppingItem(item.getName(), "1", "pcs", false);
                            db.shoppingDao().insert(shop);
                            db.activityDao().insert(new ActivityRecord("Shopping List", "Added from Attention", item.getName(), System.currentTimeMillis(), CategoryUtils.getCategoryIcon(item.getLocation())));
                            if (isAdded() && getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    Toast.makeText(context, "Added " + item.getName() + " to Shopping List!", Toast.LENGTH_SHORT).show();
                                    viewModel.refreshDashboard();
                                });
                            }
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        } else if ("Take".equals(action)) {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Confirm Medicine Dose 💊")
                    .setMessage("Confirm taking '" + item.getName() + "'?")
                    .setPositiveButton("Confirm Taken", (d, w) -> {
                        AppExecutor.newSingleThreadExecutor().execute(() -> {
                            AppDatabase db = AppDatabase.getInstance(context);
                            try {
                                int medId = Integer.parseInt(item.getId());
                                MedicineEntity med = db.medicineDao().getMedicineById(medId);
                                if (med != null) {
                                    SimpleDateFormat sdf = new SimpleDateFormat("d/M/yyyy", Locale.getDefault());
                                    String todayStr = sdf.format(new Date());
                                    med.setLastTakenDate(todayStr);
                                    db.medicineDao().update(med);
                                    db.activityDao().insert(new ActivityRecord("Medicine", "Taken", med.getMedicineName(), System.currentTimeMillis(), med.getIconResId()));
                                    NotificationHelper.cancelNotification(context, med.getId());
                                }
                            } catch (Exception ignored) {}

                            if (isAdded() && getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    Toast.makeText(context, "Medicine marked as taken!", Toast.LENGTH_SHORT).show();
                                    viewModel.refreshDashboard();
                                });
                            }
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        } else if ("Mark as Done".equals(action)) {
            AppExecutor.newSingleThreadExecutor().execute(() -> {
                AppDatabase db = AppDatabase.getInstance(context);
                try {
                    int todoId = Integer.parseInt(item.getId());
                    TodoItem todo = db.todoDao().getTodoById(todoId);
                    if (todo != null) {
                        todo.setCompleted(true);
                        todo.setStatusChangeTime(System.currentTimeMillis());
                        db.todoDao().update(todo);
                        db.activityDao().insert(new ActivityRecord("To-Do", "Completed", todo.getTitle(), System.currentTimeMillis(), R.drawable.ic_todo_item));
                    }
                } catch (Exception ignored) {}

                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(context, "Task marked as done!", Toast.LENGTH_SHORT).show();
                        viewModel.refreshDashboard();
                    });
                }
            });
            return;
        }

        AppDatabase db = AppDatabase.getInstance(context);
        AppExecutor.newSingleThreadExecutor().execute(() -> {
            Bundle args = new Bundle();
            int navAction = -1;

            switch (item.getType()) {
                case FOOD:
                    navAction = R.id.nav_inventory;
                    break;
                case MEDICINE:
                    navAction = R.id.med_section;
                    break;
                case TODO:
                    navAction = R.id.todoListFragment;
                    break;
                case SPACE:
                    try {
                        String[] parts = item.getId().split("_");
                        int spaceId = Integer.parseInt(parts[0]);
                        CustomSpace space = db.customSpaceDao().getSpaceByIdSync(spaceId);
                        if (space != null) {
                            args.putSerializable("space", space);
                            navAction = R.id.customSpaceInventoryFragment;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    break;
            }

            if (navAction != -1 && isAdded()) {
                final int finalNavAction = navAction;
                requireActivity().runOnUiThread(() -> {
                    try {
                        BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavigationView);
                        if (bottomNav != null && finalNavAction == R.id.nav_inventory) {
                            bottomNav.setSelectedItemId(R.id.nav_inventory);
                        } else {
                            Navigation.findNavController(requireView()).navigate(finalNavAction, args);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            }
        });
    }

    private void setupNavigation(View view) {
        View ivProfile = view.findViewById(R.id.pfp01);
        if (ivProfile != null) {
            ivProfile.setOnClickListener(v -> {
                try {
                    BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNavigationView);
                    if (bottomNav != null) {
                        bottomNav.setSelectedItemId(R.id.nav_pfp);
                    } else {
                        Navigation.findNavController(v).navigate(R.id.nav_pfp);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
            
            // Set avatar if customized locally
            PreferenceManager pm = new PreferenceManager(requireContext());
            if (pm.getProfileImageUri() != null && !pm.getProfileImageUri().isEmpty()) {
                try {
                    ((ImageView) ivProfile).setImageURI(Uri.parse(pm.getProfileImageUri()));
                } catch (Exception e) {
                    ((ImageView) ivProfile).setImageResource(R.drawable.ic_default_avatar);
                }
            } else {
                ((ImageView) ivProfile).setImageResource(R.drawable.ic_default_avatar);
            }
        }

        View btnAddFood = view.findViewById(R.id.btn_add_food);
        if (btnAddFood != null) btnAddFood.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.addItemFragment));
        
        View btnAddMed = view.findViewById(R.id.btn_add_medicine);
        if (btnAddMed != null) btnAddMed.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.medicineAddFragment));
        
        View btnAddTodo = view.findViewById(R.id.btn_add_todo);
        if (btnAddTodo != null) btnAddTodo.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.addTodoFragment));

        View btnAddShopping = view.findViewById(R.id.btn_add_shopping);
        if (btnAddShopping != null) btnAddShopping.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.shoppingListFragment));

        View btnAddDoc = view.findViewById(R.id.btn_add_document);
        if (btnAddDoc != null) btnAddDoc.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.addDocumentFragment));
        
        LinearLayout llHeader = view.findViewById(R.id.ll_quick_add_header);
        LinearLayout llOptions = view.findViewById(R.id.ll_quick_add_options);
        View ivArrow = view.findViewById(R.id.iv_expand_arrow);
        if (llHeader != null && llOptions != null) {
            llHeader.setOnClickListener(v -> {
                boolean isVisible = llOptions.getVisibility() == View.VISIBLE;
                AutoTransition transition = new AutoTransition();
                transition.setDuration(200);
                TransitionManager.beginDelayedTransition((ViewGroup) view.getRootView(), transition);
                if (isVisible) {
                    llOptions.setVisibility(View.GONE);
                    if (ivArrow != null) ivArrow.animate().rotation(0f).setDuration(200).start();
                } else {
                    llOptions.setVisibility(View.VISIBLE);
                    if (ivArrow != null) ivArrow.animate().rotation(90f).setDuration(200).start();
                }
            });
        }

        SearchView searchBar = view.findViewById(R.id.home_searchbar);
        View cvSearch = view.findViewById(R.id.cv_home_search);

        if (cvSearch != null && searchBar != null) {
            cvSearch.setOnClickListener(v -> {
                searchBar.setIconified(false);
                searchBar.requestFocus();
            });

            searchBar.setOnClickListener(v -> {
                searchBar.setIconified(false);
                searchBar.requestFocus();
            });
        }

        if (searchBar != null) {
            searchBar.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    if (query != null && !query.isEmpty()) {
                        Bundle args = new Bundle();
                        args.putString("search_query", query);
                        Navigation.findNavController(view).navigate(R.id.globalSearchFragment, args);
                    }
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    return false;
                }
            });
        }
    }
}
