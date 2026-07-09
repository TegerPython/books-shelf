package com.example.bookshelf.adapters;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.example.bookshelf.fragments.BookDetailFragment;
import com.example.bookshelf.fragments.BookListFragment;

/**
 * SectionsPagerAdapter.java — FragmentPagerAdapter for ViewPager
 *
 * The ViewPager needs to know WHICH Fragment to display for WHICH tab position.
 * This adapter acts as that mapping: position 0 → BookListFragment,
 *                                    position 1 → BookDetailFragment.
 *
 * WHY FragmentPagerAdapter vs FragmentStatePagerAdapter?
 *   - FragmentPagerAdapter keeps ALL Fragment instances in memory. Good for
 *     small, fixed numbers of tabs (like our 2 tabs).
 *   - FragmentStatePagerAdapter destroys off-screen fragments to save memory.
 *     Use this for many tabs (e.g., 20+ pages in a book reader).
 *
 * Since we only have 2 tabs and need them to share data (selected book),
 * FragmentPagerAdapter is the right choice — both fragments stay alive.
 *
 * BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT:
 *   The constructor flag controls lifecycle calls. With this flag, only the
 *   currently visible Fragment receives onResume(). Previously, ALL fragments
 *   received onResume() at startup, which could cause issues.
 */
@SuppressWarnings("deprecation") // FragmentPagerAdapter is deprecated but required for ViewPager v1
public class SectionsPagerAdapter extends FragmentPagerAdapter {

    // Tab title labels displayed in the TabLayout
    private static final String[] TAB_TITLES = new String[]{
            "📚 Books",      // Tab 0 — Book list
            "📖 Details"     // Tab 1 — Book details
    };

    // Hold references to both Fragments so MainActivity can communicate
    // between them (e.g., pass the selected book from Tab 1 to Tab 2).
    private final BookListFragment   bookListFragment;
    private final BookDetailFragment bookDetailFragment;

    /**
     * Constructor — receives the pre-created Fragment instances.
     *
     * We pre-create both fragments (rather than creating them inside getItem())
     * so we can hold references and call methods on them from MainActivity.
     *
     * @param fm                The FragmentManager from the host Activity
     * @param bookListFragment  Our Tab 1 Fragment
     * @param bookDetailFragment Our Tab 2 Fragment
     */
    public SectionsPagerAdapter(@NonNull FragmentManager fm,
                                BookListFragment bookListFragment,
                                BookDetailFragment bookDetailFragment) {
        // BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT is the correct modern behavior
        super(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
        this.bookListFragment   = bookListFragment;
        this.bookDetailFragment = bookDetailFragment;
    }

    /**
     * Returns the Fragment for a given tab position.
     * Called by ViewPager when it needs to display a tab.
     */
    @NonNull
    @Override
    public Fragment getItem(int position) {
        // Simple switch — position 0 = list, position 1 = detail
        switch (position) {
            case 0: return bookListFragment;
            case 1: return bookDetailFragment;
            default: throw new IllegalArgumentException("Unexpected tab position: " + position);
        }
    }

    /**
     * Returns total number of tabs.
     * ViewPager calls this to know how many pages to create.
     */
    @Override
    public int getCount() {
        return TAB_TITLES.length; // 2
    }

    /**
     * Returns the title for each tab.
     * TabLayout calls this to populate the tab label text.
     *
     * @param position  Tab index
     * @return Title string (or null to use default numbering)
     */
    @Nullable
    @Override
    public CharSequence getPageTitle(int position) {
        return TAB_TITLES[position];
    }
}
