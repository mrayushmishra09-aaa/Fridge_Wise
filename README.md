<!-- ============================================= -->
<!--                 FRIDGEWISE                    -->
<!-- ============================================= -->

<p align="center">
  <img src="https://img.shields.io/badge/Android-Java-3DDC84?style=for-the-badge&logo=android&logoColor=white"/>
  <img src="https://img.shields.io/badge/UI-Material%20Design%203-orange?style=for-the-badge"/>
  <img src="https://img.shields.io/badge/Database-Room-blue?style=for-the-badge"/>
  <img src="https://img.shields.io/badge/AI-Gemini-7C4DFF?style=for-the-badge"/>
  <img src="https://img.shields.io/badge/Status-Active%20Development-brightgreen?style=for-the-badge"/>
</p>

<h1 align="center">
🧊 FridgeWise
</h1>

<p align="center">
<b>Intelligent Home & Life Management Assistant</b>
</p>

<p align="center">
Smart Inventory • Health & Medication Tracking • Secure Document Vault • Proactive Reminders
</p>

---

# 📱 About

**FridgeWise** is an all-in-one personal management assistant engineered to simplify everyday life, reduce household waste, and eliminate daily cognitive overload.

By unifying smart food inventory tracking, custom space organization, medication schedules, digital document storage, and daily task management into a single proactive dashboard, FridgeWise acts as an intuitive external memory for your physical environment. Built natively in **Java** with **Android SDK**, **Material Design 3**, **Room Database**, **WorkManager**, and **Google Gemini AI**, it delivers timely insights, automated reminders, and seamless item organization before things expire, get misplaced, or fall behind schedule.

---

# 📸 Screenshots

| Home Dashboard | Spaces |
|:--------------:|:------:|
| ![Home](docs/screenshots/home.png) | ![Spaces](docs/screenshots/spaces.png) |

| Inventory & Expiry | Add Item & Barcode Scanner |
|:------------------:|:-------------------------:|
| ![Inventory](docs/screenshots/inventory.png) | ![Add Item](docs/screenshots/add_item.png) |

| Streak & Progress | Profile & Settings |
|:-----------------:|:------------------:|
| ![Progress](docs/screenshots/progress.png) | ![Settings](docs/screenshots/settings.png) |

---

# ✨ Features

### 🧊 Smart Refrigerator & Food Inventory
- **Freshness & Expiry Tracking:** Visual countdowns and status indicators for upcoming expiration dates.
- **Chamber Management:** Separate storage views for Fridge, Freezer, Pantry, and Personal Chambers.
- **Category Filtering & Search:** Instant filtering by Dairy, Vegetables, Fruits, Non-veg, Bakery, and Spices.

### 🏷️ Custom Spaces & Collections
- **Flexible Organization:** Create custom spaces for Household items, Pets, Toolboxes, and Storage.
- **Custom Icons & Tags:** Personalized space icons and category tagging.

### 💊 Medicine & Health Tracker
- **Dosage Reminders:** Schedule medication intake with exact times and dosages.
- **Prescription Expiry:** Track medical supplies and receive early expiration alerts.

### 📄 Document Vault & Receipt Storage
- **Digital Storage:** Store bills, warranties, IDs, and receipts securely.
- **Attachment Previews:** Image attachments with full-screen viewer support.

### 🛒 Shopping Lists & Todo Tasks
- **Interactive Checklists:** Easily add, edit, and cross off grocery items.
- **Task Priorities:** Manage daily home tasks with priority levels and scheduled deadlines.

### 🤖 Gemini AI Assistant (`GeminiManager`)
- **Smart Insights:** Automated food storage advice, freshness tips, and meal recipe ideas.
- **Expiry Prevention:** AI suggestions on how to utilize items nearing expiration.

### 🔍 Barcode Scanner & Product Lookup
- **ML Kit Scanning:** Instant product barcode scanning via camera (`BarcodeScannerActivity`).
- **Open Food Facts Integration:** Automated item name and category fetching via `ProductLookupManager`.

### 🔔 Resilient Reminder & Notification System
- **Background Reliability:** Built on Android `WorkManager` (`RescheduleRemindersWorker`, `NotificationActionWorker`, `CleanupWorker`) to ensure notifications trigger accurately across system reboots.
- **Adaptive Personality Engine:** Human-like notification messages based on user interaction history.

### 🔐 Security & PIN Protection
- **Private Space Safeguards:** Biometric and PIN authentication dialogs (`SetupPinDialog`, `SecurityAuthDialog`) for sensitive documents and personal spaces.

### 🔥 Streak & Progress Journal
- **Daily Usage Streaks:** Interactive calendar heatmap tracking task completions and usage streaks.
- **Activity Logging:** Visual record of recent actions and food safety milestones.

---

# 🛠 Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Java (Android SDK) |
| **Architecture** | MVVM (Model-View-ViewModel) |
| **UI Components** | Material Design 3, ViewBinding, ConstraintLayout, CardView |
| **Database** | Room Database, LiveData |
| **Background Processing** | Android WorkManager |
| **AI Integration** | Google Gemini API (`GeminiManager`) |
| **Computer Vision** | Google ML Kit Barcode Scanning |
| **Network & REST** | Open Food Facts API (`ProductLookupManager`) |
| **Security** | Encrypted Preferences & PIN / Biometric Auth |
| **IDE** | Android Studio |

---

# 📂 Project Structure

```
FridgeWise
│
├── app/src/main/java/com/example/fridgewise
│   ├── adapter/             # RecyclerView adapters (Food, Medicine, Spaces, Todo, Docs, etc.)
│   ├── data/                # Database (AppDatabase), DAOs, Workers, & API Managers
│   │   ├── ActivityDao.java
│   │   ├── AppDatabase.java
│   │   ├── CustomSpaceDao.java
│   │   ├── DocumentDao.java
│   │   ├── FoodItemDao.java
│   │   ├── GeminiManager.java
│   │   ├── MedicineDao.java
│   │   ├── NotificationActionWorker.java
│   │   ├── PreferenceManager.java
│   │   ├── ProductLookupManager.java
│   │   └── WorkManager Integration...
│   ├── model/               # Data entities (FoodItem, MedicineEntity, CustomSpace, etc.)
│   ├── ui/
│   │   ├── activities/      # MainActivity, BarcodeScannerActivity, DocumentViewerActivity
│   │   ├── bottomsheet/     # Settings, Appearance, Food Info, Add Item bottom sheets
│   │   ├── dialog/          # SecurityAuthDialog, SetupPinDialog, NoteEditor
│   │   ├── fragments/       # HomeFragment, InventoryFragment, Med_section, StreakFragment...
│   │   └── viewmodel/       # HomeViewModel, CustomSpaceViewModel, ProfileViewModel
│   └── FridgeWiseApp.java   # Application entry point & WorkManager initialization
│
├── app/src/main/res
│   ├── drawable/            # Custom vectors, icons, and illustrations
│   ├── layout/              # XML layouts for screens, fragments, and bottom sheets
│   └── values/              # Material colors, strings, themes, and styles
│
└── docs/screenshots/        # App screenshots for GitHub documentation
```

---

# 📈 Development Status

| Module | Status |
|---|:---:|
| Home Dashboard UI & Insights | ✅ Complete |
| Food Inventory & Expiry Engine | ✅ Complete |
| Room Database Integration | ✅ Complete |
| Custom Spaces & Collections | ✅ Complete |
| Medicine & Health Section | ✅ Complete |
| Document Vault & Receipts | ✅ Complete |
| Shopping List & Todo Management | ✅ Complete |
| Barcode Scanner & Open Food Facts API | ✅ Complete |
| Gemini AI Assistant | ✅ Complete |
| WorkManager Background Reminders | ✅ Complete |
| Security PIN & Biometric Lock | ✅ Complete |
| Progress & Streak Tracker | ✅ Complete |
| Appearance & Dark Mode | ✅ Complete |

---

# 💻 Developer

**Ayush Mishra**  
*BCA Student | Android Developer | UI Designer*

---

# 📜 License

This project is licensed under the **MIT License**.

<p align="center">
Made with ❤️ using Java & Android Studio
</p>
