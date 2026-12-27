package com.example.booktracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SearchActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "BookTrackerPrefs";
    private static final String KEY_INITIALIZED = "is_initialized";
    private static final String KEY_CURRENT_READS = "current_reads";
    private static final String KEY_FINISHED = "finished_reads";
    private static final String KEY_TBR = "tbr_reads";

    private TextInputEditText searchQueryEditText;
    private ProgressBar searchProgressBar;
    private TextView searchEmptyTextView;
    private SearchResultsAdapter adapter;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private long currentSearchId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_search);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.search_main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        searchQueryEditText = findViewById(R.id.searchQueryEditText);
        searchProgressBar = findViewById(R.id.searchProgressBar);
        searchEmptyTextView = findViewById(R.id.searchEmptyTextView);
        MaterialButton btnRunSearch = findViewById(R.id.btnRunSearch);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateBackToBookshelf();
            }
        });

        RecyclerView recyclerView = findViewById(R.id.searchResultsRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SearchResultsAdapter();
        recyclerView.setAdapter(adapter);

        loadDefaultSampleResults();

        btnRunSearch.setOnClickListener(v -> performSearch());

        searchQueryEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        setupBottomNavigation();
    }

    private void navigateBackToBookshelf() {
        startActivity(new Intent(this, BookshelfActivity.class));
        finish();
    }

    private void loadDefaultSampleResults() {
        int defaultColor = ContextCompat.getColor(this, R.color.spine_terracotta);
        List<Book> samples = new ArrayList<>();
        samples.add(new Book("Harry Potter and the Sorcerer's Stone", "J.K. Rowling", "309 pages", "", defaultColor, 0, 309, 0f, "", "https://covers." + "openlibrary.org/b/id/10521270-M.jpg"));
        samples.add(new Book("The Hobbit", "J.R.R. Tolkien", "310 pages", "", defaultColor, 0, 310, 0f, "", "https://covers." + "openlibrary.org/b/id/8406786-M.jpg"));
        samples.add(new Book("Pride and Prejudice", "Jane Austen", "432 pages", "", defaultColor, 0, 432, 0f, "", "https://covers." + "openlibrary.org/b/id/8231856-M.jpg"));
        adapter.setResults(samples);
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);
        bottomNav.setSelectedItemId(R.id.navigation_search);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_bookshelf) {
                navigateBackToBookshelf();
                return true;
            } else if (id == R.id.navigation_search) {
                return true;
            } else if (id == R.id.navigation_add_book) {
                Intent intent = new Intent(this, BookshelfActivity.class);
                intent.putExtra("OPEN_ADD_DIALOG", true);
                startActivity(intent);
                finish();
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

    private void performSearch() {
        String query = searchQueryEditText.getText() != null ? searchQueryEditText.getText().toString().trim() : "";
        if (query.isEmpty()) {
            Toast.makeText(this, "Enter a book title or author", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Searching for: " + query, Toast.LENGTH_SHORT).show();

        final long searchId = ++currentSearchId;

        searchProgressBar.setVisibility(View.VISIBLE);
        searchEmptyTextView.setVisibility(View.GONE);

        executor.execute(() -> {
            List<Book> results = new ArrayList<>();
            String errorMsg = null;

            try {
                String encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20");
                URL url = new URL("https://openlibrary.org/search.json?q=" + encoded + "&fields=title,author_name,number_of_pages_median,cover_i&limit=15");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "BookTrackerApp/1.0");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();

                    JSONObject root = new JSONObject(sb.toString());
                    JSONArray docs = root.optJSONArray("docs");

                    if (docs != null) {
                        int defaultColor = ContextCompat.getColor(SearchActivity.this, R.color.spine_terracotta);

                        for (int i = 0; i < docs.length(); i++) {
                            JSONObject doc = docs.getJSONObject(i);
                            String title = doc.optString("title", "Untitled");
                            String author = "Unknown Author";
                            JSONArray authorsArr = doc.optJSONArray("author_name");
                            if (authorsArr != null && authorsArr.length() > 0) {
                                author = authorsArr.optString(0, "Unknown Author");
                            }
                            int pageCount = doc.optInt("number_of_pages_median", 0);
                            String pageText = pageCount > 0 ? pageCount + " pages" : "Page count unknown";

                            long coverI = doc.optLong("cover_i", 0);
                            String coverUrl = "";
                            if (coverI > 0) {
                                coverUrl = "https://covers." + "openlibrary.org/b/id/" + coverI + "-M.jpg";
                            }

                            results.add(new Book(title, author, pageText, "", defaultColor, 0, pageCount, 0f, "", coverUrl));
                        }
                    }
                } else {
                    errorMsg = "HTTP Error " + responseCode;
                }
            } catch (Exception e) {
                e.printStackTrace();
                errorMsg = e.getMessage() != null ? e.getMessage() : e.toString();
            }

            final String finalError = errorMsg;
            mainHandler.post(() -> {
                if (searchId != currentSearchId) {
                    return;
                }
                searchProgressBar.setVisibility(View.GONE);
                if (finalError != null) {
                    String displayError = "Error: " + finalError;
                    Toast.makeText(SearchActivity.this, displayError, Toast.LENGTH_LONG).show();
                    searchEmptyTextView.setText(displayError);
                    searchEmptyTextView.setVisibility(View.VISIBLE);
                } else if (results.isEmpty()) {
                    searchEmptyTextView.setText("No books found for \"" + query + "\"");
                    searchEmptyTextView.setVisibility(View.VISIBLE);
                    adapter.setResults(new ArrayList<>());
                } else {
                    searchEmptyTextView.setVisibility(View.GONE);
                    adapter.setResults(results);
                }
            });
        });
    }

    private void showShelfChooserDialog(Book book) {
        String[] shelves = {"Current Reads", "Finished", "TBR"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Add \"" + book.getTitle() + "\" to:")
                .setItems(shelves, (dialog, which) -> {
                    saveBookToShelf(book, which);
                    Toast.makeText(this, "Added to " + shelves[which] + "!", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private SharedPreferences getUserPrefs() {
        SharedPreferences globalPrefs = getSharedPreferences("BookTrackerGlobal", MODE_PRIVATE);
        String activeUser = globalPrefs.getString("active_username", "reader");
        if (activeUser == null || activeUser.isEmpty()) {
            activeUser = "reader";
        }
        return getSharedPreferences("BookTrackerPrefs_" + activeUser, MODE_PRIVATE);
    }

    private void saveBookToShelf(Book book, int shelfIndex) {
        SharedPreferences prefs = getUserPrefs();
        String key;
        if (shelfIndex == 1) {
            key = KEY_FINISHED;
            book.setStatusOrProgress("Completed");
            book.setRating("5.0 ★");
            book.setRatingValue(5.0f);
        } else if (shelfIndex == 2) {
            key = KEY_TBR;
            book.setStatusOrProgress(book.getTotalPages() > 0 ? book.getTotalPages() + " pages" : "Want to read");
            book.setRating("");
        } else {
            key = KEY_CURRENT_READS;
            book.setStatusOrProgress(book.getTotalPages() > 0 ? "Page 0 of " + book.getTotalPages() : "Currently Reading");
            book.setRating("Reading");
        }

        try {
            JSONArray existingArray = new JSONArray(prefs.getString(key, "[]"));
            JSONObject obj = new JSONObject();
            obj.put("title", book.getTitle());
            obj.put("author", book.getAuthor());
            obj.put("statusOrProgress", book.getStatusOrProgress());
            obj.put("rating", book.getRating());
            obj.put("coverColor", book.getCoverColor());
            obj.put("currentPage", book.getCurrentPage());
            obj.put("totalPages", book.getTotalPages());
            obj.put("ratingValue", book.getRatingValue());
            obj.put("notes", "");
            obj.put("coverUrl", book.getCoverUrl() != null ? book.getCoverUrl() : "");

            JSONArray updatedArray = new JSONArray();
            updatedArray.put(obj);
            for (int i = 0; i < existingArray.length(); i++) {
                updatedArray.put(existingArray.get(i));
            }

            prefs.edit()
                    .putBoolean(KEY_INITIALIZED, true)
                    .putString(key, updatedArray.toString())
                    .apply();
        } catch (JSONException ignored) {}
    }

    private class SearchResultsAdapter extends RecyclerView.Adapter<SearchResultsAdapter.ViewHolder> {
        private List<Book> items = new ArrayList<>();

        void setResults(List<Book> newItems) {
            items = newItems;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_search_book, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Book b = items.get(position);
            holder.titleText.setText(b.getTitle());
            holder.authorText.setText(b.getAuthor());
            holder.pagesText.setText(b.getStatusOrProgress());
            holder.addBtn.setOnClickListener(v -> showShelfChooserDialog(b));

            if (holder.coverCardView != null) {
                holder.coverCardView.setCardBackgroundColor(b.getCoverColor());
            }
            if (holder.coverInitials != null) {
                holder.coverInitials.setText(getInitials(b.getTitle()));
            }

            if (b.getCoverUrl() != null && !b.getCoverUrl().trim().isEmpty()) {
                holder.coverImageView.setVisibility(View.VISIBLE);
                if (holder.placeholderLayout != null) {
                    holder.placeholderLayout.setVisibility(View.GONE);
                }

                GlideUrl glideUrl = new GlideUrl(b.getCoverUrl(), new LazyHeaders.Builder()
                        .addHeader("User-Agent", "BookTrackerApp/1.0")
                        .build());

                Glide.with(holder.itemView.getContext())
                        .load(glideUrl)
                        .listener(new RequestListener<Drawable>() {
                            @Override
                            public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                                holder.coverImageView.setVisibility(View.GONE);
                                if (holder.placeholderLayout != null) {
                                    holder.placeholderLayout.setVisibility(View.VISIBLE);
                                }
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                                return false;
                            }
                        })
                        .into(holder.coverImageView);
            } else {
                Glide.with(holder.itemView.getContext()).clear(holder.coverImageView);
                holder.coverImageView.setVisibility(View.GONE);
                if (holder.placeholderLayout != null) {
                    holder.placeholderLayout.setVisibility(View.VISIBLE);
                }
            }
        }

        private String getInitials(String title) {
            if (title == null || title.isEmpty()) return "";
            String[] words = title.split("\\s+");
            if (words.length >= 2) {
                return ("" + words[0].charAt(0) + words[1].charAt(0)).toUpperCase();
            } else if (words[0].length() >= 2) {
                return words[0].substring(0, 2).toUpperCase();
            }
            return words[0].toUpperCase();
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView titleText, authorText, pagesText, coverInitials;
            ImageView coverImageView;
            MaterialCardView coverCardView;
            View placeholderLayout;
            MaterialButton addBtn;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                titleText = itemView.findViewById(R.id.searchBookTitleTextView);
                authorText = itemView.findViewById(R.id.searchBookAuthorTextView);
                pagesText = itemView.findViewById(R.id.searchBookPagesTextView);
                coverImageView = itemView.findViewById(R.id.searchBookCoverImageView);
                coverCardView = itemView.findViewById(R.id.searchBookCoverCardView);
                placeholderLayout = itemView.findViewById(R.id.searchPlaceholderLayout);
                coverInitials = itemView.findViewById(R.id.searchCoverInitials);
                addBtn = itemView.findViewById(R.id.btnQuickAddBook);
            }
        }
    }
}
