package com.example.fridgewise.model;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.io.Serializable;

@Entity(
    tableName = "custom_spaces",
    indices = {
        @Index("chamberId"),
        @Index("isChamber")
    }
)
public class CustomSpace implements Serializable {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String name;
    private String description;
    private int iconResId; // Default icon resource
    private int colorCode; // Theme color code
    private String privacyStatus; // e.g. "Private", "Shared"
    private String imageUri; // Optional custom photo URI

    // Capabilities (Item Features)
    private boolean hasCheckbox;
    private boolean hasReminder;
    private boolean hasNotes;
    private boolean hasQuantity;
    private boolean hasDate;
    private boolean hasAttachments;
    private boolean isStreakEnabled;
    private boolean hasBarcode;
    private boolean hasQuickInput;

    // Completion behavior
    private int autoRemoveDuration; // 0: Never, 1: 24h, 7: 7 days

    // Security & Visibility State
    private boolean isProtected;
    private boolean isHidden;
    private boolean isArchived;
    private String pinHash;
    private String pinSalt;
    private String protectionType; // "NONE", "MASTER_PIN", "CUSTOM_PIN"

    // Hierarchy & Containment
    private int chamberId = 0;
    private boolean isChamber = true;

    public CustomSpace(String name, int iconResId, String imageUri) {
        this.name = name;
        this.iconResId = iconResId;
        this.imageUri = imageUri;
        this.description = "";
        this.colorCode = 0;
        this.privacyStatus = "Private";
        this.hasCheckbox = false;
        this.hasReminder = false;
        this.hasNotes = false;
        this.hasQuantity = false;
        this.hasDate = false;
        this.hasAttachments = false;
        this.isStreakEnabled = true;
        this.hasBarcode = false;
        this.hasQuickInput = false;
        this.autoRemoveDuration = 0;
        this.isProtected = false;
        this.isHidden = false;
        this.isArchived = false;
        this.pinHash = null;
        this.pinSalt = null;
        this.protectionType = "NONE";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getIconResId() { return iconResId; }
    public void setIconResId(int iconResId) { this.iconResId = iconResId; }

    public int getColorCode() { return colorCode; }
    public void setColorCode(int colorCode) { this.colorCode = colorCode; }

    public String getPrivacyStatus() { return privacyStatus; }
    public void setPrivacyStatus(String privacyStatus) { this.privacyStatus = privacyStatus; }

    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public boolean isHasCheckbox() { return hasCheckbox; }
    public void setHasCheckbox(boolean hasCheckbox) { this.hasCheckbox = hasCheckbox; }

    public boolean isHasReminder() { return hasReminder; }
    public void setHasReminder(boolean hasReminder) { this.hasReminder = hasReminder; }

    public boolean isHasNotes() { return hasNotes; }
    public void setHasNotes(boolean hasNotes) { this.hasNotes = hasNotes; }

    public boolean isHasQuantity() { return hasQuantity; }
    public void setHasQuantity(boolean hasQuantity) { this.hasQuantity = hasQuantity; }

    public boolean isHasDate() { return hasDate; }
    public void setHasDate(boolean hasDate) { this.hasDate = hasDate; }

    public boolean isHasAttachments() { return hasAttachments; }
    public void setHasAttachments(boolean hasAttachments) { this.hasAttachments = hasAttachments; }

    public boolean isStreakEnabled() { return isStreakEnabled; }
    public void setStreakEnabled(boolean streakEnabled) { this.isStreakEnabled = streakEnabled; }

    public boolean isHasBarcode() { return hasBarcode; }
    public void setHasBarcode(boolean hasBarcode) { this.hasBarcode = hasBarcode; }

    public boolean isHasQuickInput() { return hasQuickInput; }
    public void setHasQuickInput(boolean hasQuickInput) { this.hasQuickInput = hasQuickInput; }

    public int getAutoRemoveDuration() { return autoRemoveDuration; }
    public void setAutoRemoveDuration(int autoRemoveDuration) { this.autoRemoveDuration = autoRemoveDuration; }

    public boolean isProtected() { return isProtected; }
    public void setProtected(boolean aProtected) { isProtected = aProtected; }

    public boolean isHidden() { return isHidden; }
    public void setHidden(boolean hidden) { isHidden = hidden; }

    public boolean isArchived() { return isArchived; }
    public void setArchived(boolean archived) { isArchived = archived; }

    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }

    public String getPinSalt() { return pinSalt; }
    public void setPinSalt(String pinSalt) { this.pinSalt = pinSalt; }

    public String getProtectionType() { return protectionType; }
    public void setProtectionType(String protectionType) { this.protectionType = protectionType; }

    public int getChamberId() { return chamberId; }
    public void setChamberId(int chamberId) { this.chamberId = chamberId; }

    public boolean isChamber() { return isChamber; }
    public void setChamber(boolean chamber) { isChamber = chamber; }
}
