package com.example.fridgewise.util;

import com.example.fridgewise.R;
import java.util.ArrayList;
import java.util.List;

public class IconRegistry {

    public static class IconItem {
        private final String id;
        private final int resId;
        private final String title;
        private final String category;
        private final String defaultColorHex;

        public IconItem(String id, int resId, String title, String category, String defaultColorHex) {
            this.id = id;
            this.resId = resId;
            this.title = title;
            this.category = category;
            this.defaultColorHex = defaultColorHex;
        }

        public String getId() { return id; }
        public int getResId() { return resId; }
        public String getTitle() { return title; }
        public String getCategory() { return category; }
        public String getDefaultColorHex() { return defaultColorHex; }
    }

    private static final List<IconItem> ALL_ICONS = new ArrayList<>();

    static {
        // 1. Home & Living
        ALL_ICONS.add(new IconItem("ic_home", R.drawable.ic_nav_home, "Home", "Home", "#2D6A4F"));
        ALL_ICONS.add(new IconItem("ic_household", R.drawable.v02_img_icons_household, "Household", "Home", "#2D6A4F"));
        ALL_ICONS.add(new IconItem("ic_lock", R.drawable.ic_lock, "Security", "Home", "#2D6A4F"));
        ALL_ICONS.add(new IconItem("ic_palette", R.drawable.ic_palette, "Design", "Home", "#7B61FF"));

        // 2. Kitchen & Pantry
        ALL_ICONS.add(new IconItem("ic_fridge", R.drawable.ic_kitchen_fridge, "Fridge", "Kitchen", "#10B981"));
        ALL_ICONS.add(new IconItem("ic_cart", R.drawable.ic_shopping_cart, "Shopping Cart", "Kitchen", "#D97706"));
        ALL_ICONS.add(new IconItem("ic_shopping", R.drawable.v02_img_icons_shopping, "Groceries", "Kitchen", "#D97706"));
        ALL_ICONS.add(new IconItem("ic_tag", R.drawable.ic_tag, "Labels", "Kitchen", "#10B981"));

        // 3. Health & Wellness
        ALL_ICONS.add(new IconItem("ic_pill", R.drawable.v02_img_icons_medicne, "Medicine", "Health", "#7B61FF"));
        ALL_ICONS.add(new IconItem("ic_heart", R.drawable.ic_heart_health, "Health", "Health", "#EC4899"));
        ALL_ICONS.add(new IconItem("ic_quick_medicine", R.drawable.ic_quick_medicine, "Rx Care", "Health", "#7B61FF"));
        ALL_ICONS.add(new IconItem("ic_fitness", R.drawable.ic_fitness_dumbbell, "Fitness", "Health", "#EF4444"));

        // 4. Work & Education
        ALL_ICONS.add(new IconItem("ic_cap", R.drawable.ic_graduation_cap, "Education", "Work", "#B8860B"));
        ALL_ICONS.add(new IconItem("ic_todo", R.drawable.v02_img_icons_to_do, "Tasks", "Work", "#10B981"));
        ALL_ICONS.add(new IconItem("ic_doc", R.drawable.v02_img_icons_doccc, "Document", "Work", "#14B8A6"));
        ALL_ICONS.add(new IconItem("ic_wallet", R.drawable.ic_finance_wallet, "Finance", "Work", "#3B82F6"));
        ALL_ICONS.add(new IconItem("ic_calendar", R.drawable.ic_calendar, "Calendar", "Work", "#3B82F6"));

        // 5. Storage & Tech
        ALL_ICONS.add(new IconItem("ic_box", R.drawable.ic_box, "Storage Box", "Storage", "#4A90E2"));
        ALL_ICONS.add(new IconItem("ic_memory", R.drawable.ic_brain_memory, "Memory", "Storage", "#8B5CF6"));
        ALL_ICONS.add(new IconItem("ic_barcode", R.drawable.ic_barcode_scan, "Scanner", "Storage", "#6366F1"));
        ALL_ICONS.add(new IconItem("ic_camera", R.drawable.round_camera_alt_24, "Photos", "Storage", "#F59E0B"));
        ALL_ICONS.add(new IconItem("ic_settings", R.drawable.ic_settings, "Tools", "Storage", "#6B7280"));

        // 6. Lifestyle & Hobbies
        ALL_ICONS.add(new IconItem("ic_pet", R.drawable.v02_img_icons_pet, "Pet", "Lifestyle", "#EC4899"));
        ALL_ICONS.add(new IconItem("ic_flame", R.drawable.ic_flame, "Streak", "Lifestyle", "#F97316"));
        ALL_ICONS.add(new IconItem("ic_sparkle", R.drawable.ic_sparkle, "Special", "Lifestyle", "#EAB308"));
        ALL_ICONS.add(new IconItem("ic_bell", R.drawable.ic_notification, "Alerts", "Lifestyle", "#8B5CF6"));
    }

    public static List<IconItem> getAllIcons() {
        return new ArrayList<>(ALL_ICONS);
    }

    public static List<IconItem> getFeaturedIcons() {
        List<IconItem> featured = new ArrayList<>();
        featured.add(ALL_ICONS.get(0));  // Home
        featured.add(ALL_ICONS.get(12)); // Education / Cap
        featured.add(ALL_ICONS.get(17)); // Storage Box
        featured.add(ALL_ICONS.get(5));  // Cart
        featured.add(ALL_ICONS.get(13)); // Tasks
        featured.add(ALL_ICONS.get(8));  // Medicine Pill
        return featured;
    }

    public static List<IconItem> getIconsByCategory(String category) {
        if ("All".equalsIgnoreCase(category)) return getAllIcons();
        List<IconItem> filtered = new ArrayList<>();
        for (IconItem item : ALL_ICONS) {
            if (item.getCategory().equalsIgnoreCase(category)) {
                filtered.add(item);
            }
        }
        return filtered;
    }
}
