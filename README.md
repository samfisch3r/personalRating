# PersonalRating Android App

An Android application for rating restaurants, dishes, and drinks, built with Kotlin and Jetpack Compose.

## Features

### Categories
1. **Restaurants** — Track restaurants with multiple visit ratings, average score, and map-based location picking
2. **Dishes** — Rate dishes/recipes with comments and multiple photos
3. **Drinks** — Rate wines, beers, and cocktails with country, source, comment, and optional photo

### Functionality

#### Restaurants
- **Add / Edit / Delete Restaurant**: Manage restaurant name and location (with OpenStreetMap picker and reverse geocoding)
- **View Restaurant Details**: See all visits sorted by date, average rating, pinch-to-zoom photo previews, and open the restaurant location in an external maps app
- **Add / Edit / Delete Visit Rating**: Track individual visits with comment, 1–10 rating, and optional photo
- **Search & Sort**: Search by name or location and sort by Name or Rating

#### Dishes
- **Add / Edit / Delete Dish**: Track dish name, comment, 1–10 rating, and multiple photos with pinch-to-zoom previews
- **Search & Sort**: Search by name/comment and sort by Name or Rating

#### Drinks
- **Add / Edit / Delete Drink**: Track name, type (`Wine`, `Beer`, `Cocktail`), comment, country, source (`Where From`), 1–10 rating, and optional photo with pinch-to-zoom preview
- **Filter, Search & Sort**: Filter by drink type, search across fields, and sort by Name or Rating

#### Backup & Restore (Settings)
- **Full ZIP Export & Import**: Export all restaurants, visit ratings, dishes, drinks, and referenced photos into a single `.zip` archive (`backup.json` + `images/`) via Storage Access Framework and restore from a previously exported archive
- **Android Auto Backup**: Automatically backs up database and preferences (photos excluded to stay within the 25 MB quota)

## Technical Stack

- **Architecture**: MVVM (ViewModel + Repository + Room)
- **UI**: Jetpack Compose + Material 3 (`androidx.compose:compose-bom`, dynamic color, edge-to-edge)
- **Database**: Room with schema export (`exportSchema = true`, exported under `app/schemas/`)
- **Navigation**: Jetpack Navigation Compose
- **Image Loading & Selection**: Coil 3 + Android Photo Picker (`PickVisualMedia` / `PickMultipleVisualMedia`)
- **Maps & Location**: OSMDroid (OpenStreetMap, no API key required) + Google Play Services Location

## Permissions

- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` — Optional GPS location in the map picker
- `INTERNET` — Loading OpenStreetMap tiles in the location picker

*(No storage or media permissions are required thanks to Android's Photo Picker.)*

## Project Structure

```
app/
├── schemas/              # Exported Room database schemas
└── src/
    ├── main/java/com/personalrating/android/
    │   ├── data/
    │   │   ├── dao/              # Room Data Access Objects
    │   │   ├── database/         # AppDatabase
    │   │   ├── entity/           # Restaurant, RestaurantRating, Dish, Drink
    │   │   ├── model/            # RestaurantWithRatings relation
    │   │   └── repository/       # Repository layer
    │   ├── ui/
    │   │   ├── components/       # ImagePreviewDialog, PreviewableImage, RatingSlider
    │   │   ├── navigation/       # Screen routes
    │   │   ├── screen/           # Composable screens
    │   │   ├── theme/            # Material 3 theming
    │   │   └── viewmodel/        # ViewModels
    │   ├── util/                 # BackupManager, ImageHelper, ValidationUtils
    │   └── MainActivity.kt       # Entry point & NavHost
    └── test/java/com/personalrating/android/
        ├── data/repository/      # Repository unit tests
        ├── ui/navigation/        # Route builder unit tests
        └── util/                 # Validation, ImageHelper, and BackupManager tests
```

## Building and Running

### Requirements
- Android Studio with JDK 17+
- Android SDK 37.1 (`compileSdk = 37.1`, `targetSdk = 37`, `minSdk = 33`)

### Commands
```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```
