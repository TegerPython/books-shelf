package com.example.bookshelf.api;

import android.os.AsyncTask;
import android.util.Log;

import com.example.bookshelf.BuildConfig;
import com.example.bookshelf.models.Book;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * BookApiTask.java — AsyncTask subclass for Google Books API calls
 *
 * ⚠️  WHY AsyncTask? ⚠️
 * AsyncTask was deprecated in API level 30 (Android 11) because it has
 * well-known issues with memory leaks and lifecycle mismanagement.
 * Modern alternatives are: ViewModel + LiveData, Kotlin Coroutines, or RxJava.
 *
 * However, AsyncTask is a STRICT PROJECT REQUIREMENT here, so we use it
 * and implement mitigations (WeakReference, null checks) to reduce risks.
 *
 * HOW AsyncTask WORKS (3 key methods):
 *   doInBackground()  → Runs on a BACKGROUND thread. Do all network/IO here.
 *                        You CANNOT touch UI from here (will crash).
 *   onPreExecute()    → Runs on MAIN thread BEFORE background work. Show loading UI.
 *   onPostExecute()   → Runs on MAIN thread AFTER background work. Update UI with results.
 *
 * Generic types: AsyncTask<Params, Progress, Result>
 *   Params  = String  → The search query passed into execute()
 *   Progress = Void   → We don't report incremental progress, so Void
 *   Result  = List<Book> → What doInBackground returns to onPostExecute
 */
@SuppressWarnings("deprecation") // Suppress the AsyncTask deprecation warning intentionally
public class BookApiTask extends AsyncTask<String, Void, List<Book>> {

    private static final String TAG = "BookApiTask";

    // Google Books API endpoint used by the app
    private static final String BASE_URL =
            "https://www.googleapis.com/books/v1/volumes?maxResults=20&q=";
    private static final int MAX_RETRIES = 2;
    private static final int RETRY_DELAY_MS = 2000;

    /**
     * Callback interface — lets the Fragment receive results without
     * BookApiTask needing a direct reference to it (reduces memory leaks).
     *
     * The Fragment implements this interface and passes itself as a listener.
     */
    public interface BookApiCallback {
        /**
         * Called on the main thread when books are successfully fetched.
         * @param books  The parsed list of Book objects
         */
        void onBooksLoaded(List<Book> books);

        /**
         * Called on the main thread when an error occurs during fetching.
         * @param errorMessage  A human-readable description of the error
         */
        void onError(String errorMessage);
    }

    // We store the callback using a reference — in production you'd use
    // WeakReference<BookApiCallback> to avoid memory leaks, but for clarity
    // in this academic project we keep it direct and manage it carefully.
    private final BookApiCallback callback;

    // Stores any error that occurred in doInBackground so we can read it
    // in onPostExecute (which runs on the main thread where we CAN call callback)
    private String errorMessage = null;

    /**
     * Constructor — receives the callback that will be notified of results.
     * @param callback  The implementing Fragment or Activity
     */
    public BookApiTask(BookApiCallback callback) {
        this.callback = callback;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // STEP 1: Runs on MAIN thread before background work begins
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    protected void onPreExecute() {
        super.onPreExecute();
        // The ProgressBar is shown/hidden by the Fragment itself when it calls
        // execute() — we could also trigger it here, but it's cleaner to let
        // the Fragment control its own UI state.
        Log.d(TAG, "API fetch starting...");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // STEP 2: Runs on BACKGROUND thread — ALL network work happens here
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    protected List<Book> doInBackground(String... params) {
        // params[0] is the search query passed via execute("android programming")
        String query = params[0];

        HttpURLConnection connection = null;
        StringBuilder jsonResponse = new StringBuilder();

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                String urlString = buildRequestUrl(query);
                URL url = new URL(urlString);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent", "BookShelf-Android/1.0");
                connection.connect();

                int responseCode = connection.getResponseCode();
                Log.d(TAG, "HTTP Response Code: " + responseCode + " (attempt " + (attempt + 1) + ")");

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream()));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        jsonResponse.append(line);
                    }
                    reader.close();
                    return parseJson(jsonResponse.toString());
                }

                if (shouldRetry(responseCode) && attempt < MAX_RETRIES) {
                    Log.w(TAG, "Transient HTTP " + responseCode + ". Retrying in "
                            + (RETRY_DELAY_MS * (attempt + 1)) + "ms...");
                    Thread.sleep(RETRY_DELAY_MS * (attempt + 1));
                    continue;
                }

                errorMessage = mapHttpError(responseCode);
                return null;
            } catch (Exception e) {
                Log.e(TAG, "Network error: " + e.getMessage());
                errorMessage = "Network error: " + e.getMessage();
                return null;
            } finally {
                if (connection != null) {
                    connection.disconnect();
                    connection = null;
                }
            }
        }

        return null;
    }

    private String buildRequestUrl(String query) throws Exception {
        StringBuilder url = new StringBuilder(BASE_URL);
        url.append(URLEncoder.encode(query, "UTF-8"));

        String apiKey = BuildConfig.GOOGLE_BOOKS_API_KEY;
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            url.append("&key=").append(URLEncoder.encode(apiKey.trim(), "UTF-8"));
        }

        return url.toString();
    }

    private String mapHttpError(int responseCode) {
        if (responseCode == 429) {
            if (BuildConfig.GOOGLE_BOOKS_API_KEY == null
                    || BuildConfig.GOOGLE_BOOKS_API_KEY.trim().isEmpty()) {
                return "Google Books rate limit reached. Add GOOGLE_BOOKS_API_KEY to local.properties, rebuild, and try again.";
            }
            return "Google Books rate limit reached. Wait a minute, then pull down to refresh.";
        }
        if (responseCode == 503) {
            return "Google Books service is temporarily unavailable (503). Please retry in a moment.";
        }
        if (responseCode == 403) {
            return "Google Books API request forbidden (403). Check API key restrictions and ensure Books API is enabled.";
        }
        return "Server returned error code: " + responseCode;
    }

    private boolean shouldRetry(int responseCode) {
        return responseCode == 429
                || responseCode == 500
                || responseCode == 502
                || responseCode == 503
                || responseCode == 504;
    }

    /**
     * Parses the raw JSON string from the Google Books API into a List<Book>.
     *
     * Google Books API response structure:
     * {
     *   "items": [
     *     {
     *       "id": "abc123",
     *       "volumeInfo": {
     *         "title": "Clean Code",
     *         "authors": ["Robert C. Martin"],
     *         "publisher": "Prentice Hall",
     *         "publishedDate": "2008-08-01",
     *         "description": "...",
     *         "pageCount": 431,
     *         "averageRating": 4.5,
     *         "ratingsCount": 200,
     *         "language": "en",
     *         "imageLinks": { "thumbnail": "http://..." },
     *         "previewLink": "http://..."
     *       }
     *     },
     *     ...
     *   ]
     * }
     */
    private List<Book> parseJson(String jsonString) {
        List<Book> books = new ArrayList<>();

        try {
            JSONObject root = new JSONObject(jsonString);

            // "items" array may not exist if search returns 0 results
            if (!root.has("items")) {
                errorMessage = "No books found for this search.";
                return books; // Return empty list, not null
            }

            JSONArray items = root.getJSONArray("items");

            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);

                // Each book has a top-level "id" and a nested "volumeInfo" object
                String id = item.optString("id", "");
                JSONObject volumeInfo = item.optJSONObject("volumeInfo");

                if (volumeInfo == null) continue; // Skip malformed entries

                // --- Extract fields with safe fallbacks using optString/optInt ---
                String title = volumeInfo.optString("title", "Unknown Title");

                // Authors come as a JSON array: ["Author One", "Author Two"]
                String authors = "Unknown Author";
                if (volumeInfo.has("authors")) {
                    JSONArray authorsArray = volumeInfo.getJSONArray("authors");
                    StringBuilder sb = new StringBuilder();
                    for (int j = 0; j < authorsArray.length(); j++) {
                        if (j > 0) sb.append(", ");
                        sb.append(authorsArray.getString(j));
                    }
                    authors = sb.toString();
                }

                String publisher    = volumeInfo.optString("publisher", "");
                String publishedDate= volumeInfo.optString("publishedDate", "");
                String description  = volumeInfo.optString("description", "");
                int    pageCount    = volumeInfo.optInt("pageCount", 0);
                double avgRating    = volumeInfo.optDouble("averageRating", 0.0);
                int    ratingsCount = volumeInfo.optInt("ratingsCount", 0);
                String language     = volumeInfo.optString("language", "");
                String previewLink  = volumeInfo.optString("previewLink", "");

                // Thumbnail URL is nested inside "imageLinks"
                String thumbnailUrl = "";
                JSONObject imageLinks = volumeInfo.optJSONObject("imageLinks");
                if (imageLinks != null) {
                    thumbnailUrl = imageLinks.optString("thumbnail", "");
                    // Google Books sometimes returns http:// URLs — force https
                    thumbnailUrl = thumbnailUrl.replace("http://", "https://");
                }

                // Create the Book object and add to list
                books.add(new Book(id, title, authors, publisher, publishedDate,
                        description, pageCount, thumbnailUrl, avgRating,
                        ratingsCount, language, previewLink));
            }

            Log.d(TAG, "Parsed " + books.size() + " books successfully.");

        } catch (Exception e) {
            Log.e(TAG, "JSON parsing error: " + e.getMessage());
            errorMessage = "Failed to parse response: " + e.getMessage();
            return null;
        }

        return books;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // STEP 3: Runs on MAIN thread after doInBackground completes
    // result = whatever doInBackground() returned (null if error occurred)
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    protected void onPostExecute(List<Book> result) {
        super.onPostExecute(result);

        // Defensive null check — if the callback was garbage collected or cleared
        if (callback == null) return;

        if (result == null || errorMessage != null) {
            // Something went wrong — notify the Fragment with the error message
            String msg = errorMessage != null ? errorMessage : "Unknown error occurred.";
            callback.onError(msg);
        } else if (result.isEmpty()) {
            // API returned OK but no results for the query
            callback.onError("No books found. Try a different search term.");
        } else {
            // Success! Pass the list to the Fragment
            callback.onBooksLoaded(result);
        }
    }
}
