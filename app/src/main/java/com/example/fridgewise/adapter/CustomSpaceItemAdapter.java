package com.example.fridgewise.adapter;

import com.example.fridgewise.R;
import com.example.fridgewise.model.CustomSpace;
import com.example.fridgewise.model.CustomSpaceItem;
import com.example.fridgewise.util.CategoryUtils;
import com.example.fridgewise.util.FileUtil;
import com.example.fridgewise.util.HapticUtils;
import com.example.fridgewise.util.TimeProgressUtils;
import com.example.fridgewise.util.ViewAnimationUtils;
import com.google.android.material.card.MaterialCardView;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class CustomSpaceItemAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_ITEM = 0;
    private static final int TYPE_FOOTER = 1;

    private List<CustomSpaceItem> items = new ArrayList<>();
    private final OnItemClickListener listener;
    private CustomSpace parentSpace;
    private boolean isSelectionMode = false;
    private boolean isGridView = false;
    private Set<Integer> selectedIds = new HashSet<>();

    public interface OnItemClickListener {
        void onItemClick(CustomSpaceItem item);
        void onLongClick(CustomSpaceItem item);
        void onDeleteClick(CustomSpaceItem item);
        void onCheckChanged(CustomSpaceItem item, boolean isChecked);
        void onEyeClick(CustomSpaceItem item);
    }

    public CustomSpaceItemAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<CustomSpaceItem> items, CustomSpace parentSpace) {
        this.items = items;
        this.parentSpace = parentSpace;
        notifyDataSetChanged();
    }

    public void setSelectionState(boolean isSelectionMode, Set<Integer> selectedIds) {
        this.isSelectionMode = isSelectionMode;
        this.selectedIds = selectedIds;
        notifyDataSetChanged();
    }

    public void setGridView(boolean gridView) {
        this.isGridView = gridView;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        if (parentSpace != null && parentSpace.getAutoRemoveDuration() > 0 && position == items.size()) {
            return TYPE_FOOTER;
        }
        return TYPE_ITEM;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_FOOTER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_auto_remove_footer, parent, false);
            return new FooterViewHolder(view);
        }
        View view = LayoutInflater.from(parent.getContext()).inflate(
                isGridView ? R.layout.item_custom_space_item_grid : R.layout.item_custom_space_item,
                parent,
                false
        );
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof FooterViewHolder) {
            FooterViewHolder footer = (FooterViewHolder) holder;
            if (parentSpace != null) {
                String duration = parentSpace.getAutoRemoveDuration() == 1 ? "24 hours" : "7 days";
                footer.tvMsg.setText("Completed items will be automatically moved here and deleted after " + duration + " (you can change this in settings).");
            }
            return;
        }

        ItemViewHolder itemHolder = (ItemViewHolder) holder;
        CustomSpaceItem item = items.get(position);
        itemHolder.tvName.setText(item.getName());

        // Selection Mode Visuals
        if (isSelectionMode) {
            itemHolder.btnDelete.setVisibility(View.GONE);
            itemHolder.checkBox.setVisibility(View.GONE);
            
            if (selectedIds.contains(item.getId())) {
                itemHolder.cardMain.setCardBackgroundColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.card_green));
                itemHolder.cardMain.setStrokeColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.green_primary));
                itemHolder.cardMain.setStrokeWidth(4);
            } else {
                itemHolder.cardMain.setCardBackgroundColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.bg_secondary));
                itemHolder.cardMain.setStrokeColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.divider_color));
                itemHolder.cardMain.setStrokeWidth(1);
            }
        } else {
            itemHolder.btnDelete.setVisibility(View.VISIBLE);
            itemHolder.cardMain.setStrokeColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.divider_color));
            itemHolder.cardMain.setStrokeWidth(1);
            itemHolder.cardMain.setCardBackgroundColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.bg_secondary));

            // 1. Checkbox / Checklist capability
            if (parentSpace != null && parentSpace.isHasCheckbox()) {
                itemHolder.checkBox.setVisibility(View.VISIBLE);
                itemHolder.checkBox.setOnCheckedChangeListener(null);
                itemHolder.checkBox.setChecked(item.isChecked());
                
                applyItemCompletionVisuals(itemHolder, item, item.isChecked());

                itemHolder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    HapticUtils.performHaptic(buttonView);
                    ViewAnimationUtils.animateCheck(buttonView);
                    item.setChecked(isChecked);
                    item.setCompletionTimestamp(isChecked ? System.currentTimeMillis() : null);
                    applyItemCompletionVisuals(itemHolder, item, isChecked);
                    listener.onCheckChanged(item, isChecked);
                });
            } else {
                itemHolder.checkBox.setVisibility(View.GONE);
                itemHolder.tagStatus.setVisibility(View.GONE);
                itemHolder.tvCompletionFooter.setVisibility(View.GONE);
                itemHolder.tvName.setPaintFlags(itemHolder.tvName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                itemHolder.tvName.setTextColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.text_primary));
                itemHolder.cardMain.setCardBackgroundColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.bg_secondary));
                itemHolder.cardMain.setAlpha(1.0f);
            }
        }
        
        if (parentSpace == null && !isSelectionMode) return;
        // Logic for notes expansion eye icon
        if (item.getNotes() != null && !item.getNotes().isEmpty()) {
            itemHolder.tvNotes.setVisibility(View.VISIBLE);
            itemHolder.tvNotes.setText(item.getNotes());
            itemHolder.tagNotesIcon.setVisibility(View.VISIBLE);
            
            // Show eye icon if text is long
            if (item.getNotes().length() > 100) { // Threshold for expansion
                itemHolder.btnEye.setVisibility(View.VISIBLE);
            } else {
                itemHolder.btnEye.setVisibility(View.GONE);
            }
        } else {
            itemHolder.tvNotes.setVisibility(View.GONE);
            itemHolder.tagNotesIcon.setVisibility(View.GONE);
            itemHolder.btnEye.setVisibility(View.GONE);
        }

        // 4. Quantity Tag
        if (parentSpace != null && parentSpace.isHasQuantity() && item.getQuantity() > 0) {
            itemHolder.tagQuantity.setVisibility(View.VISIBLE);
            itemHolder.tvTagQuantity.setText(item.getQuantity() + " " + (item.getUnit() != null ? item.getUnit() : ""));
        } else {
            itemHolder.tagQuantity.setVisibility(View.GONE);
        }

        // 5. Date Tag
        if (parentSpace.isHasDate() && item.getDate() != null && !item.getDate().isEmpty()) {
            itemHolder.tagDate.setVisibility(View.VISIBLE);
            itemHolder.tvTagDate.setText(item.getDate());
        } else {
            itemHolder.tagDate.setVisibility(View.GONE);
        }

        // 6. Reminder Tag
        if (parentSpace.isHasReminder() && item.getReminderTimestamp() != null) {
            itemHolder.tagReminder.setVisibility(View.VISIBLE);
            
            long time = item.getReminderTimestamp();
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault());
            
            // Visual Cue: Overdue or Due Soon
            long now = System.currentTimeMillis();
            if (item.isChecked()) {
                itemHolder.tagReminder.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.tag_gray_bg)));
                itemHolder.tvTagReminder.setTextColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.tag_gray_text));
                itemHolder.tvTagReminder.setTypeface(null, Typeface.NORMAL);
                itemHolder.tvTagReminder.setText(sdf.format(new Date(time)));
            } else if (time < now) {
                // Overdue - Red & Bold
                itemHolder.tagReminder.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.badge_red_bg)));
                itemHolder.tvTagReminder.setTextColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.badge_red_text));
                itemHolder.tvTagReminder.setTypeface(null, Typeface.BOLD);
                itemHolder.tvTagReminder.setText("⚠ Overdue: " + sdf.format(new Date(time)));
            } else if (time - now < 3600000) {
                // Due in < 1 hour - Orange
                itemHolder.tagReminder.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.badge_orange_bg)));
                itemHolder.tvTagReminder.setTextColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.badge_orange_text));
            } else {
                // Normal - Blue/Purple
                itemHolder.tagReminder.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.doc_banner_bg)));
                itemHolder.tvTagReminder.setTextColor(ContextCompat.getColor(itemHolder.itemView.getContext(), R.color.doc_primary));
                itemHolder.tvTagReminder.setTypeface(null, Typeface.NORMAL);
            }
        } else {
            itemHolder.tagReminder.setVisibility(View.GONE);
        }

        // 7. Attachment Tag
        if (parentSpace.isHasAttachments() && item.getDocumentName() != null) {
            itemHolder.tagAttachment.setVisibility(View.VISIBLE);
            itemHolder.tvTagAttachment.setText(item.getDocumentName());
            
            // Set icon for attachment
            ImageView ivAttachment = itemHolder.tagAttachment.findViewById(R.id.ivTagAttachment);
            if (ivAttachment != null) {
                ivAttachment.setImageResource(FileUtil.getIconForMimeType(item.getDocumentMimeType()));
            }
            itemHolder.tagAttachment.setOnClickListener(v -> {
                if (item.getDocumentUri() != null) {
                    android.content.Intent intent = new android.content.Intent(v.getContext(), com.example.fridgewise.ui.activities.DocumentViewerActivity.class);
                    intent.putExtra("imageUri", item.getDocumentUri());
                    intent.putExtra("docName", item.getDocumentName());
                    v.getContext().startActivity(intent);
                }
            });
        } else {
            itemHolder.tagAttachment.setVisibility(View.GONE);
        }

        // CRITICAL FIX: Hide the entire Tags Container and Progress Section if empty
        boolean anyTagVisible = itemHolder.tagQuantity.getVisibility() == View.VISIBLE ||
                               itemHolder.tagDate.getVisibility() == View.VISIBLE ||
                               itemHolder.tagReminder.getVisibility() == View.VISIBLE ||
                               itemHolder.tagNotesIcon.getVisibility() == View.VISIBLE ||
                               itemHolder.tagAttachment.getVisibility() == View.VISIBLE ||
                               itemHolder.tagStatus.getVisibility() == View.VISIBLE;
        
        itemHolder.tagsLayout.setVisibility(anyTagVisible ? View.VISIBLE : View.GONE);

        // 8. Automatic Time Progress Bar Line & Label
        Long reminderTime = item.getReminderTimestamp();
        TimeProgressUtils.ProgressState progressState = TimeProgressUtils.calculateState(reminderTime, null);
        if (progressState.isVisible() && !item.isChecked() && itemHolder.layoutTimeProgress != null) {
            itemHolder.layoutTimeProgress.setVisibility(View.VISIBLE);
            itemHolder.tvTimeProgressLabel.setText(progressState.getLabel());
            itemHolder.tvTimeProgressLabel.setTextColor(ContextCompat.getColor(itemHolder.itemView.getContext(), progressState.getColorResId()));
            itemHolder.pbTimeProgress.setProgress(progressState.getProgressPercent());
            itemHolder.pbTimeProgress.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(itemHolder.itemView.getContext(), progressState.getColorResId())));
        } else if (itemHolder.layoutTimeProgress != null) {
            itemHolder.layoutTimeProgress.setVisibility(View.GONE);
        }

        itemHolder.itemView.setOnClickListener(v -> {
            if (isSelectionMode) {
                listener.onItemClick(item);
            } else {
                String docUri = item.getDocumentUri();
                String docMime = item.getDocumentMimeType();
                if (docUri != null && !docUri.isEmpty()) {
                    FileUtil.openFile(v.getContext(), docUri, docMime);
                } else {
                    listener.onItemClick(item);
                }
            }
        });
        itemHolder.itemView.setOnLongClickListener(v -> {
            listener.onLongClick(item);
            return true;
        });
        itemHolder.btnDelete.setOnClickListener(v -> listener.onDeleteClick(item));
        itemHolder.btnEye.setOnClickListener(v -> listener.onEyeClick(item));
    }

    private void applyItemCompletionVisuals(ItemViewHolder holder, CustomSpaceItem item, boolean isChecked) {
        if (isChecked) {
            holder.tvName.setPaintFlags(holder.tvName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvName.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            holder.tvNotes.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_muted));
            
            holder.tagStatus.setVisibility(View.VISIBLE);
            holder.tvCompletionFooter.setVisibility(View.VISIBLE);
            
            long ts = item.getCompletionTimestamp() != null ? item.getCompletionTimestamp() : System.currentTimeMillis();
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
            holder.tvCompletionFooter.setText("✓ Completed on " + sdf.format(new Date(ts)));
            
            holder.cardMain.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.card_green));
            holder.cardMain.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_light));
            holder.cardMain.setStrokeWidth(1);
            holder.cardMain.setAlpha(0.95f);
        } else {
            holder.tvName.setPaintFlags(holder.tvName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvName.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
            holder.tvNotes.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            
            holder.tagStatus.setVisibility(View.GONE);
            holder.tvCompletionFooter.setVisibility(View.GONE);
            holder.cardMain.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.bg_secondary));
            holder.cardMain.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.divider_color));
            holder.cardMain.setStrokeWidth(1);
            holder.cardMain.setAlpha(1.0f);
        }
        
        boolean anyTagVisible = holder.tagQuantity.getVisibility() == View.VISIBLE ||
                               holder.tagDate.getVisibility() == View.VISIBLE ||
                               holder.tagReminder.getVisibility() == View.VISIBLE ||
                               holder.tagNotesIcon.getVisibility() == View.VISIBLE ||
                               holder.tagAttachment.getVisibility() == View.VISIBLE ||
                               holder.tagStatus.getVisibility() == View.VISIBLE;
        holder.tagsLayout.setVisibility(anyTagVisible ? View.VISIBLE : View.GONE);
    }

    @Override
    public int getItemCount() {
        int count = items.size();
        if (parentSpace != null && parentSpace.getAutoRemoveDuration() > 0) {
            count++;
        }
        return count;
    }

    static class FooterViewHolder extends RecyclerView.ViewHolder {
        TextView tvMsg;
        public FooterViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMsg = itemView.findViewById(R.id.tvAutoRemoveMsg);
        }
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvNotes, tvTagQuantity, tvTagDate, tvTagReminder, tvTagStatus, tvTagAttachment, tvCompletionFooter, tvTimeProgressLabel;
        CheckBox checkBox;
        View tagsLayout, layoutTimeProgress;
        ProgressBar pbTimeProgress;
        MaterialCardView cardMain;
        View tagQuantity, tagDate, tagReminder, tagStatus, tagNotesIcon, tagAttachment, btnEye;
        ImageView btnDelete;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            cardMain = (MaterialCardView) itemView.findViewById(R.id.cardItem);
            tvName = itemView.findViewById(R.id.tvItemName);
            tvNotes = itemView.findViewById(R.id.tvItemNotes);
            tvCompletionFooter = itemView.findViewById(R.id.tvCompletionFooter);
            checkBox = itemView.findViewById(R.id.itemCheckBox);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnEye = itemView.findViewById(R.id.btnViewFullNote);
            
            tagsLayout = itemView.findViewById(R.id.tagsLayout);
            layoutTimeProgress = itemView.findViewById(R.id.layoutTimeProgress);
            tvTimeProgressLabel = itemView.findViewById(R.id.tvTimeProgressLabel);
            pbTimeProgress = itemView.findViewById(R.id.pbTimeProgress);
            
            tagQuantity = itemView.findViewById(R.id.tagQuantity);
            tvTagQuantity = itemView.findViewById(R.id.tvTagQuantity);
            tagDate = itemView.findViewById(R.id.tagDate);
            tvTagDate = itemView.findViewById(R.id.tvTagDate);
            tagReminder = itemView.findViewById(R.id.tagReminder);
            tvTagReminder = itemView.findViewById(R.id.tvTagReminder);
            tagStatus = itemView.findViewById(R.id.tagStatus);
            tvTagStatus = itemView.findViewById(R.id.tvTagStatus);
            tagNotesIcon = itemView.findViewById(R.id.tagNotesIcon);
            tagAttachment = itemView.findViewById(R.id.tagAttachment);
            tvTagAttachment = itemView.findViewById(R.id.tvTagAttachment);
        }
    }
}
