package com.example.bookshelf.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.bookshelf.R;
import com.example.bookshelf.models.Book;

/**
 * BookDetailFragment.java — Tab 2: Book Details
 *
 * Displays detailed information about the currently selected book.
 *
 * KEY REQUIREMENT: If no book has been selected yet (user hasn't tapped anything),
 * this Fragment MUST show the details of the FIRST book in the list.
 *
 * HOW DATA IS PASSED:
 *   MainActivity calls showBook(book) directly on this Fragment.
 *   This is safe because:
 *     a) Both Fragments are held in memory by FragmentPagerAdapter
 *     b) MainActivity holds references to both Fragment instances
 *
 *   Alternative approach: Shared ViewModel (more architecturally correct for
 *   production, but requires ViewModel dependency — not part of this project spec).
 *
 * WHY NOT USE Bundle ARGUMENTS?
 *   Bundles are excellent for passing data at Fragment CREATION time.
 *   But here, the book changes dynamically AFTER the fragment is already visible
 *   (user can tap different books while staying on Tab 2). So we use a direct
 *   method call instead of recreating the Fragment with new arguments.
 */
public class BookDetailFragment extends Fragment {

    // ─── UI Components ───────────────────────────────────────────────────────
    private ImageView ivCoverLarge;
    private TextView  tvTitle;
    private TextView  tvAuthors;
    private TextView  tvPublisher;
    private TextView  tvPublishedDate;
    private TextView  tvLanguage;
    private TextView  tvPageCount;
    private TextView  tvRatingsCount;
    private TextView  tvDescription;
    private RatingBar ratingBar;
    private Button    btnPreview;
    private View      layoutContent;    // Container holding all detail views
    private View      layoutEmpty;      // Shown before any data arrives

    // ─── State ───────────────────────────────────────────────────────────────
    // The currently displayed book (null = nothing shown yet)
    private Book currentBook = null;

    // ─── Factory Method ───────────────────────────────────────────────────────
    public static BookDetailFragment newInstance() {
        return new BookDetailFragment();
    }

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_book_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Wire up all views
        ivCoverLarge    = view.findViewById(R.id.iv_cover_large);
        tvTitle         = view.findViewById(R.id.tv_detail_title);
        tvAuthors       = view.findViewById(R.id.tv_detail_authors);
        tvPublisher     = view.findViewById(R.id.tv_detail_publisher);
        tvPublishedDate = view.findViewById(R.id.tv_detail_published_date);
        tvLanguage      = view.findViewById(R.id.tv_detail_language);
        tvPageCount     = view.findViewById(R.id.tv_detail_page_count);
        tvRatingsCount  = view.findViewById(R.id.tv_detail_ratings_count);
        tvDescription   = view.findViewById(R.id.tv_detail_description);
        ratingBar       = view.findViewById(R.id.rating_bar);
        btnPreview      = view.findViewById(R.id.btn_preview);
        layoutContent   = view.findViewById(R.id.layout_content);
        layoutEmpty     = view.findViewById(R.id.layout_empty);

        // If a book was already set before views were created (timing edge case),
        // display it now that we have the views ready.
        if (currentBook != null) {
            populateViews(currentBook);
        } else {
            // Show the empty state prompt
            layoutEmpty.setVisibility(View.VISIBLE);
            layoutContent.setVisibility(View.GONE);
        }

        setupMenu();
    }

    // ─── Public API (called by MainActivity) ──────────────────────────────────

    /**
     * The PRIMARY way to push a book into this Fragment.
     * Called by MainActivity whenever:
     *   a) Books first load (auto-selects the first book), OR
     *   b) User taps a book in Tab 1.
     *
     * This method is safe to call BEFORE the Fragment's view is created
     * (e.g., if called during the API response before the user swipes to Tab 2).
     * We store the book in currentBook and check it in onViewCreated().
     *
     * @param book  The Book object to display
     */
    public void showBook(Book book) {
        this.currentBook = book;

        // Only update views if they exist (Fragment might not be visible yet)
        if (isAdded() && getView() != null) {
            populateViews(book);
        }
        // If views aren't ready, populateViews() will be called in onViewCreated()
    }

    // ─── Private Display Methods ──────────────────────────────────────────────

    /**
     * Fills all the UI components with data from the given Book object.
     * Called whenever a new book needs to be displayed.
     *
     * @param book  The Book whose data to display
     */
    private void populateViews(Book book) {
        // Switch from empty state to content
        layoutEmpty.setVisibility(View.GONE);
        layoutContent.setVisibility(View.VISIBLE);

        // --- Text fields ---
        tvTitle.setText(book.getTitle());
        tvAuthors.setText("By " + book.getAuthors());
        tvPublisher.setText("Publisher: " + book.getPublisher());
        tvPublishedDate.setText("Published: " + book.getPublishedDate());
        tvLanguage.setText("Language: " + book.getLanguage());
        tvPageCount.setText("Pages: " + book.getPageCountDisplay());
        tvDescription.setText(book.getDescription());

        // --- Rating Bar ---
        // RatingBar uses float; our model stores double
        float rating = (float) book.getAverageRating();
        if (rating > 0) {
            ratingBar.setVisibility(View.VISIBLE);
            ratingBar.setRating(rating);
            tvRatingsCount.setVisibility(View.VISIBLE);
            tvRatingsCount.setText("(" + book.getRatingsCount() + " ratings)");
        } else {
            ratingBar.setVisibility(View.GONE);
            tvRatingsCount.setVisibility(View.GONE);
        }

        // --- Book Cover Image ---
        if (book.getThumbnailUrl() != null && !book.getThumbnailUrl().isEmpty()) {
            Glide.with(requireContext())
                    .load(book.getThumbnailUrl())
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.ic_book_placeholder)
                    .error(R.drawable.ic_book_placeholder)
                    .into(ivCoverLarge);
        } else {
            ivCoverLarge.setImageResource(R.drawable.ic_book_placeholder);
        }

        // --- Preview Button ---
        // Opens the book's Google Books preview page in the browser
        if (book.getPreviewLink() != null && !book.getPreviewLink().isEmpty()) {
            btnPreview.setVisibility(View.VISIBLE);
            btnPreview.setOnClickListener(v -> openPreviewLink(book.getPreviewLink()));
        } else {
            btnPreview.setVisibility(View.GONE);
        }
    }

    /**
     * Opens a URL in the device's default browser using an Intent.
     * An Intent is Android's way of requesting an action from another app component.
     * ACTION_VIEW with a URI causes the browser to open the URL.
     */
    private void openPreviewLink(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    "No browser app found to open this link.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ─── Options Menu ─────────────────────────────────────────────────────────

    /**
     * Adds a Context/Options Menu to Tab 2.
     * This gives Tab 2 its own menu separate from Tab 1's SearchView menu.
     */
    private void setupMenu() {
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
                inflater.inflate(R.menu.menu_book_detail, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();

                if (id == R.id.action_share) {
                    shareCurrentBook();
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    /**
     * Shares the current book's title and preview link via Android's share sheet.
     * This opens a chooser (Gmail, WhatsApp, etc.) for the user to pick from.
     */
    private void shareCurrentBook() {
        if (currentBook == null) {
            Toast.makeText(requireContext(),
                    "No book to share yet.", Toast.LENGTH_SHORT).show();
            return;
        }

        // ACTION_SEND = share text with another app
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");

        String shareText = "📚 Check out this book!\n\n"
                + currentBook.getTitle() + "\n"
                + "By " + currentBook.getAuthors() + "\n\n"
                + (currentBook.getPreviewLink() != null ? currentBook.getPreviewLink() : "");

        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Book Recommendation: " + currentBook.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);

        // createChooser adds "Share via..." header and prevents the OS
        // from defaulting to the last used app
        startActivity(Intent.createChooser(shareIntent, "Share Book via..."));
    }
}
