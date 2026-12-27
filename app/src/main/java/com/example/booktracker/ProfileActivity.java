package com.example.booktracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONException;

public class ProfileActivity extends AppCompatActivity {

    private static final String KEY_PROFILE_NAME = "profile_name";
    private static final String DEFAULT_PROFILE_NAME = "Bookworm";
    private static final String KEY_FAVORITE_GENRE = "favorite_genre";
    private static final String DEFAULT_FAVORITE_GENRE = "Fantasy & Fiction";

    private static final String KEY_CURRENT_READS = "current_reads";
    private static final String KEY_FINISHED = "finished_reads";
    private static final String KEY_TBR = "tbr_reads";
    private static final String KEY_BRACKET_CHAMPION = "bracket_champion";

    private TextView tvProfileName;
    private TextView tvFavoriteGenre;
    private TextView tvSnapshotTotalBooks;
    private TextView tvSnapshotBreakdown;
    private TextView tvSnapshotBotyWinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.profile_main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvProfileName = findViewById(R.id.tvProfileName);
        tvFavoriteGenre = findViewById(R.id.tvFavoriteGenre);
        tvSnapshotTotalBooks = findViewById(R.id.tvSnapshotTotalBooks);
        tvSnapshotBreakdown = findViewById(R.id.tvSnapshotBreakdown);
        tvSnapshotBotyWinner = findViewById(R.id.tvSnapshotBotyWinner);

        MaterialButton btnEditProfile = findViewById(R.id.btnEditProfile);
        btnEditProfile.setOnClickListener(v -> showEditProfileDialog());

        MaterialButton btnLogOut = findViewById(R.id.btnLogOut);
        btnLogOut.setOnClickListener(v -> handleLogOut());

        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileData();
        loadSnapshotData();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.navigation_profile);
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

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);
        bottomNav.setSelectedItemId(R.id.navigation_profile);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_bookshelf) {
                startActivity(new Intent(this, BookshelfActivity.class));
                finish();
                return true;
            } else if (id == R.id.navigation_search) {
                startActivity(new Intent(this, SearchActivity.class));
                finish();
                return true;
            } else if (id == R.id.navigation_add_book) {
                Intent intent = new Intent(this, BookshelfActivity.class);
                intent.putExtra("OPEN_ADD_DIALOG", true);
                startActivity(intent);
                finish();
                return true;
            } else if (id == R.id.navigation_stats) {
                startActivity(new Intent(this, StatsActivity.class));
                finish();
                return true;
            } else if (id == R.id.navigation_profile) {
                return true;
            }
            return true;
        });
    }

    private void loadProfileData() {
        SharedPreferences prefs = getUserPrefs();
        String name = prefs.getString(KEY_PROFILE_NAME, DEFAULT_PROFILE_NAME);
        String genre = prefs.getString(KEY_FAVORITE_GENRE, DEFAULT_FAVORITE_GENRE);

        tvProfileName.setText(name);
        tvFavoriteGenre.setText("Favorite Genre: " + genre);
    }

    private void loadSnapshotData() {
        SharedPreferences prefs = getUserPrefs();

        int currentCount = countBooksInJson(prefs.getString(KEY_CURRENT_READS, "[]"));
        int finishedCount = countBooksInJson(prefs.getString(KEY_FINISHED, "[]"));
        int tbrCount = countBooksInJson(prefs.getString(KEY_TBR, "[]"));
        int totalBooks = currentCount + finishedCount + tbrCount;

        tvSnapshotTotalBooks.setText("Total Books Tracked: " + totalBooks);
        tvSnapshotBreakdown.setText(finishedCount + " Finished • " + currentCount + " Currently Reading • " + tbrCount + " TBR");

        String champion = prefs.getString(KEY_BRACKET_CHAMPION, "");
        if (champion != null && !champion.isEmpty()) {
            tvSnapshotBotyWinner.setText("👑 " + champion + " 👑");
        } else {
            tvSnapshotBotyWinner.setText("Not crowned yet (visit Stats tab!)");
        }
    }

    private int countBooksInJson(String jsonStr) {
        if (jsonStr == null || jsonStr.isEmpty()) return 0;
        try {
            JSONArray arr = new JSONArray(jsonStr);
            return arr.length();
        } catch (JSONException ignored) {
            return 0;
        }
    }

    private void showEditProfileDialog() {
        SharedPreferences prefs = getUserPrefs();
        String currentName = prefs.getString(KEY_PROFILE_NAME, DEFAULT_PROFILE_NAME);
        String currentGenre = prefs.getString(KEY_FAVORITE_GENRE, DEFAULT_FAVORITE_GENRE);

        float density = getResources().getDisplayMetrics().density;
        int paddingPx = (int) (20 * density);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);

        TextInputLayout nameLayout = new TextInputLayout(this);
        nameLayout.setHint("Profile Name");
        TextInputEditText nameEditText = new TextInputEditText(this);
        nameEditText.setText(currentName);
        nameEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameLayout.addView(nameEditText);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = (int) (12 * density);
        nameLayout.setLayoutParams(lp);
        layout.addView(nameLayout);

        TextInputLayout genreLayout = new TextInputLayout(this);
        genreLayout.setHint("Favorite Genre");
        TextInputEditText genreEditText = new TextInputEditText(this);
        genreEditText.setText(currentGenre);
        genreEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        genreLayout.addView(genreEditText);
        layout.addView(genreLayout);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Profile")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = nameEditText.getText() != null ? nameEditText.getText().toString().trim() : "";
                    String newGenre = genreEditText.getText() != null ? genreEditText.getText().toString().trim() : "";

                    if (newName.isEmpty()) newName = DEFAULT_PROFILE_NAME;
                    if (newGenre.isEmpty()) newGenre = DEFAULT_FAVORITE_GENRE;

                    prefs.edit()
                            .putString(KEY_PROFILE_NAME, newName)
                            .putString(KEY_FAVORITE_GENRE, newGenre)
                            .apply();

                    loadProfileData();
                    Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void handleLogOut() {
        SharedPreferences globalPrefs = getSharedPreferences("BookTrackerGlobal", MODE_PRIVATE);
        globalPrefs.edit()
                .putBoolean("is_logged_in", false)
                .remove("active_username")
                .apply();

        Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
