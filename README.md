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
- **View Restaurant Details**: See all visits sorted by date, average rating, and open the restaurant location in an external maps app
- **Add / Edit / Delete Visit Rating**: Track individual visits with comment, 1–10 rating, and optional photo

#### Dishes
- **Add / Edit / Delete Dish**: Track dish name, comment, 1–10 rating, and multiple photos
- **Search & Sort**: Search by name/comment and sort by Name or Rating

#### Drinks
- **Add / Edit / Delete Drink**: Track name, type (`Wine`, `Beer`, `Cocktail`), comment, country, source (`Where From`), 1–10 rating, and optional photo
- **Filter, Search & Sort**: Filter by drink type, search across fields, and sort by Name or Rating

#### Backup & Restore (Settings)
- **Local JSON Export & Import**: Export all restaurants, visit ratings, dishes, and drinks to a JSON file via Storage Access Framework and restore from a previously exported file
- **Android Auto Backup**: Automatically backs up database and preferences (photos excluded to stay within the 25 MB quota)

## Technical Stack

- **Architecture**: MVVM (ViewModel + Repository + Room)
- **UI**: Jetpack Compose + Material 3 (`androidx.compose:compose-bom`)
- **Database**: Room with schema export (`exportSchema = true`)
- **Navigation**: Jetpack Navigation Compose
- **Image Loading & Selection**: Coil 3 + Android Photo Picker (`PickVisualMedia` / `PickMultipleVisualMedia`)
- **Maps & Location**: OSMDroid (OpenStreetMap, no API key required) + Google Play Services Location

## Permissions

- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` — Optional GPS location in the map picker
- `INTERNET` — Loading OpenStreetMap tiles in the location picker

*(No storage or media permissions are required thanks to Android's Photo Picker.)*

## Project Structure

```
app/src/main/java/com/personalrating/android/
├── data/
│   ├── dao/              # Room Data Access Objects
│   ├── database/         # AppDatabase
│   ├── entity/           # Restaurant, RestaurantRating, Dish, Drink
│   ├── model/            # RestaurantWithRatings relation
│   └── repository/       # Repository layer
├── ui/
│   ├── components/       # ImagePreviewDialog, PreviewableImage
│   ├── navigation/       # Screen routes
│   ├── screen/           # Composable screens
│   ├── theme/            # Material 3 theming
│   └── viewmodel/        # ViewModels
├── util/                 # BackupManager, ImageHelper, ValidationUtils
└── MainActivity.kt       # Entry point & NavHost
```

## Building and Running

### Requirements
- Android Studio with JDK 17+
- Android SDK 37.1 (`compileSdk`), Android 13+ (`minSdk = 33`)

### Commands
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
