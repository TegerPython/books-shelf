package com.example.bookshelf.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.bookshelf.R;
import com.example.bookshelf.models.Book;

import java.util.ArrayList;
import java.util.List;

/**
 * BookAdapter.java — RecyclerView Adapter
 *
 * An Adapter bridges data (List<Book>) with the RecyclerView's view system.
 *
 * HOW RecyclerView WORKS:
 *   RecyclerView never creates more Views than fit on screen.
 *   When a card scrolls off-screen, its View is "recycled" (reused) for the
 *   next card scrolling into view. The Adapter's onBindViewHolder() updates
 *   the recycled View with new data.
 *
 *   This is far more efficient than ListView's approach of potentially
 *   holding ALL item views in memory.
 *
 * IMPLEMENTS Filterable:
 *   The Filterable interface lets SearchView filter the list in real time.
 *   We maintain TWO lists:
 *     - bookListFull   : the original unfiltered list (never modified)
 *     - bookListFilter : the currently displayed (possibly filtered) list
 */
public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder>
        implements Filterable {

    // ─── Data ───────────────────────────────────────────────────────────────
    private List<Book> bookListFull;    // Master copy — never filtered
    private List<Book> bookListFilter;  // Working copy — shown in RecyclerView
    private final Context context;

    // ─── Click listener interface ────────────────────────────────────────────
    /**
     * Callback interface for item clicks.
     * The Fragment implements this to receive the clicked Book object.
     * Using an interface keeps the Adapter decoupled from the Fragment.
     */
    public interface OnBookClickListener {
        void onBookClick(Book book, int position);
    }

    private final OnBookClickListener clickListener;

    // ─── Constructor ─────────────────────────────────────────────────────────
    public BookAdapter(Context context, List<Book> books,
                       OnBookClickListener clickListener) {
        this.context = context;
        this.bookListFull   = new ArrayList<>(books); // defensive copy
        this.bookListFilter = new ArrayList<>(books);
        this.clickListener  = clickListener;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // STEP 1: Called once per visible item to INFLATE the layout XML into a View
    // ─────────────────────────────────────────────────────────────────────────
    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate item_book.xml into a View object
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_book, parent, false);
        return new BookViewHolder(view);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // STEP 2: Called every time an item needs to display data.
    //         This runs for each recycled card — keep it FAST, no heavy work here!
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public void onBindViewHolder(@NonNull BookViewHolder holder, int position) {
        Book book = bookListFilter.get(position);

        // Bind text data
        holder.tvTitle.setText(book.getTitle());
        holder.tvAuthor.setText(book.getAuthors());
        holder.tvPublishedDate.setText(book.getPublishedDate());

        // Show rating or hide the view if no rating available
        if (book.getAverageRating() > 0) {
            holder.tvRating.setVisibility(View.VISIBLE);
            holder.tvRating.setText(String.format("★ %.1f", book.getAverageRating()));
        } else {
            holder.tvRating.setVisibility(View.GONE);
        }

        // Load book cover image using Glide
        // Glide handles: network fetching, caching, recycling, placeholder display
        if (book.getThumbnailUrl() != null && !book.getThumbnailUrl().isEmpty()) {
            Glide.with(context)
                    .load(book.getThumbnailUrl())
                    // Fade-in transition for smooth image loading
                    .transition(DrawableTransitionOptions.withCrossFade())
                    // Shown while image loads from network
                    .placeholder(R.drawable.ic_book_placeholder)
                    // Shown if the URL fails to load
                    .error(R.drawable.ic_book_placeholder)
                    .into(holder.ivCover);
        } else {
            // No URL provided — show placeholder directly
            holder.ivCover.setImageResource(R.drawable.ic_book_placeholder);
        }

        // Attach click listener — passes the Book and position to the Fragment
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onBookClick(book, holder.getAdapterPosition());
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Returns how many items the RecyclerView should show
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public int getItemCount() {
        return bookListFilter.size();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PUBLIC API — Methods called from the Fragment
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Replaces the entire dataset (called on pull-to-refresh or new search).
     * notifyDataSetChanged() tells the RecyclerView to redraw all visible items.
     */
    public void updateBooks(List<Book> newBooks) {
        this.bookListFull   = new ArrayList<>(newBooks);
        this.bookListFilter = new ArrayList<>(newBooks);
        notifyDataSetChanged();
    }

    /**
     * Returns the book at a given position in the FILTERED list.
     * Used to get the "first item" default for Tab 2.
     */
    public Book getBook(int position) {
        if (position >= 0 && position < bookListFilter.size()) {
            return bookListFilter.get(position);
        }
        return null;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FILTERABLE IMPLEMENTATION — powers the SearchView
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Returns a Filter that SearchView will call as the user types.
     * Android calls performFiltering() on a background thread, then
     * publishResults() on the main thread.
     */
    @Override
    public Filter getFilter() {
        return bookFilter;
    }

    private final Filter bookFilter = new Filter() {

        /**
         * Runs on a BACKGROUND thread — do the actual filtering work here.
         * Compares the query against each book's title and author fields.
         */
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<Book> filteredList = new ArrayList<>();

            if (constraint == null || constraint.length() == 0) {
                // No query — show all books
                filteredList.addAll(bookListFull);
            } else {
                // Convert query to lowercase for case-insensitive matching
                String filterPattern = constraint.toString().toLowerCase().trim();

                for (Book book : bookListFull) {
                    // Match against title OR authors
                    boolean titleMatch  = book.getTitle().toLowerCase().contains(filterPattern);
                    boolean authorMatch = book.getAuthors().toLowerCase().contains(filterPattern);

                    if (titleMatch || authorMatch) {
                        filteredList.add(book);
                    }
                }
            }

            FilterResults results = new FilterResults();
            results.values = filteredList;
            return results;
        }

        /**
         * Runs on the MAIN thread — update the displayed list and notify RecyclerView.
         */
        @Override
        @SuppressWarnings("unchecked")
        protected void publishResults(CharSequence constraint, FilterResults results) {
            bookListFilter.clear();
            bookListFilter.addAll((List<Book>) results.values);
            notifyDataSetChanged();
        }
    };

    // ─────────────────────────────────────────────────────────────────────────
    // ViewHolder — Caches view references to avoid repeated findViewById() calls
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * ViewHolder pattern: each card's child views are found ONCE and stored here.
     * Without ViewHolder, RecyclerView would call findViewById() on every bind,
     * which traverses the full view tree — very slow at 60fps scrolling.
     */
    static class BookViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCover;
        TextView  tvTitle;
        TextView  tvAuthor;
        TextView  tvPublishedDate;
        TextView  tvRating;

        BookViewHolder(@NonNull View itemView) {
            super(itemView);
            // Find each child view by its XML ID — done ONCE per ViewHolder
            ivCover        = itemView.findViewById(R.id.iv_book_cover);
            tvTitle        = itemView.findViewById(R.id.tv_book_title);
            tvAuthor       = itemView.findViewById(R.id.tv_book_author);
            tvPublishedDate= itemView.findViewById(R.id.tv_published_date);
            tvRating       = itemView.findViewById(R.id.tv_rating);
        }
    }
}
