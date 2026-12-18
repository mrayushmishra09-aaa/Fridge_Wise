package com.example.fridgewise.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fridgewise.R;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class SpacesGridAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_SPACE = 0;
    private static final int VIEW_TYPE_CREATE = 1;

    public interface OnSpaceClickListener {
        void onSpaceClick(SpaceItem item);
        void onSpaceLongClick(SpaceItem item, View view);
        void onCreateSpaceClick();
    }

    public static class SpaceItem {
        public String name;
        public List<String> collectionNames;
        public int colorCode;
        public boolean isCreateTile;

        public SpaceItem(String name, List<String> collectionNames, int colorCode, boolean isCreateTile) {
            this.name = name;
            this.collectionNames = collectionNames != null ? collectionNames : new ArrayList<>();
            this.colorCode = colorCode;
            this.isCreateTile = isCreateTile;
        }
    }

    private final List<SpaceItem> items = new ArrayList<>();
    private final OnSpaceClickListener listener;

    public SpacesGridAdapter(OnSpaceClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<SpaceItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).isCreateTile ? VIEW_TYPE_CREATE : VIEW_TYPE_SPACE;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_CREATE) {
            View view = inflater.inflate(R.layout.item_create_space_tile, parent, false);
            return new CreateViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_space_card, parent, false);
            return new SpaceViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        SpaceItem item = items.get(position);
        if (holder instanceof SpaceViewHolder) {
            SpaceViewHolder svh = (SpaceViewHolder) holder;
            svh.tvName.setText(item.name);

            int baseSurface = ContextCompat.getColor(svh.itemView.getContext(), R.color.surface_card);
            float density = svh.itemView.getContext().getResources().getDisplayMetrics().density;
            if (item.colorCode != 0) {
                // Safely composite soft 15% accent color over base surface color for perfect Dark & Light mode contrast
                int softBg = ColorUtils.compositeColors(ColorUtils.setAlphaComponent(item.colorCode, 38), baseSurface);
                svh.cardRoot.setCardBackgroundColor(softBg);
                svh.cardRoot.setStrokeColor(ColorStateList.valueOf(item.colorCode));
                svh.cardRoot.setStrokeWidth((int) (2 * density));
            } else {
                svh.cardRoot.setCardBackgroundColor(baseSurface);
                svh.cardRoot.setStrokeColor(ContextCompat.getColor(svh.itemView.getContext(), R.color.divider_color));
                svh.cardRoot.setStrokeWidth((int) (1 * density));
            }

            if (item.collectionNames.isEmpty()) {
                svh.tvEmptyIndicator.setVisibility(View.VISIBLE);
                for (TextView tv : svh.tvTags) {
                    if (tv != null) tv.setVisibility(View.GONE);
                }
                if (svh.tvDots != null) svh.tvDots.setVisibility(View.GONE);
            } else {
                svh.tvEmptyIndicator.setVisibility(View.GONE);
                int size = item.collectionNames.size();
                for (int i = 0; i < 4; i++) {
                    if (svh.tvTags[i] != null) {
                        if (i < size) {
                            svh.tvTags[i].setText(item.collectionNames.get(i));
                            svh.tvTags[i].setVisibility(View.VISIBLE);
                        } else {
                            svh.tvTags[i].setVisibility(View.GONE);
                        }
                    }
                }
                if (svh.tvDots != null) {
                    svh.tvDots.setVisibility(size > 4 ? View.VISIBLE : View.GONE);
                }
            }

            svh.itemView.setOnClickListener(v -> listener.onSpaceClick(item));
            svh.itemView.setOnLongClickListener(v -> {
                listener.onSpaceLongClick(item, v);
                return true;
            });
        } else if (holder instanceof CreateViewHolder) {
            CreateViewHolder cvh = (CreateViewHolder) holder;
            cvh.itemView.setOnClickListener(v -> listener.onCreateSpaceClick());
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class SpaceViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardRoot;
        TextView tvName, tvEmptyIndicator, tvDots;
        TextView[] tvTags = new TextView[4];

        public SpaceViewHolder(@NonNull View itemView) {
            super(itemView);
            cardRoot = itemView.findViewById(R.id.cardSpaceRoot);
            tvName = itemView.findViewById(R.id.tvSpaceName);
            tvEmptyIndicator = itemView.findViewById(R.id.tvEmptyIndicator);
            tvDots = itemView.findViewById(R.id.tvDots);
            tvTags[0] = itemView.findViewById(R.id.tvTag1);
            tvTags[1] = itemView.findViewById(R.id.tvTag2);
            tvTags[2] = itemView.findViewById(R.id.tvTag3);
            tvTags[3] = itemView.findViewById(R.id.tvTag4);
        }
    }

    static class CreateViewHolder extends RecyclerView.ViewHolder {
        public CreateViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }
}
