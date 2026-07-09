# 📚 BookShelf — Complete Android Project Guide

## Quick Setup Checklist

1. **Create a new Android Studio project**
   - Template: "Empty Views Activity"
   - Language: Java
   - Min SDK: API 24 (Android 7.0)
   - Package: `com.example.bookshelf`

2. **Replace `app/build.gradle`** with the provided file

3. **Sync Gradle** (Android Studio toolbar → "Sync Now")

4. **Copy all source files** into the paths described below

5. **Run on device/emulator** with internet access

---

## Project Structure

```
app/
└── src/main/
    ├── AndroidManifest.xml
    ├── java/com/example/bookshelf/
    │   ├── MainActivity.java              ← Host Activity; TabLayout + ViewPager hub
    │   ├── adapters/
    │   │   ├── BookAdapter.java           ← RecyclerView adapter + Filter
    │   │   └── SectionsPagerAdapter.java  ← FragmentPagerAdapter for 2 tabs
    │   ├── api/
    │   │   └── BookApiTask.java           ← AsyncTask; HTTP fetch + JSON parse
    │   ├── fragments/
    │   │   ├── BookListFragment.java      ← Tab 1: RecyclerView + SwipeRefresh
    │   │   └── BookDetailFragment.java    ← Tab 2: Full book details
    │   ├── models/
    │   │   └── Book.java                 ← Data model (Serializable POJO)
    │   └── notifications/
    │       └── NotificationHelper.java   ← Channel creation + show notifications
    └── res/
        ├── layout/
        │   ├── activity_main.xml         ← TabLayout + ViewPager
        │   ├── fragment_book_list.xml    ← SwipeRefreshLayout + RecyclerView
        │   ├── fragment_book_detail.xml  ← NestedScrollView + ConstraintLayout
        │   └── item_book.xml            ← Custom MaterialCardView item
        ├── drawable/
        │   ├── ic_book_placeholder.xml  ← VectorDrawable for missing covers
        │   ├── bg_button_preview.xml    ← Gradient pill button (CUSTOM UI)
        │   ├── bg_rating_badge.xml      ← Amber badge for star rating
        │   ├── bg_book_cover_small.xml  ← Rounded left-corner card thumbnail
        │   └── bg_book_cover_large.xml  ← Rounded detail screen cover
        ├── menu/
        │   ├── menu_book_list.xml       ← SearchView + Refresh + About
        │   └── menu_book_detail.xml     ← Share button
        └── values/
            ├── colors.xml
            ├── strings.xml
            └── themes.xml
```

---

## Architecture Explanation (for your video)

### Why One Activity + Two Fragments?

The project says **"multi-fragment design, single-activity NOT allowed."**
This means screen navigation happens via **Fragments** (not by starting new Activities).

```
MainActivity (the container)
├── BookListFragment   → Tab 1 — the RecyclerView list
└── BookDetailFragment → Tab 2 — the detail screen
```

`MainActivity` never shows content itself — it's purely a host for the
`TabLayout`, `ViewPager`, and the two Fragments.

### The Communication Chain

```
User taps book card
        ↓
BookAdapter.OnBookClickListener.onBookClick()
        ↓
BookListFragment.notifyBookSelected(book)
        ↓
MainActivity.onBookSelected(book)   ← via interface
        ↓
BookDetailFragment.showBook(book)   ← direct method call
```

This keeps Fragments decoupled — neither knows about the other.

### How AsyncTask Works (for your video)

```
Main Thread                    Background Thread
    │                                  │
    ├─ execute("android")              │
    │         ↓                        │
    ├─ onPreExecute()                  │
    │    (show ProgressBar)            │
    │                        ┌─────────┤
    │                        │ doInBackground()
    │                        │   • Open HttpURLConnection
    │                        │   • Read JSON response
    │                        │   • Parse JSON → List<Book>
    │                        └─────────┤
    │                                  │
    ├─ onPostExecute(result) ←─────────┘
    │    (hide ProgressBar)
    │    (call callback.onBooksLoaded OR .onError)
    │    (show notification)
```

### Tab 2 Default Content (First Item Rule)

When books load for the first time, `BookListFragment.onBooksLoaded()` does this:

```java
Book firstBook = books.get(0);
notifyBookSelected(firstBook);  // → MainActivity → BookDetailFragment.showBook()
```

This satisfies: *"If no item has been selected yet, Tab 2 MUST default to displaying
the details of the very first item."*

### SearchView + Filter Architecture

```
User types in SearchView
        ↓
SearchView.OnQueryTextListener.onQueryTextChange(text)
        ↓
BookAdapter.getFilter().filter(text)
        ↓
Filter.performFiltering()  ← BACKGROUND thread
   • Loop bookListFull
   • title.contains(query) OR author.contains(query)
   • Add matches to filteredList
        ↓
Filter.publishResults()    ← MAIN thread
   • Replace bookListFilter with filteredList
   • notifyDataSetChanged()
        ↓
RecyclerView re-renders with filtered items
```

---

## Requirements Checklist

| Requirement | Implementation | File |
|---|---|---|
| Multi-fragment design | Two Fragments hosted in one Activity | `MainActivity.java` |
| TabLayout + ViewPager | Linked in `onCreate()` | `activity_main.xml`, `MainActivity.java` |
| RecyclerView (no ListView) | `RecyclerView` + `BookAdapter` | `fragment_book_list.xml`, `BookAdapter.java` |
| AsyncTask (deprecated, required) | `BookApiTask extends AsyncTask` | `BookApiTask.java` |
| Real API data (no dummies) | Google Books API calls | `BookApiTask.java` |
| Tab 2 default = first item | Called in `onBooksLoaded()` | `BookListFragment.java` |
| ProgressBar while loading | Shown/hidden in `showLoading()` | `BookListFragment.java` |
| Notification on success | `NotificationHelper.showSuccessNotification()` | `NotificationHelper.java` |
| Notification on error | `NotificationHelper.showErrorNotification()` | `NotificationHelper.java` |
| Menu (Options Menu) | Two menus: search/refresh + share | `menu_book_list.xml`, `menu_book_detail.xml` |
| Material Design UI | `MaterialCardView`, `MaterialToolbar`, `TabLayout` | All layout files |
| Custom UI element | Gradient pill button, rating badge chip | `bg_button_preview.xml`, `item_book.xml` |
| Pull-to-Refresh *(Extra Credit)* | `SwipeRefreshLayout` wrapping RecyclerView | `fragment_book_list.xml` |
| Search/Filter *(Extra Credit)* | `SearchView` + `Filterable` adapter | `BookAdapter.java`, `menu_book_list.xml` |

---

## Common Issues & Solutions

**Q: App crashes with "NetworkOnMainThreadException"**
A: You are trying to do network work on the main thread.
   Ensure all HTTP calls are inside `doInBackground()` in `BookApiTask.java`.

**Q: Notifications don't appear on Android 13+**
A: The app must request `POST_NOTIFICATIONS` at runtime. This is handled in
   `MainActivity.requestNotificationPermissionIfNeeded()`. Accept the permission dialog.

**Q: Images don't load**
A: Glide requires `INTERNET` permission (in `AndroidManifest.xml`) and the URL
   must be HTTPS. `BookApiTask.parseJson()` forces `http://` → `https://`.

**Q: Tab 2 is blank when app starts**
A: The Fragment views may not yet be created when `showBook()` is first called.
   `BookDetailFragment.showBook()` stores the book in `currentBook`, and
   `onViewCreated()` calls `populateViews(currentBook)` when the view is ready.

**Q: RecyclerView items look wrong after filtering**
A: Ensure `adapter.getFilter().filter("")` is called when the SearchView closes.
   This is handled in `setOnActionExpandListener` in `BookListFragment.setupMenu()`.

---

## Google Books API — No Key Required

The endpoint used:
```
https://www.googleapis.com/books/v1/volumes?maxResults=20&q=android+programming
```

- Returns up to 20 results per query
- No authentication key needed for basic searches
- Rate limit: 1,000 requests/day without a key (plenty for development)
- To increase limit: create a project at console.cloud.google.com and add `&key=YOUR_KEY`
