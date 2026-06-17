# PersonalRating Android App

An Android application for rating restaurants, dishes, and wines, built with Kotlin and Jetpack Compose.

## Features

### Categories
The app supports three main categories:
1. **Restaurants** - Rate and track restaurant visits with multiple visits per restaurant
2. **Dishes** - Rate dishes/recipes with multiple photos
3. **Wines** - Rate wines with country and source information

### Functionality

#### Restaurants
- **Add Restaurant**: Enter restaurant name, location (with map picker), first visit comment, rating (1-10), and optional photo
- **View Restaurant Details**: See all visits to a restaurant with average rating
- **Add Visit Rating**: Add additional visits to existing restaurants
- **Edit**: Modify restaurant information or individual visit ratings
- **Delete**: Remove restaurants or individual visit ratings
- **Map-based Location Selection**: Select restaurant location on an interactive Google Map with automatic address resolution

#### Dishes
- **Add Dish**: Enter dish name, comment, rating (1-10), and multiple photos
- **Edit**: Modify dish information, rating, comment, and photos
- **Delete**: Remove dish entries
- Supports multiple photos per dish

#### Wines
- **Add Wine**: Enter wine name, country, source (store/vineyard), rating (1-10), and optional photo
- **Edit**: Modify wine information
- **Delete**: Remove wine entries

## Technical Stack

### Architecture
- **MVVM Pattern**: ViewModel + Repository pattern for clean architecture
- **Room Database**: Local data persistence
- **Jetpack Compose**: Modern UI toolkit
- **Navigation Component**: Type-safe navigation between screens
- **Coroutines & Flow**: Asynchronous operations and reactive data streams

### Dependencies
- Kotlin 2.3.10
- Jetpack Compose (Material 3)
- Room 2.6.1
- Navigation Compose 2.8.5
- Coil for image loading
- Google Play Services for location
- osmdroid for OpenStreetMap-based location selection (no API key required)

### Database Schema

#### Entities
1. **Restaurant**
   - id (Primary Key)
   - title
   - location
   - latitude, longitude (optional)
   - createdAt

2. **RestaurantRating**
   - id (Primary Key)
   - restaurantId (Foreign Key)
   - pictureUri
   - comment
   - rating
   - date

3. **Dish**
   - id (Primary Key)
   - title
   - pictureUris (comma-separated)
   - comment
   - rating
   - date

4. **Wine** (Referenced as Drink in code)
   - id (Primary Key)
   - title
   - pictureUri
   - country
   - whereFrom
   - rating
   - date

## Permissions

The app requires the following permissions:
- `ACCESS_FINE_LOCATION` - For GPS location retrieval and map features
- `ACCESS_COARSE_LOCATION` - For approximate location
- `READ_EXTERNAL_STORAGE` - For accessing photos on older Android versions (up to SDK 32)
- `READ_MEDIA_IMAGES` - For accessing photos on Android 13+
- `INTERNET` - For loading map tiles from OpenStreetMap

## Project Structure

```
app/src/main/java/com/personalrating/android/
├── data/
│   ├── dao/              # Data Access Objects
│   ├── database/         # Room Database
│   ├── entity/           # Database entities
│   ├── model/            # Data models
│   └── repository/       # Repository pattern implementations
├── ui/
│   ├── components/       # Reusable Compose components
│   ├── navigation/       # Navigation setup
│   ├── screen/           # Composable screens
│   ├── theme/            # App theming
│   └── viewmodel/        # ViewModels
└── MainActivity.kt       # Main entry point
```

## Screens

### Main Screens
- **HomeScreen**: Category selection
- **RestaurantListScreen**: List of all restaurants
- **RestaurantDetailScreen**: Restaurant details with all visits
- **DishListScreen**: List of all dishes
- **DrinkListScreen**: List of all wines/drinks

### Add/Edit Screens
- **AddRestaurantScreen**: Add new restaurant with first visit
- **AddRestaurantRatingScreen**: Add additional visit to existing restaurant
- **EditRestaurantScreen**: Edit restaurant basic information
- **EditRestaurantRatingScreen**: Edit individual visit rating
- **AddDishScreen**: Add new dish
- **EditDishScreen**: Edit existing dish
- **AddDrinkScreen**: Add new drink
- **EditDrinkScreen**: Edit existing drink

## Building and Running

### Requirements
- Android Studio Ladybug | 2024.2.1 or later
- JDK 17 or higher
- Android SDK 33+ (minimum)
- Android SDK 35 (target)

### Build Instructions
1. Open the project in Android Studio
2. Sync Gradle files
3. Run on emulator or physical device (Android 13.0+)

## Features for Future Enhancement
- Sort and filter options for lists
- Export data functionality
- Photo editing capabilities
- Search functionality
- Statistics and analytics
- Backup and restore
- Sharing ratings with others
- Map view for restaurants

## Notes
- Images are stored using URI references to avoid database bloat
- All ratings use a 1-10 scale with slider input
- Dates are automatically tracked for all entries
- Restaurant visits are grouped by restaurant and sorted by date
- Delete operations show confirmation dialogs to prevent accidental deletion
