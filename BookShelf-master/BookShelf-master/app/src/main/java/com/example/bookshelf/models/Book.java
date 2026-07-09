package com.example.bookshelf.models;

import java.io.Serializable;
import java.util.List;

/**
 * Book.java — Plain Old Java Object (POJO) / Model class
 *
 * Represents a single book returned from the Google Books API.
 * Implements Serializable so we can pass the entire Book object
 * between Fragments using Bundle.putSerializable() without needing
 * to break it into individual primitives.
 *
 * Why Serializable over Parcelable?
 *   Parcelable is faster at runtime but requires boilerplate code.
 *   Serializable is simpler and perfectly adequate for academic projects
 *   where we're passing small objects between Fragments.
 */
public class Book implements Serializable {

    // Unique identifier from the Google Books API (e.g., "zyTCAlFPjgYC")
    private String id;

    // Title of the book
    private String title;

    // Comma-separated list of authors (may be null if API doesn't provide it)
    private String authors;

    // Publisher name (may be null)
    private String publisher;

    // Publication date string (e.g., "2023-05-15" or just "2023")
    private String publishedDate;

    // Short description/synopsis from the API
    private String description;

    // Number of pages
    private int pageCount;

    // URL to the thumbnail image of the book cover
    private String thumbnailUrl;

    // Average rating (0.0 – 5.0)
    private double averageRating;

    // Number of ratings submitted
    private int ratingsCount;

    // Language code (e.g., "en", "fr")
    private String language;

    // URL to preview the book on Google Books
    private String previewLink;

    // --- Constructor ---

    /**
     * Full constructor used by the API parser to create Book objects
     * from raw JSON data.
     */
    public Book(String id, String title, String authors, String publisher,
                String publishedDate, String description, int pageCount,
                String thumbnailUrl, double averageRating, int ratingsCount,
                String language, String previewLink) {
        this.id = id;
        this.title = title;
        this.authors = authors;
        this.publisher = publisher;
        this.publishedDate = publishedDate;
        this.description = description;
        this.pageCount = pageCount;
        this.thumbnailUrl = thumbnailUrl;
        this.averageRating = averageRating;
        this.ratingsCount = ratingsCount;
        this.language = language;
        this.previewLink = previewLink;
    }

    // --- Getters ---
    // Only getters are provided (no setters) to keep this model immutable
    // after creation, which is a good practice to prevent accidental mutation.

    public String getId()           { return id; }
    public String getTitle()        { return title != null ? title : "Unknown Title"; }
    public String getAuthors()      { return authors != null ? authors : "Unknown Author"; }
    public String getPublisher()    { return publisher != null ? publisher : "Unknown Publisher"; }
    public String getPublishedDate(){ return publishedDate != null ? publishedDate : "N/A"; }
    public String getDescription()  { return description != null && !description.isEmpty()
                                            ? description : "No description available."; }
    public int    getPageCount()    { return pageCount; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public double getAverageRating(){ return averageRating; }
    public int    getRatingsCount() { return ratingsCount; }
    public String getLanguage()     { return language != null ? language.toUpperCase() : "N/A"; }
    public String getPreviewLink()  { return previewLink; }

    /**
     * Convenience method to get a display-friendly page count.
     * Returns "N/A" instead of "0 pages" when the API omits page count.
     */
    public String getPageCountDisplay() {
        return pageCount > 0 ? pageCount + " pages" : "N/A";
    }

    /**
     * toString() is useful for debugging in Logcat.
     */
    @Override
    public String toString() {
        return "Book{title='" + title + "', authors='" + authors + "'}";
    }
}
