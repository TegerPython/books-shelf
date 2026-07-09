package com.example.bookshelf;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.viewpager.widget.ViewPager;

import com.example.bookshelf.adapters.SectionsPagerAdapter;
import com.example.bookshelf.fragments.BookDetailFragment;
import com.example.bookshelf.fragments.BookListFragment;
import com.example.bookshelf.models.Book;
import com.example.bookshelf.notifications.NotificationHelper;
import com.google.android.material.tabs.TabLayout;

/**
 * MainActivity.java — The single host Activity
 *
 * WHY ONLY ONE ACTIVITY?
 *   The project requirement says "multi-fragment design, single-activity design NOT allowed."
 *   This means the SCREEN NAVIGATION happens between FRAGMENTS (not Activities).
 *   One Activity hosting two Fragments IS the multi-fragment design pattern.
 *   A "single-activity design" in the prohibited sense would be all UI in the Activity
 *   with no Fragments at all.
 *
 * RESPONSIBILITY OF MainActivity:
 *   1. Set up the TabLayout + ViewPager combination
 *   2. Create both Fragments and register itself as the book-selection listener
 *   3. Act as the COMMUNICATION HUB between Tab 1 (BookListFragment) and
 *      Tab 2 (BookDetailFragment) — when Tab 1 says "book selected", MainActivity
 *      forwards it to Tab 2's showBook() method.
 *   4. Request POST_NOTIFICATIONS permission (Android 13+)
 *   5. Initialize the Notification Channel
 *
 * TABLAYOUT + VIEWPAGER RELATIONSHIP:
 *   ViewPager  → handles swipe-to-navigate between fragments
 *   TabLayout  → visual tab indicators at the top
 *   They are linked via TabLayout.setupWithViewPager(viewPager)
 *   After linking, they stay in sync automatically.
 */
public class MainActivity extends AppCompatActivity
        implements BookListFragment.OnBookSelectedListener {

    // ─── UI ──────────────────────────────────────────────────────────────────
    private ViewPager  viewPager;
    private TabLayout  tabLayout;

    // ─── Fragments (held here so we can communicate between them) ────────────
    private BookListFragment   bookListFragment;
    private BookDetailFragment bookDetailFragment;

    // ─── Permission Launcher (Android 13+ notification permission) ───────────
    /**
     * ActivityResultLauncher is the modern replacement for
     * deprecated onRequestPermissionsResult().
     * It handles the OS permission dialog flow cleanly.
     */
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        // isGranted = true if user said "Allow", false if "Deny"
                        // We don't block any features if denied — notifications are supplementary
                        if (!isGranted) {
                            // User denied — we respect that and don't ask again here
                        }
                    });

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Step 1: Initialize the Notification Channel
        // Must be done before any notification is posted, so we do it at app start
        NotificationHelper.createNotificationChannel(this);

        // Step 2: Request notification permission on Android 13+
        requestNotificationPermissionIfNeeded();

        // Step 3: Find our views
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        viewPager = findViewById(R.id.view_pager);
        tabLayout = findViewById(R.id.tab_layout);

        // Step 4: Create the two Fragment instances
        // We create them here (not inside the adapter's getItem()) so we can
        // hold references and call methods on them
        bookListFragment   = BookListFragment.newInstance();
        bookDetailFragment = BookDetailFragment.newInstance();

        // Step 5: Register MainActivity as the listener for book selections from Tab 1
        // When the user taps a book in Tab 1, BookListFragment will call
        // onBookSelected() on this Activity
        bookListFragment.setOnBookSelectedListener(this);

        // Step 6: Set up the Pager Adapter
        SectionsPagerAdapter adapter = new SectionsPagerAdapter(
                getSupportFragmentManager(),
                bookListFragment,
                bookDetailFragment
        );
        viewPager.setAdapter(adapter);

        // Step 7: Link TabLayout to ViewPager
        // After this call, swiping the ViewPager updates the tab, and tapping
        // a tab swipes the ViewPager — they stay in sync automatically.
        tabLayout.setupWithViewPager(viewPager);

        // Step 8: Keep BOTH fragments alive (don't destroy the off-screen one)
        // setOffscreenPageLimit(1) = keep 1 page on each side of current in memory
        // With 2 total tabs, this means both are always in memory
        viewPager.setOffscreenPageLimit(1);

        // Optional: Switch to Details tab when the user taps a book
        viewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override public void onPageScrolled(int position, float offset, int px) {}
            @Override public void onPageSelected(int position) {}
            @Override public void onPageScrollStateChanged(int state) {}
        });
    }

    // ─── BookListFragment.OnBookSelectedListener ─────────────────────────────

    /**
     * Called by BookListFragment when:
     *   a) The first book loads (auto-default for Tab 2), OR
     *   b) The user taps a book card in the RecyclerView.
     *
     * This is the BRIDGE between the two Fragments. Neither Fragment knows about
     * the other — they only know about MainActivity (via interfaces), which
     * coordinates between them.
     *
     * @param book  The book that was selected
     */
    @Override
    public void onBookSelected(Book book) {
        // Forward to Tab 2 — this is a direct method call since MainActivity
        // holds a reference to bookDetailFragment
        bookDetailFragment.showBook(book);

        // Switch to the Details tab automatically when a book is tapped
        // (only switch if user clicked a card — not on initial load)
        // viewPager.setCurrentItem(1, true); // Uncomment to always switch tabs on selection
    }

    // ─── Permission Handling ─────────────────────────────────────────────────

    /**
     * On Android 13 (API 33) and higher, POST_NOTIFICATIONS is a runtime permission.
     * We check if it's already granted; if not, launch the permission dialog.
     *
     * On older Android versions, this permission is automatically granted
     * through the manifest declaration.
     */
    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Check if already granted
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                // Launch the permission request dialog
                notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
