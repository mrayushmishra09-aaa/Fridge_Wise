package com.example.fridgewise.adapter;

import com.example.fridgewise.R;
import com.example.fridgewise.model.MedicineEntity;
import com.example.fridgewise.util.HapticUtils;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.MedicineViewHolder> {

    public interface OnMedicineClickListener {
        void onReminderToggle(MedicineEntity medicine, boolean isChecked);
        void onTakeDose(MedicineEntity medicine);
        void onEditClick(MedicineEntity medicine);
        void onDeleteClick(MedicineEntity medicine);
        void onSelectionModeChanged(boolean isSelectionMode);
        void onSelectionCountChanged(int count);
    }

    private List<MedicineEntity> medicineList;
    private OnMedicineClickListener listener;
    private final Set<Integer> selectedIds = new HashSet<>();
    private boolean isSelectionMode = false;

    public MedicineAdapter(List<MedicineEntity> medicineList, OnMedicineClickListener listener) {
        this.medicineList = medicineList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MedicineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_medicine, parent, false);
        return new MedicineViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MedicineViewHolder holder, int position) {
        MedicineEntity medicine = medicineList.get(position);
        holder.tvTitle.setText(medicine.getMedicineName());
        holder.tvSubtitle.setText(medicine.getDosage() + " " + medicine.getUnit() + " · " + medicine.getFrequency());
        holder.tvType.setText(medicine.getMedicineType() != null ? medicine.getMedicineType() : "Medicine");
        holder.tvTime.setText(medicine.getStartTime());
        holder.ivIcon.setImageResource(medicine.getIconResId());
        
        // --- Selection Logic ---
        boolean isSelected = selectedIds.contains(medicine.getId());
        if (isSelected) {
            holder.cardView.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.card_green));
            holder.cardView.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_primary));
            holder.cardView.setStrokeWidth(4);
        } else {
            holder.cardView.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.surface_card));
            holder.cardView.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.divider_color));
            holder.cardView.setStrokeWidth(1);
        }

        // Handle "Taken" state
        String today = new SimpleDateFormat("d/M/yyyy", Locale.getDefault()).format(new Date());
        boolean isTakenToday = today.equals(medicine.getLastTakenDate());
        
        if (isTakenToday) {
            holder.btnTakeDose.setEnabled(false);
            holder.btnTakeDose.setText("Taken");
            holder.tvStatusChip.setText("Completed");
            holder.tvStatusChip.setBackgroundResource(R.drawable.bg_badge_purple);
            holder.tvStatusChip.setTextColor(holder.itemView.getContext().getColor(R.color.text_secondary));
            
            holder.itemView.setAlpha(0.6f);
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            holder.btnTakeDose.setEnabled(true);
            holder.btnTakeDose.setText("Take Dose");
            holder.tvStatusChip.setText("Next dose");
            holder.tvStatusChip.setBackgroundResource(R.drawable.bg_chip_light_purple);
            holder.tvStatusChip.setTextColor(holder.itemView.getContext().getColor(R.color.purple_primary));
            
            holder.itemView.setAlpha(1.0f);
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
        }

        // Low stock warning
        try {
            double qty = Double.parseDouble(medicine.getQuantity());
            if (qty < 5) {
                holder.tvStatusChip.setText("Low Stock: " + medicine.getQuantity());
                holder.tvStatusChip.setBackgroundResource(R.drawable.bg_priority_high);
            }
        } catch (Exception e) {
            // Ignore parsing errors
        }

        holder.btnTakeDose.setOnClickListener(v -> {
            HapticUtils.performHaptic(v);
            if (listener != null) {
                listener.onTakeDose(medicine);
            }
        });

        holder.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(v.getContext(), holder.btnMore);
            popup.inflate(R.menu.menu_todo_item);
            popup.setOnMenuItemClickListener(menuItem -> {
                if (listener == null) return false;
                int id = menuItem.getItemId();
                if (id == R.id.menu_edit) {
                    listener.onEditClick(medicine);
                    return true;
                } else if (id == R.id.menu_delete) {
                    listener.onDeleteClick(medicine);
                    return true;
                }
                return false;
            });
            popup.show();
        });
        
        // Remove listener before setting checked to avoid triggering it
        holder.switchMedicine.setOnCheckedChangeListener(null);
        holder.switchMedicine.setChecked(medicine.isReminderOn());
        
        holder.switchMedicine.setOnCheckedChangeListener((buttonView, isChecked) -> {
            HapticUtils.performHaptic(buttonView);
            if (listener != null) {
                listener.onReminderToggle(medicine, isChecked);
            }
        });
        
        holder.ivIcon.setImageTintList(null);

        // Click & Long Click for selection mode
        holder.itemView.setOnClickListener(v -> {
            if (isSelectionMode) {
                toggleSelection(medicine.getId());
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            HapticUtils.performHaptic(v);
            if (!isSelectionMode) {
                isSelectionMode = true;
                toggleSelection(medicine.getId());
                if (listener != null) listener.onSelectionModeChanged(true);
            } else {
                toggleSelection(medicine.getId());
            }
            return true;
        });
    }

    private void toggleSelection(int id) {
        if (selectedIds.contains(id)) {
            selectedIds.remove(id);
        } else {
            selectedIds.add(id);
        }

        if (selectedIds.isEmpty()) {
            isSelectionMode = false;
            if (listener != null) listener.onSelectionModeChanged(false);
        }

        if (listener != null) listener.onSelectionCountChanged(selectedIds.size());
        notifyDataSetChanged();
    }

    public void selectAll() {
        selectedIds.clear();
        for (MedicineEntity med : medicineList) {
            selectedIds.add(med.getId());
        }
        isSelectionMode = true;
        if (listener != null) {
            listener.onSelectionCountChanged(selectedIds.size());
            listener.onSelectionModeChanged(true);
        }
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selectedIds.clear();
        isSelectionMode = false;
        if (listener != null) listener.onSelectionCountChanged(0);
        notifyDataSetChanged();
    }

    public List<MedicineEntity> getSelectedMedicines() {
        List<MedicineEntity> selected = new ArrayList<>();
        for (MedicineEntity med : medicineList) {
            if (selectedIds.contains(med.getId())) {
                selected.add(med);
            }
        }
        return selected;
    }

    @Override
    public int getItemCount() {
        return medicineList.size();
    }

    public void updateList(List<MedicineEntity> newList) {
        this.medicineList = newList;
        notifyDataSetChanged();
    }

    static class MedicineViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        ImageView ivIcon;
        TextView tvTitle, tvSubtitle, tvType, tvTime, tvStatusChip;
        SwitchMaterial switchMedicine;
        MaterialButton btnTakeDose;
        ImageButton btnMore;

        public MedicineViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            ivIcon = itemView.findViewById(R.id.ivMedicineIcon);
            tvTitle = itemView.findViewById(R.id.tvMedicineTitle);
            tvSubtitle = itemView.findViewById(R.id.tvMedicineSubtitle);
            tvType = itemView.findViewById(R.id.tvMedicineType);
            tvTime = itemView.findViewById(R.id.tvMedicineTime);
            tvStatusChip = itemView.findViewById(R.id.tvStatusChip);
            switchMedicine = itemView.findViewById(R.id.switchMedicine);
            btnTakeDose = itemView.findViewById(R.id.btnTakeDose);
            btnMore = itemView.findViewById(R.id.btnMore);
        }
    }
}
