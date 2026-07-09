# BookShelf

An Android app that searches and browses books using the [Google Books API](https://developers.google.com/books). Built for the MOB2 final project with a multi-fragment architecture, `AsyncTask` networking, and Material Design UI.

## Features

- **Two-tab layout** — Books list and book details (`TabLayout` + `ViewPager`)
- **Google Books search** — Fetches results via `AsyncTask` and `HttpURLConnection`
- **RecyclerView list** — Custom card items with cover thumbnails (Glide)
- **Book details** — Title, authors, publisher, rating, description, and preview link
- **Pull to refresh** — Reload books on the list tab
- **Search filter** — Filter loaded books by title or author
- **Favorites-style UX** — Tap a book to show it on the Details tab
- **Notifications** — Success/error alerts when books load (Android 13+ permission supported)

## Tech Stack

| Area | Technology |
|------|------------|
| Language | Java |
| Min SDK | 24 (Android 7.0) |
| Target / Compile SDK | 34 |
| UI | Material Components, ConstraintLayout, RecyclerView |
| Networking | `AsyncTask`, Google Books REST API |
| Images | Glide 4.16 |
| Build | Gradle 8.7, Android Gradle Plugin 8.3 |

## Screenshots

| Books tab | Details tab |
|-----------|-------------|
| Search, refresh, and scroll through results | Full book info and Google Books preview |

## Getting Started

### Prerequisites

- [Android Studio](https://developer.android.com/studio) (recommended) or JDK 17 + Android SDK
- A device or emulator with internet access
- A Google Books API key (recommended to avoid rate limits)

### 1. Clone the repository

```bash
git clone https://github.com/iChillyO/BookShelf.git
cd BookShelf
```

### 2. Configure SDK and API key

Copy the example file and edit it:

```bash
cp local.properties.example local.properties
```

Set your paths and API key in `local.properties` (this file is gitignored):

```properties
sdk.dir=C\:\\Users\\YourName\\AppData\\Local\\Android\\Sdk
GOOGLE_BOOKS_API_KEY=your_api_key_here
```

To get an API key:

1. Open [Google Cloud Console](https://console.cloud.google.com/)
2. Create or select a project
3. Enable **Books API**
4. Create an API key under **Credentials**

### 3. Build and run

**Android Studio:** Open the project → **Sync Project with Gradle Files** → Run on device/emulator.

**Command line:**

```bash
# Windows
.\gradlew.bat :app:assembleDebug

# macOS / Linux
./gradlew :app:assembleDebug
```

Debug APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure

```
app/src/main/
├── AndroidManifest.xml
├── java/com/example/bookshelf/
│   ├── MainActivity.java
│   ├── adapters/          # RecyclerView + ViewPager adapters
│   ├── api/               # BookApiTask (AsyncTask)
│   ├── fragments/         # BookListFragment, BookDetailFragment
│   ├── models/            # Book POJO
│   └── notifications/     # NotificationHelper
└── res/
    ├── layout/
    ├── drawable/
    ├── menu/
    └── values/
```

## Architecture

```
MainActivity
├── BookListFragment (Tab 1)   → API fetch, RecyclerView, search, refresh
└── BookDetailFragment (Tab 2) → Selected book details
```

`MainActivity` forwards book selection from the list tab to the details tab. Fragments stay decoupled and communicate through interfaces.

## API Endpoint

Default search query: `android programming`

```
https://www.googleapis.com/books/v1/volumes?maxResults=20&q=android+programming&key=YOUR_API_KEY
```

## Troubleshooting

| Error | What to do |
|-------|------------|
| **429** Too Many Requests | Add `GOOGLE_BOOKS_API_KEY` to `local.properties`, rebuild, wait a minute, pull to refresh |
| **503** Service Unavailable | Temporary Google outage — retry after a short wait |
| **403** Forbidden | Enable Books API and check API key restrictions in Cloud Console |
| App closes on launch | Rebuild after pulling latest code (menu lifecycle fixes are included) |

## Documentation

See [PROJECT_GUIDE.md](PROJECT_GUIDE.md) for a full walkthrough of architecture, `AsyncTask` flow, and file-by-file explanations (useful for demos and grading).

## License

Academic / course project. Use and modify as needed for your assignment.
