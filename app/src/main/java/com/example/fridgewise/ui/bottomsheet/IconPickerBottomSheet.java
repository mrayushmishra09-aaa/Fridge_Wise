package com.example.fridgewise.ui.bottomsheet;

import android.graphics.Color;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fridgewise.R;
import com.example.fridgewise.util.IconRegistry;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

public class IconPickerBottomSheet extends BottomSheetDialogFragment {

    public interface OnIconSelectedListener {
        void onIconSelected(IconRegistry.IconItem item);
    }

    private OnIconSelectedListener listener;
    private IconAdapter adapter;
    private int selectedResId;

    public static IconPickerBottomSheet newInstance(int currentResId, OnIconSelectedListener listener) {
        IconPickerBottomSheet sheet = new IconPickerBottomSheet();
        sheet.selectedResId = currentResId;
        sheet.listener = listener;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_icon_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvIconGrid = view.findViewById(R.id.rvIconGrid);
        rvIconGrid.setLayoutManager(new GridLayoutManager(getContext(), 3));

        adapter = new IconAdapter(IconRegistry.getAllIcons(), item -> {
            selectedResId = item.getResId();
            if (listener != null) {
                listener.onIconSelected(item);
            }
            dismiss();
        });
        rvIconGrid.setAdapter(adapter);

        ChipGroup chipGroupCategory = view.findViewById(R.id.chipGroupCategory);
        chipGroupCategory.setOnCheckedChangeListener((group, checkedId) -> {
            String category = "All";
            if (checkedId == R.id.chipHome) category = "Home";
            else if (checkedId == R.id.chipKitchen) category = "Kitchen";
            else if (checkedId == R.id.chipHealth) category = "Health";
            else if (checkedId == R.id.chipWork) category = "Work";
            else if (checkedId == R.id.chipStorage) category = "Storage";
            else if (checkedId == R.id.chipLifestyle) category = "Lifestyle";

            adapter.setIcons(IconRegistry.getIconsByCategory(category));
        });
    }

    private class IconAdapter extends RecyclerView.Adapter<IconAdapter.IconViewHolder> {
        private List<IconRegistry.IconItem> items;
        private final OnIconClickListener clickListener;

        interface OnIconClickListener {
            void onIconClick(IconRegistry.IconItem item);
        }

        IconAdapter(List<IconRegistry.IconItem> items, OnIconClickListener clickListener) {
            this.items = items;
            this.clickListener = clickListener;
        }

        void setIcons(List<IconRegistry.IconItem> newItems) {
            this.items = newItems;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public IconViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_icon_tile, parent, false);
            return new IconViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull IconViewHolder holder, int position) {
            IconRegistry.IconItem item = items.get(position);
            holder.tvTitle.setText(item.getTitle());
            holder.ivIcon.setImageResource(item.getResId());

            int tintColor = Color.parseColor(item.getDefaultColorHex());
            holder.ivIcon.setImageTintList(ColorStateList.valueOf(tintColor));

            if (item.getResId() == selectedResId) {
                holder.container.setBackgroundResource(R.drawable.bg_selection_circle);
            } else {
                holder.container.setBackgroundResource(R.drawable.bg_icon_tile);
            }

            holder.container.setOnClickListener(v -> clickListener.onIconClick(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class IconViewHolder extends RecyclerView.ViewHolder {
            View container;
            ImageView ivIcon;
            TextView tvTitle;

            IconViewHolder(@NonNull View itemView) {
                super(itemView);
                container = itemView.findViewById(R.id.layoutIconContainer);
                ivIcon = itemView.findViewById(R.id.ivTileIcon);
                tvTitle = itemView.findViewById(R.id.tvTileTitle);
            }
        }
    }
}
