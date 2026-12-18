package com.example.fridgewise.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import com.example.fridgewise.R;
import java.util.ArrayList;
import java.util.List;

public class ActiveChambersAdapter extends RecyclerView.Adapter<ActiveChambersAdapter.ViewHolder> {

    public static class ChamberOption {
        public int id;
        public String name;
        public boolean isPersonal;
        public boolean isSelected;
        public boolean isAddTile;
        public int colorCode;

        public ChamberOption(int id, String name, boolean isPersonal, boolean isSelected, boolean isAddTile, int colorCode) {
            this.id = id;
            this.name = name;
            this.isPersonal = isPersonal;
            this.isSelected = isSelected;
            this.isAddTile = isAddTile;
            this.colorCode = colorCode;
        }
    }

    private List<ChamberOption> options = new ArrayList<>();
    private final OnChamberSelectedListener listener;

    public interface OnChamberSelectedListener {
        void onChamberSelected(ChamberOption option);
        void onAddChamberClick();
    }

    public ActiveChambersAdapter(OnChamberSelectedListener listener) {
        this.listener = listener;
    }

    public void setOptions(List<ChamberOption> options) {
        this.options = options;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chamber_chip, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChamberOption option = options.get(position);
        holder.tvName.setText(option.name);

        if (option.isAddTile) {
            holder.ivIcon.setImageResource(R.drawable.ic_add);
            holder.cardView.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.surface_card));
            holder.cardView.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_primary));
            holder.tvName.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_primary));
            holder.itemView.setOnClickListener(v -> listener.onAddChamberClick());
            return;
        }

        if (option.isPersonal) {
            holder.ivIcon.setImageResource(R.drawable.ic_nav_home);
        } else {
            holder.ivIcon.setImageResource(R.drawable.v02_img_icons_household);
        }

        if (option.isSelected) {
            holder.cardView.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_primary));
            holder.cardView.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.green_primary));
            holder.tvName.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.white));
            holder.ivIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.getContext(), R.color.white)));
        } else {
            holder.cardView.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.surface_card));
            holder.cardView.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.divider_color));
            holder.tvName.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
            holder.ivIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary)));
        }

        holder.itemView.setOnClickListener(v -> listener.onChamberSelected(option));
    }

    @Override
    public int getItemCount() {
        return options.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        ImageView ivIcon;
        TextView tvName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            ivIcon = itemView.findViewById(R.id.ivChipIcon);
            tvName = itemView.findViewById(R.id.tvChipName);
        }
    }
}
