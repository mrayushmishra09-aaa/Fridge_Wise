# FridgeWise Architecture Review Context

Working notes for the project-wide polishing and architecture discussion. This is an inspection snapshot, not a migration plan or an assertion that every subsystem has been exhaustively audited. Recheck code before implementing any change.

## Project shape observed

- Single Android app module (`:app`), Java source, XML/View UI; packages are organized by technical role: `ui/activities`, `ui/fragments`, `ui/viewmodel`, `data`, `model`, `util`, `adapter`, `widget`.
- Navigation Component is present. `MainActivity` owns a NavHost and bottom navigation; it also contains destination-to-tab mapping, biometric gate setup, startup decisions, permissions/background scheduling (continued later in file).
- Room is the local source of truth across food, todo, medicine, shopping, documents, custom spaces, activity and notification interaction data. `AppDatabase` is a singleton with schema version 27 and explicit migration chain from 17 through 27.
- WorkManager workers and notification receivers support reminder actions, follow-ups, reboot rescheduling and cleanup. The project documentation calls reminders a core system.
- ViewModels and LiveData exist, but only a small subset of screens seem to have dedicated ViewModels. Current architecture is a pragmatic layered/feature-by-folder app, not strict Clean Architecture / MVVM throughout.
- No Kotlin source was found in the initial inventory. UI is based on Android Views and Fragments; a Compose rewrite is not inherently required for polishing.

## Evidence-backed strengths

- Persistent data has explicit Room entities/DAOs and a long migration history rather than being held only in screen state.
- Reminder/background work has dedicated components and documented test strategy.
- ViewModels use lifecycle-aware LiveData and executor-backed database work in several important flows.
- Navigation Component, CameraX, Room, WorkManager, Credential Manager, and test dependencies are already established.
- Existing tests cover selected reminder logic, permission utility, personality engine, a DAO, and a worker. This is a useful foundation even though it does not yet prove end-to-end reliability.

## Risks and questions to verify in deeper review

1. **Data loss risk:** `AppDatabase` registers migrations and also calls `fallbackToDestructiveMigration()`. For production user data, fallback behavior and coverage of every supported old version need explicit review; migration tests/schema snapshots are not apparent (`exportSchema = false`). Do not remove fallback blindly without understanding supported install/update paths.
2. **Layer leakage / testability:** `HomeViewModel` directly obtains the global database singleton, constructs `GeminiManager` and `PreferenceManager`, uses application resources, and performs broad dashboard aggregation. This couples orchestration, data access, and presentation decisions and makes isolated testing harder.
3. **Large classes / mixed responsibilities:** At least several Fragments exceed 500 lines; adapters and `PreferenceManager` are also large. Screen code likely mixes view wiring, validation, persistence, navigation, and domain decisions. This should be assessed by representative workflow before wholesale refactoring.
4. **Reminder correctness:** `NotificationActionWorker` directly gets the singleton DB and does multiple DAO operations. Need inspect transaction/idempotency/error handling, worker constraints/retry semantics, notification ID collisions, and scheduling/rescheduling guarantees before claiming the reminder path is robust. Worker currently returns success after action dispatch, even for unknown action values.
5. **Preferences ownership:** `PreferenceManager` wraps a large secure SharedPreferences store with dozens of unrelated settings and synchronous getters/setters. Verify which values are genuinely secrets, behavior on key invalidation/recreation, and whether app startup may block. Avoid a blind migration to DataStore; encrypted-storage needs differ by value.
6. **Dependency injection:** No DI framework surfaced in the initial scan. Constructor injection is limited; singleton/static access complicates tests. A small manual application-scoped container may be safer than introducing Hilt across the whole app solely for modernization.
7. **Data consistency:** DAOs expose both synchronous query methods and LiveData; callers must consistently keep synchronous work off main. Search more broadly for any main-thread DB access and inspect AppExecutor behavior.
8. **Build hygiene:** Version catalog indicates AGP 9.3.2, Room 2.6.1, WorkManager 2.9.0, Navigation 2.7.7, CameraX 1.4.1 and target/compile SDK 35 at inspection time. Build file has duplicate `googleid` dependency, release minification disabled, and a Gemini key injected from local.properties into BuildConfig. Check secrets/build variants and compatibility before changing dependency versions. A version being old/new alone is not sufficient evidence for a migration.
9. **Navigation / entrypoint complexity:** MainActivity has extensive manual tab mapping and startup gating. Inspect graph and back-stack behavior before considering Navigation upgrades or multi-back-stack changes.
10. **Legacy/unused code:** `MainActivity2`, legacy support dependency, and many utilities/features may be unused or retained intentionally. Confirm references before cleanup.

## Conservative modernization principles

- Preserve Java/XML and the single app module while polishing unless a concrete pain point requires a change.
- Treat Room data, reminder scheduling, notification actions, and encrypted values as high-risk boundaries.
- First document observable behavior and add/strengthen focused tests around a boundary before refactoring it. This is a recommendation for future execution, not a test run performed during this inspection.
- Prefer incremental seams: ViewModel -> repository interface/implementation -> DAO; keep UI behavior stable and move one workflow at a time.
- Introduce dependency injection only if it materially improves lifecycle ownership and testability; do not combine DI adoption, Kotlin conversion, Compose migration, navigation migration, and database refactoring into one project.
- Prioritize correctness, recoverability, and maintainability over architectural fashion. “100% safe” cannot be guaranteed for a migration; safe means bounded, reversible where practical, and backed by migration/behavior verification.

## Initial priority order for the next review

1. Audit Room migration chain and backup/restore behavior.
2. Trace reminder lifecycle end to end (creation -> schedule -> delivery -> action -> reschedule/reboot -> permission loss/time change).
3. Inspect threading and DAO call sites for main-thread access and stale/concurrent dashboard state.
4. Choose one representative large workflow and map UI/domain/data responsibilities.
5. Review build/configuration and secret handling, then identify low-risk cleanup.
6. Convert findings into phased changes with explicit risk and verification gates.

## Scope / confidence

Initial inventory and spot reads covered Gradle configuration, version catalog, manifest, testing docs, app class, database, HomeViewModel, MainActivity, PreferenceManager, and NotificationActionWorker. Search results also surfaced large UI classes and a small ViewModel footprint. This is enough to guide the next discussion, but not enough to certify all call sites, security behavior, runtime behavior, or every migration.
