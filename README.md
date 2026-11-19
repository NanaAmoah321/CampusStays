# Campus Stays — Student Accommodation Finder

An Android app (Kotlin + Jetpack Compose) built from the Campus Stays UI design, with a local
Room (SQLite) database.

## Open and run
1. Unzip, then in Android Studio choose **File → Open** and pick the `CampusStays` folder.
2. Let Gradle sync (Android Studio downloads Gradle 8.9 and the dependencies the first time).
   If it asks to create the Gradle wrapper, accept.
3. Pick an emulator or a phone (Android 8.0 / API 26 or newer) and press **Run**.

## What's in it
| Screen | What works |
|---|---|
| Home | Campus picker, alerts bell, category chips, featured carousel, nearby list, save hearts |
| Search & Filter | Live text search, type chips, price range slider, distance dropdown, facility checkboxes, live "Show N results" count |
| Details | Photo header, price, facility tiles, caretaker card, **Call** (opens dialler) and **Message** (opens SMS with a pre-written note) |
| Saved | Everything you've hearted, filterable by type |
| Profile | Edit name/email/year, campus & preferred type, alerts toggle, working **dark mode**, Log out, and **List a place** |

## Database (Room)
- `data/Entities.kt` — `Accommodation` and `UserProfile` tables
- `data/Daos.kt` — queries (all listings, by id, saved, toggle saved, insert, delete, profile upsert)
- `data/AppDatabase.kt` — the database (`campus_stays.db`)
- `data/SeedData.kt` — 10 sample listings inserted on first launch
- `data/Repository.kt` — what the UI talks to

Every change (saving a place, editing your profile, adding or deleting a listing, dark mode) is written to the
database and survives app restarts. Screens observe the database through Kotlin Flows, so they update
instantly. To start fresh, uninstall the app or clear its storage.

## Architecture
`Room DB → Repository → AppViewModel (StateFlows) → Compose screens`, with Navigation Compose
for routing. Photos are drawn placeholders matching the design; swap `HouseImage` for real images
(e.g. Coil + an `imageUrl` column) when you have them.
