package com.example.bookshelf.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.bookshelf.R;
import com.example.bookshelf.adapters.BookAdapter;
import com.example.bookshelf.api.BookApiTask;
import com.example.bookshelf.models.Book;
import com.example.bookshelf.notifications.NotificationHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * BookListFragment.java — Tab 1: Book List
 *
 * This Fragment is responsible for:
 *   1. Launching BookApiTask to fetch books from Google Books API
 *   2. Displaying books in a RecyclerView with our custom BookAdapter
 *   3. Showing a ProgressBar while data loads
 *   4. Handling item clicks (passes selected book to BookDetailFragment via MainActivity)
 *   5. Supporting Pull-to-Refresh (SwipeRefreshLayout) — Extra Credit
 *   6. Supporting SearchView filtering — Extra Credit
 *   7. Showing Options Menu with Search and Refresh options
 *
 * FRAGMENT LIFECYCLE CHEAT SHEET:
 *   onAttach()       → Fragment attached to Activity
 *   onCreate()       → Fragment created, NOT visible yet
 *   onCreateView()   → Layout inflated, return the root View
 *   onViewCreated()  → Views are ready, bind data and set listeners here
 *   onDestroyView()  → Fragment going off screen (View will be destroyed)
 *   onDetach()       → Fragment detached from Activity
 */
public class BookListFragment extends Fragment
        implements BookApiTask.BookApiCallback, BookAdapter.OnBookClickListener {

    // ─── UI Components ───────────────────────────────────────────────────────
    private RecyclerView         recyclerView;
    private ProgressBar          progressBar;
    private SwipeRefreshLayout   swipeRefreshLayout;
    private TextView             tvEmptyState;    // Shown when list is empty

    // ─── Data ────────────────────────────────────────────────────────────────
    private BookAdapter          adapter;
    private List<Book>           bookList = new ArrayList<>();

    // The default query loaded when the fragment first appears
    private static final String DEFAULT_QUERY = "android programming";

    // Track the currently running AsyncTask so we can cancel it if needed
    @SuppressWarnings("deprecation")
    private BookApiTask          currentTask;

    // ─── Communication with MainActivity ─────────────────────────────────────
    /**
     * Interface allowing this Fragment to notify MainActivity when a book
     * is selected, WITHOUT holding a direct reference to MainActivity.
     *
     * This is the recommended Fragment-to-Activity communication pattern.
     * Direct casting (((MainActivity) getActivity()).doSomething()) is fragile —
     * using an interface makes the Fragment reusable with any Activity.
     */
    public interface OnBookSelectedListener {
        void onBookSelected(Book book);
    }

    private OnBookSelectedListener bookSelectedListener;

    /**
     * Called by MainActivity to register itself as the listener.
     * MainActivity implements OnBookSelectedListener.
     */
    public void setOnBookSelectedListener(OnBookSelectedListener listener) {
        this.bookSelectedListener = listener;
    }

    // ─── Fragment Creation ────────────────────────────────────────────────────

    /**
     * newInstance() factory pattern — preferred way to create Fragments.
     * Using constructors with arguments can cause crashes on recreation
     * because Android calls the default no-arg constructor when restoring state.
     * Arguments should be passed via Bundle using setArguments().
     */
    public static BookListFragment newInstance() {
        return new BookListFragment();
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the fragment's layout XML and return the root View
        return inflater.inflate(R.layout.fragment_book_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Find all views by their XML IDs
        recyclerView       = view.findViewById(R.id.recycler_view);
        progressBar        = view.findViewById(R.id.progress_bar);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh);
        tvEmptyState       = view.findViewById(R.id.tv_empty_state);

        setupRecyclerView();
        setupSwipeRefresh();
        setupMenu();

        // Auto-load books when the Fragment first appears
        if (savedInstanceState == null) {
            // Only load on first creation — savedInstanceState is non-null on rotation
            fetchBooks(DEFAULT_QUERY);
        }
    }

    // ─── Setup Methods ────────────────────────────────────────────────────────

    /**
     * Configures the RecyclerView with a LayoutManager and Adapter.
     *
     * LinearLayoutManager = standard vertical scrolling list.
     * Other options: GridLayoutManager (grid), StaggeredGridLayoutManager (Pinterest-style)
     */
    private void setupRecyclerView() {
        // LinearLayoutManager handles the measurement and positioning of child views
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        recyclerView.setLayoutManager(layoutManager);

        // Initialize adapter with an empty list — data will arrive from AsyncTask
        adapter = new BookAdapter(requireContext(), bookList, this);
        recyclerView.setAdapter(adapter);

        // Performance optimization: tell RecyclerView all items are the same size
        // Prevents expensive layout recalculation on every scroll
        recyclerView.setHasFixedSize(true);
    }

    /**
     * Configures SwipeRefreshLayout for pull-to-refresh behavior.
     * When the user swipes down past the top of the list, this triggers.
     */
    private void setupSwipeRefresh() {
        // Customize the spinner colors (accent color from our theme)
        swipeRefreshLayout.setColorSchemeResources(
                R.color.colorPrimary,
                R.color.colorAccent,
                R.color.teal_200
        );

        // OnRefreshListener fires when the user swipes down
        swipeRefreshLayout.setOnRefreshListener(() -> {
            // Re-fetch the default query (a real app might remember the last query)
            fetchBooks(DEFAULT_QUERY);
        });
    }

    /**
     * Sets up the Options Menu using the modern MenuProvider API.
     * The Options Menu contains: SearchView (filter) + Refresh + About
     */
    private void setupMenu() {
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_book_list, menu);

                // Wire up the SearchView to our adapter's filter
                MenuItem searchItem = menu.findItem(R.id.action_search);
                SearchView searchView = (SearchView) searchItem.getActionView();

                if (searchView != null) {
                    searchView.setQueryHint("Search books or authors...");

                    searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                        @Override
                        public boolean onQueryTextSubmit(String query) {
                            // User pressed "Search" on keyboard — apply filter
                            if (adapter != null) adapter.getFilter().filter(query);
                            searchView.clearFocus(); // Dismiss keyboard
                            return true;
                        }

                        @Override
                        public boolean onQueryTextChange(String newText) {
                            // Filter in real-time as user types each character
                            if (adapter != null) adapter.getFilter().filter(newText);
                            return true;
                        }
                    });

                    // When SearchView is closed (X button), restore full list
                    searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
                        @Override
                        public boolean onMenuItemActionExpand(MenuItem item) {
                            return true; // Allow expanding
                        }

                        @Override
                        public boolean onMenuItemActionCollapse(MenuItem item) {
                            // Reset filter when search is dismissed
                            if (adapter != null) adapter.getFilter().filter("");
                            return true;
                        }
                    });
                }
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();

                if (id == R.id.action_refresh) {
                    // Manual refresh from menu
                    fetchBooks(DEFAULT_QUERY);
                    return true;

                } else if (id == R.id.action_about) {
                    // Show a simple info toast about the app
                    Toast.makeText(requireContext(),
                            "BookShelf — Powered by Google Books API\n" +
                            "Built with AsyncTask + RecyclerView + TabLayout",
                            Toast.LENGTH_LONG).show();
                    return true;
                }

                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    // ─── API Fetching ─────────────────────────────────────────────────────────

    /**
     * Launches the AsyncTask to fetch books from Google Books API.
     *
     * This method:
     *   1. Cancels any currently running task (avoid duplicate requests)
     *   2. Shows the ProgressBar
     *   3. Creates and executes a new BookApiTask
     *
     * @param query  The search term to send to the Google Books API
     */
    @SuppressWarnings("deprecation")
    public void fetchBooks(String query) {
        // Cancel any in-progress task before starting a new one
        // This prevents two tasks running simultaneously (race condition)
        if (currentTask != null &&
                currentTask.getStatus() != BookApiTask.Status.FINISHED) {
            currentTask.cancel(true); // true = interrupt if running
        }

        // Show loading state
        showLoading(true);
        tvEmptyState.setVisibility(View.GONE);

        // Create and launch the AsyncTask
        // execute() transitions: PENDING → RUNNING → FINISHED
        currentTask = new BookApiTask(this); // 'this' implements BookApiCallback
        currentTask.execute(query);
    }

    // ─── BookApiTask.BookApiCallback ──────────────────────────────────────────

    /**
     * Called by AsyncTask's onPostExecute() when books load successfully.
     * Runs on the MAIN thread — safe to update UI here.
     */
    @Override
    public void onBooksLoaded(List<Book> books) {
        // Stop all loading indicators
        showLoading(false);

        if (books.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            tvEmptyState.setText("No books found. Try a different search.");
            return;
        }

        tvEmptyState.setVisibility(View.GONE);

        // Update the adapter with fresh data
        adapter.updateBooks(books);

        // Trigger success notification
        // requireActivity() gives us the Activity context for notification system
        NotificationHelper.showSuccessNotification(requireActivity(), books.size());

        // IMPORTANT: Automatically show the FIRST book in Tab 2.
        // Per project requirement: "If no item has been selected yet, Tab 2 MUST
        // default to displaying the details of the very first item."
        Book firstBook = books.get(0);
        notifyBookSelected(firstBook);
    }

    /**
     * Called by AsyncTask's onPostExecute() when an error occurs.
     * Runs on the MAIN thread — safe to update UI here.
     */
    @Override
    public void onError(String errorMessage) {
        showLoading(false);
        tvEmptyState.setVisibility(View.VISIBLE);
        tvEmptyState.setText("⚠️ " + errorMessage);

        Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show();

        // Trigger error notification
        NotificationHelper.showErrorNotification(requireActivity(), errorMessage);
    }

    // ─── BookAdapter.OnBookClickListener ──────────────────────────────────────

    /**
     * Called when the user taps a book card in the RecyclerView.
     * We tell MainActivity, which then forwards it to BookDetailFragment.
     */
    @Override
    public void onBookClick(Book book, int position) {
        notifyBookSelected(book);

        // Optional: Switch to the Details tab automatically when a book is tapped
        // This improves UX — user doesn't have to manually swipe to Tab 2
        if (getActivity() instanceof OnBookSelectedListener) {
            // MainActivity also handles auto-tab-switching
        }

        Toast.makeText(requireContext(),
                "Showing details for: " + book.getTitle(),
                Toast.LENGTH_SHORT).show();
    }

    // ─── Helper Methods ───────────────────────────────────────────────────────

    /**
     * Notifies MainActivity (via the interface) that a book was selected.
     * MainActivity then calls BookDetailFragment.showBook(book).
     */
    private void notifyBookSelected(Book book) {
        if (bookSelectedListener != null) {
            bookSelectedListener.onBookSelected(book);
        }
    }

    /**
     * Toggles the loading state:
     *   - Shows ProgressBar and hides RecyclerView while loading
     *   - Hides ProgressBar and shows RecyclerView when done
     * Also handles the SwipeRefreshLayout spinner.
     *
     * @param isLoading  true while fetching, false when done
     */
    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isLoading ? View.GONE : View.VISIBLE);

        // Stop the SwipeRefreshLayout spinner (it has its own loading indicator)
        if (!isLoading && swipeRefreshLayout.isRefreshing()) {
            swipeRefreshLayout.setRefreshing(false);
        }
    }

    /**
     * Allows external classes (MainActivity, tests) to get the current book list.
     * Used to retrieve the "first book" for initial Tab 2 display.
     */
    public List<Book> getCurrentBooks() {
        return bookList;
    }
}
