package com.example.booktracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookshelfActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "BookTrackerPrefs";
    private static final String KEY_INITIALIZED = "is_initialized";
    private static final String KEY_CURRENT_READS = "current_reads";
    private static final String KEY_FINISHED = "finished_reads";
    private static final String KEY_TBR = "tbr_reads";

    private TabLayout tabLayout;
    private RecyclerView booksRecyclerView;
    private BookAdapter bookAdapter;
    private WoodenBookcaseItemDecoration bookcaseItemDecoration;

    private List<Book> currentReadsList;
    private List<Book> finishedList;
    private List<Book> tbrList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_bookshelf);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.bookshelf_main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        loadBooksFromStorage();

        tabLayout = findViewById(R.id.tabLayout);
        booksRecyclerView = findViewById(R.id.booksRecyclerView);

        bookcaseItemDecoration = new WoodenBookcaseItemDecoration(this);
        booksRecyclerView.addItemDecoration(bookcaseItemDecoration);

        bookAdapter = new BookAdapter();
        bookAdapter.setOnBookClickListener((book, position) -> showAddOrEditBookDialog(book));
        booksRecyclerView.setAdapter(bookAdapter);

        // Default tab: Current Reads (index 0) - vertical list
        showTabContent(0);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                showTabContent(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBooksFromStorage();
        if (tabLayout != null) {
            showTabContent(tabLayout.getSelectedTabPosition());
        }
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
        if (bottomNavigationView != null) {
            bottomNavigationView.setSelectedItemId(R.id.navigation_bookshelf);
        }
        if (getIntent().getBooleanExtra("OPEN_ADD_DIALOG", false)) {
            getIntent().removeExtra("OPEN_ADD_DIALOG");
            showAddOrEditBookDialog(null);
        }
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
        bottomNavigationView.setSelectedItemId(R.id.navigation_bookshelf);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_add_book) {
                showAddOrEditBookDialog(null);
                return true;
            } else if (id == R.id.navigation_search) {
                startActivity(new Intent(this, SearchActivity.class));
                return true;
            } else if (id == R.id.navigation_stats) {
                startActivity(new Intent(this, StatsActivity.class));
                return true;
            } else if (id == R.id.navigation_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            return true;
        });
    }

    private void showAddOrEditBookDialog(Book bookToEdit) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_book, null);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        TextView dialogTitleTextView = dialogView.findViewById(R.id.dialogTitleTextView);
        TextInputLayout titleInputLayout = dialogView.findViewById(R.id.titleInputLayout);
        TextInputEditText titleEditText = dialogView.findViewById(R.id.titleEditText);
        TextInputEditText authorEditText = dialogView.findViewById(R.id.authorEditText);
        ChipGroup chipGroupShelf = dialogView.findViewById(R.id.chipGroupShelf);

        LinearLayout layoutProgress = dialogView.findViewById(R.id.layoutProgress);
        TextInputEditText currentPageEditText = dialogView.findViewById(R.id.currentPageEditText);
        TextInputEditText totalPagesEditText = dialogView.findViewById(R.id.totalPagesEditText);

        LinearLayout layoutRatingNotes = dialogView.findViewById(R.id.layoutRatingNotes);
        RatingBar ratingBar = dialogView.findViewById(R.id.ratingBar);
        TextInputEditText notesEditText = dialogView.findViewById(R.id.notesEditText);

        MaterialCardView colorPreviewCard = dialogView.findViewById(R.id.colorPreviewCard);
        Slider sliderHue = dialogView.findViewById(R.id.sliderHue);
        Slider sliderSat = dialogView.findViewById(R.id.sliderSat);
        Slider sliderVal = dialogView.findViewById(R.id.sliderVal);

        MaterialButton btnDeleteBook = dialogView.findViewById(R.id.btnDeleteBook);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancel);
        MaterialButton btnAddBook = dialogView.findViewById(R.id.btnAddBook);

        final boolean isEditMode = (bookToEdit != null);
        final float[] hsv = new float[3];

        if (isEditMode) {
            dialogTitleTextView.setText(R.string.dialog_edit_book_title);
            btnAddBook.setText(R.string.btn_save_changes);
            btnDeleteBook.setVisibility(View.VISIBLE);

            titleEditText.setText(bookToEdit.getTitle());
            authorEditText.setText(bookToEdit.getAuthor());

            if (finishedList.contains(bookToEdit)) {
                chipGroupShelf.check(R.id.chipFinished);
                layoutProgress.setVisibility(View.GONE);
                layoutRatingNotes.setVisibility(View.VISIBLE);
            } else if (tbrList.contains(bookToEdit)) {
                chipGroupShelf.check(R.id.chipTbr);
                layoutProgress.setVisibility(View.GONE);
                layoutRatingNotes.setVisibility(View.GONE);
            } else {
                chipGroupShelf.check(R.id.chipCurrentReads);
                layoutProgress.setVisibility(View.VISIBLE);
                layoutRatingNotes.setVisibility(View.GONE);
            }

            if (bookToEdit.getCurrentPage() > 0) {
                currentPageEditText.setText(String.valueOf(bookToEdit.getCurrentPage()));
            }
            if (bookToEdit.getTotalPages() > 0) {
                totalPagesEditText.setText(String.valueOf(bookToEdit.getTotalPages()));
            }

            if (bookToEdit.getRatingValue() > 0) {
                ratingBar.setRating(bookToEdit.getRatingValue());
            }
            if (bookToEdit.getNotes() != null && !bookToEdit.getNotes().isEmpty()) {
                notesEditText.setText(bookToEdit.getNotes());
            }

            Color.colorToHSV(bookToEdit.getCoverColor(), hsv);
        } else {
            dialogTitleTextView.setText(R.string.dialog_add_book_title);
            btnAddBook.setText(R.string.btn_add_to_shelf);
            btnDeleteBook.setVisibility(View.GONE);

            hsv[0] = 18.0f;
            hsv[1] = 0.75f;
            hsv[2] = 0.75f;
        }

        final int[] chosenColor = new int[]{Color.HSVToColor(hsv)};
        sliderHue.setValue(Math.min(360f, Math.max(0f, hsv[0])));
        sliderSat.setValue(Math.min(1f, Math.max(0f, hsv[1])));
        sliderVal.setValue(Math.min(1f, Math.max(0f, hsv[2])));
        colorPreviewCard.setCardBackgroundColor(chosenColor[0]);

        Slider.OnChangeListener colorChangeListener = (slider, value, fromUser) -> {
            hsv[0] = sliderHue.getValue();
            hsv[1] = sliderSat.getValue();
            hsv[2] = sliderVal.getValue();
            chosenColor[0] = Color.HSVToColor(hsv);
            colorPreviewCard.setCardBackgroundColor(chosenColor[0]);
        };

        sliderHue.addOnChangeListener(colorChangeListener);
        sliderSat.addOnChangeListener(colorChangeListener);
        sliderVal.addOnChangeListener(colorChangeListener);

        chipGroupShelf.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int checkedId = checkedIds.get(0);
            if (checkedId == R.id.chipCurrentReads) {
                layoutProgress.setVisibility(View.VISIBLE);
                layoutRatingNotes.setVisibility(View.GONE);
            } else if (checkedId == R.id.chipFinished) {
                layoutProgress.setVisibility(View.GONE);
                layoutRatingNotes.setVisibility(View.VISIBLE);
            } else if (checkedId == R.id.chipTbr) {
                layoutProgress.setVisibility(View.GONE);
                layoutRatingNotes.setVisibility(View.GONE);
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnDeleteBook.setOnClickListener(v -> {
            if (bookToEdit != null) {
                currentReadsList.remove(bookToEdit);
                finishedList.remove(bookToEdit);
                tbrList.remove(bookToEdit);
                saveBooksToStorage();
            }
            dialog.dismiss();
            showTabContent(tabLayout.getSelectedTabPosition());
        });

        btnAddBook.setOnClickListener(v -> {
            String title = titleEditText.getText() != null ? titleEditText.getText().toString().trim() : "";
            String author = authorEditText.getText() != null ? authorEditText.getText().toString().trim() : "";

            if (title.isEmpty()) {
                titleInputLayout.setError("Please enter a book title");
                return;
            }
            titleInputLayout.setError(null);

            if (author.isEmpty()) {
                author = "Unknown Author";
            }

            int checkedChipId = chipGroupShelf.getCheckedChipId();
            int targetTabIndex;

            String curPageStr = currentPageEditText.getText() != null ? currentPageEditText.getText().toString().trim() : "";
            String totPageStr = totalPagesEditText.getText() != null ? totalPagesEditText.getText().toString().trim() : "";
            int curPage = 0;
            int totPage = 0;
            try {
                if (!curPageStr.isEmpty()) curPage = Integer.parseInt(curPageStr);
                if (!totPageStr.isEmpty()) totPage = Integer.parseInt(totPageStr);
            } catch (Exception ignored) {}

            float ratingVal = ratingBar.getRating();
            String notes = notesEditText.getText() != null ? notesEditText.getText().toString().trim() : "";

            Book targetBook = isEditMode ? bookToEdit : new Book(title, author, "", "", chosenColor[0]);
            targetBook.setTitle(title);
            targetBook.setAuthor(author);
            targetBook.setCoverColor(chosenColor[0]);

            if (checkedChipId == R.id.chipFinished) {
                targetTabIndex = 1;
                String ratingStr = (ratingVal > 0) ? String.format(Locale.US, "%.1f ★", ratingVal) : "5.0 ★";
                targetBook.setStatusOrProgress("Completed");
                targetBook.setRating(ratingStr);
                targetBook.setRatingValue(ratingVal);
                targetBook.setNotes(notes);
            } else if (checkedChipId == R.id.chipTbr) {
                targetTabIndex = 2;
                targetBook.setStatusOrProgress("Want to read");
                targetBook.setRating("");
            } else { // Current Reads
                targetTabIndex = 0;
                String statusStr;
                if (curPage > 0 && totPage > 0) {
                    int pct = curPage * 100 / totPage;
                    statusStr = "Page " + curPage + " of " + totPage + " (" + pct + "%)";
                } else if (curPage > 0) {
                    statusStr = "Page " + curPage;
                } else {
                    statusStr = "Currently Reading";
                }
                targetBook.setStatusOrProgress(statusStr);
                targetBook.setRating("Reading");
                targetBook.setCurrentPage(curPage);
                targetBook.setTotalPages(totPage);
            }

            if (isEditMode) {
                currentReadsList.remove(targetBook);
                finishedList.remove(targetBook);
                tbrList.remove(targetBook);
            }

            if (targetTabIndex == 1) {
                finishedList.add(0, targetBook);
            } else if (targetTabIndex == 2) {
                tbrList.add(0, targetBook);
            } else {
                currentReadsList.add(0, targetBook);
            }

            saveBooksToStorage();
            dialog.dismiss();

            TabLayout.Tab tabToSelect = tabLayout.getTabAt(targetTabIndex);
            if (tabToSelect != null) {
                tabToSelect.select();
            }
            showTabContent(targetTabIndex);
        });

        dialog.show();
    }

    private void showTabContent(int tabPosition) {
        List<Book> activeList;
        switch (tabPosition) {
            case 1: // Finished tab -> 6-column wooden bookcase grid of upright book spines
                bookcaseItemDecoration.setGridMode(true);
                booksRecyclerView.setLayoutManager(new GridLayoutManager(this, 6));
                bookAdapter.setBooks(finishedList, true);
                activeList = finishedList;
                break;
            case 2: // TBR tab -> vertical list
                bookcaseItemDecoration.setGridMode(false);
                booksRecyclerView.setLayoutManager(new LinearLayoutManager(this));
                bookAdapter.setBooks(tbrList, false);
                activeList = tbrList;
                break;
            case 0:
            default: // Current Reads tab -> vertical list
                bookcaseItemDecoration.setGridMode(false);
                booksRecyclerView.setLayoutManager(new LinearLayoutManager(this));
                bookAdapter.setBooks(currentReadsList, false);
                activeList = currentReadsList;
                break;
        }
        booksRecyclerView.invalidateItemDecorations();

        TextView emptyStateTextView = findViewById(R.id.emptyStateTextView);
        if (emptyStateTextView != null) {
            if (activeList == null || activeList.isEmpty()) {
                emptyStateTextView.setVisibility(View.VISIBLE);
            } else {
                emptyStateTextView.setVisibility(View.GONE);
            }
        }
    }

    private SharedPreferences getUserPrefs() {
        SharedPreferences globalPrefs = getSharedPreferences("BookTrackerGlobal", MODE_PRIVATE);
        String activeUser = globalPrefs.getString("active_username", "reader");
        if (activeUser == null || activeUser.isEmpty()) {
            activeUser = "reader";
        }
        return getSharedPreferences("BookTrackerPrefs_" + activeUser, MODE_PRIVATE);
    }

    private void saveBooksToStorage() {
        SharedPreferences prefs = getUserPrefs();
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_INITIALIZED, true);
        editor.putString(KEY_CURRENT_READS, serializeBookList(currentReadsList));
        editor.putString(KEY_FINISHED, serializeBookList(finishedList));
        editor.putString(KEY_TBR, serializeBookList(tbrList));
        editor.apply();
    }

    private void loadBooksFromStorage() {
        SharedPreferences prefs = getUserPrefs();
        boolean isInitialized = prefs.getBoolean(KEY_INITIALIZED, false);

        if (!isInitialized) {
            initSampleData();
            saveBooksToStorage();
        } else {
            currentReadsList = deserializeBookList(prefs.getString(KEY_CURRENT_READS, "[]"));
            finishedList = deserializeBookList(prefs.getString(KEY_FINISHED, "[]"));
            tbrList = deserializeBookList(prefs.getString(KEY_TBR, "[]"));
        }
    }

    private String serializeBookList(List<Book> books) {
        JSONArray jsonArray = new JSONArray();
        for (Book b : books) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("title", b.getTitle());
                obj.put("author", b.getAuthor());
                obj.put("statusOrProgress", b.getStatusOrProgress());
                obj.put("rating", b.getRating());
                obj.put("coverColor", b.getCoverColor());
                obj.put("currentPage", b.getCurrentPage());
                obj.put("totalPages", b.getTotalPages());
                obj.put("ratingValue", b.getRatingValue());
                obj.put("notes", b.getNotes() != null ? b.getNotes() : "");
                obj.put("coverUrl", b.getCoverUrl() != null ? b.getCoverUrl() : "");
                jsonArray.put(obj);
            } catch (JSONException ignored) {}
        }
        return jsonArray.toString();
    }

    private List<Book> deserializeBookList(String jsonStr) {
        List<Book> list = new ArrayList<>();
        try {
            JSONArray jsonArray = new JSONArray(jsonStr);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                Book book = new Book(
                        obj.optString("title", ""),
                        obj.optString("author", "Unknown Author"),
                        obj.optString("statusOrProgress", ""),
                        obj.optString("rating", ""),
                        obj.optInt("coverColor", Color.GRAY),
                        obj.optInt("currentPage", 0),
                        obj.optInt("totalPages", 0),
                        (float) obj.optDouble("ratingValue", 0.0),
                        obj.optString("notes", ""),
                        obj.optString("coverUrl", "")
                );
                list.add(book);
            }
        } catch (JSONException ignored) {}
        return list;
    }

    private void initSampleData() {
        int colorTerracotta = ContextCompat.getColor(this, R.color.spine_terracotta);
        int colorSage = ContextCompat.getColor(this, R.color.spine_sage);
        int colorGold = ContextCompat.getColor(this, R.color.spine_gold);
        int colorDustyRose = ContextCompat.getColor(this, R.color.spine_dusty_rose);
        int colorPlum = ContextCompat.getColor(this, R.color.spine_plum);

        int[] spinePalette = new int[]{
                colorTerracotta,
                colorSage,
                colorGold,
                colorDustyRose,
                colorPlum
        };

        currentReadsList = new ArrayList<>();
        currentReadsList.add(new Book("The Great Gatsby", "F. Scott Fitzgerald", "Page 112 of 180 (62%)", "4.5 ★", colorTerracotta, 112, 180, 4.5f, "Enjoying the classic narrative.", "https://covers.openlibrary.org/b/id/12836262-M.jpg"));
        currentReadsList.add(new Book("Atomic Habits", "James Clear", "Page 95 of 320 (30%)", "4.8 ★", colorSage, 95, 320, 4.8f, "Great insights on identity-based habits.", "https://covers.openlibrary.org/b/id/12886417-M.jpg"));
        currentReadsList.add(new Book("Dune", "Frank Herbert", "Page 240 of 688 (35%)", "4.7 ★", colorGold, 240, 688, 4.7f, "Epic worldbuilding!", "https://covers.openlibrary.org/b/id/12821411-M.jpg"));

        finishedList = new ArrayList<>();
        String[] titles = {
                "To Kill a Mockingbird", "1984", "Pride & Prejudice", "The Hobbit",
                "Fahrenheit 451", "Catcher in the Rye", "Brave New World", "Project Hail Mary",
                "Circe", "Little Women", "The Book Thief", "The Alchemist",
                "Jane Eyre", "Frankenstein", "Lord of the Flies", "The Odyssey",
                "Dune", "East of Eden"
        };
        String[] authors = {
                "Harper Lee", "George Orwell", "Jane Austen", "J.R.R. Tolkien",
                "Ray Bradbury", "J.D. Salinger", "Aldous Huxley", "Andy Weir",
                "Madeline Miller", "Louisa May Alcott", "Markus Zusak", "Paulo Coelho",
                "Charlotte Brontë", "Mary Shelley", "William Golding", "Homer",
                "Frank Herbert", "John Steinbeck"
        };

        for (int i = 0; i < titles.length; i++) {
            int color = spinePalette[i % spinePalette.length];
            finishedList.add(new Book(titles[i], authors[i], "Completed", "5.0 ★", color, 0, 0, 5.0f, "Loved it!"));
        }

        tbrList = new ArrayList<>();
        tbrList.add(new Book("Klara and the Sun", "Kazuo Ishiguro", "320 pages", "", colorSage, 0, 320, 0f, "Recommended by a friend.", "https://covers.openlibrary.org/b/id/10547146-M.jpg"));
        tbrList.add(new Book("Tomorrow & Tomorrow", "Gabrielle Zevin", "416 pages", "", colorTerracotta, 0, 416, 0f, "Excited for this one.", "https://covers.openlibrary.org/b/id/12739268-M.jpg"));
        tbrList.add(new Book("The Midnight Library", "Matt Haig", "304 pages", "", colorPlum, 0, 304, 0f, "Next on the list.", "https://covers.openlibrary.org/b/id/10313322-M.jpg"));
        tbrList.add(new Book("Sea of Tranquility", "Emily St. John Mandel", "272 pages", "", colorDustyRose, 0, 272, 0f, "Sci-fi mystery.", "https://covers.openlibrary.org/b/id/12563318-M.jpg"));
    }
}
