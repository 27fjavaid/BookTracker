package com.example.booktracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StatsActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "BookTrackerPrefs";
    private static final String KEY_INITIALIZED = "is_initialized";
    private static final String KEY_CURRENT_READS = "current_reads";
    private static final String KEY_FINISHED = "finished_reads";
    private static final String KEY_TBR = "tbr_reads";
    private static final String KEY_YEARLY_GOAL = "yearly_goal";
    private static final int DEFAULT_YEARLY_GOAL = 20;

    private static final String[] MONTH_NAMES = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private static final String[] MONTH_SHORT = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private TextView goalStatusTextView;
    private LinearProgressIndicator goalProgressIndicator;
    private TextView tvStatFinishedCount;
    private TextView tvStatPagesRead;
    private TextView tvStatAvgRating;

    private ChipGroup monthChipGroup;
    private TextView tvSelectedMonthWinnerLabel;
    private MaterialButton btnChooseBotm;

    private LinearLayout bracketContainer;
    private TextView tvChampionTitle;

    private List<Book> finishedList = new ArrayList<>();
    private List<Book> currentReadsList = new ArrayList<>();
    private List<Book> tbrList = new ArrayList<>();

    private int selectedMonthIndex = 0; // 0 = Jan, 11 = Dec

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_stats);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.stats_main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize UI Views
        goalStatusTextView = findViewById(R.id.goalStatusTextView);
        goalProgressIndicator = findViewById(R.id.goalProgressIndicator);
        tvStatFinishedCount = findViewById(R.id.tvStatFinishedCount);
        tvStatPagesRead = findViewById(R.id.tvStatPagesRead);
        tvStatAvgRating = findViewById(R.id.tvStatAvgRating);

        monthChipGroup = findViewById(R.id.monthChipGroup);
        tvSelectedMonthWinnerLabel = findViewById(R.id.tvSelectedMonthWinnerLabel);
        btnChooseBotm = findViewById(R.id.btnChooseBotm);

        bracketContainer = findViewById(R.id.bracketContainer);
        tvChampionTitle = findViewById(R.id.tvChampionTitle);

        MaterialButton btnEditGoal = findViewById(R.id.btnEditGoal);
        btnEditGoal.setOnClickListener(v -> showEditGoalDialog());

        btnChooseBotm.setOnClickListener(v -> showChooseBotmDialog());

        MaterialButton btnResetBracket = findViewById(R.id.btnResetBracket);
        btnResetBracket.setOnClickListener(v -> resetBracket());

        setupMonthChips();
        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBooksFromStorage();
        updateMetricsAndGoal();
        updateBotmCard();
        updateTournamentBracket();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.navigation_stats);
        }
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);
        bottomNav.setSelectedItemId(R.id.navigation_stats);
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
                return true;
            } else if (id == R.id.navigation_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            }
            return true;
        });
    }

    private SharedPreferences getUserPrefs() {
        SharedPreferences globalPrefs = getSharedPreferences("BookTrackerGlobal", MODE_PRIVATE);
        String activeUser = globalPrefs.getString("active_username", "reader");
        if (activeUser == null || activeUser.isEmpty()) {
            activeUser = "reader";
        }
        return getSharedPreferences("BookTrackerPrefs_" + activeUser, MODE_PRIVATE);
    }

    private void loadBooksFromStorage() {
        SharedPreferences prefs = getUserPrefs();
        boolean isInitialized = prefs.getBoolean(KEY_INITIALIZED, false);

        if (!isInitialized) {
            initSampleData();
        } else {
            currentReadsList = deserializeBookList(prefs.getString(KEY_CURRENT_READS, "[]"));
            finishedList = deserializeBookList(prefs.getString(KEY_FINISHED, "[]"));
            tbrList = deserializeBookList(prefs.getString(KEY_TBR, "[]"));
        }
    }

    private void initSampleData() {
        int colorTerracotta = ContextCompat.getColor(this, R.color.spine_terracotta);
        int colorSage = ContextCompat.getColor(this, R.color.spine_sage);
        int colorGold = ContextCompat.getColor(this, R.color.spine_gold);
        int colorDustyRose = ContextCompat.getColor(this, R.color.spine_dusty_rose);
        int colorPlum = ContextCompat.getColor(this, R.color.spine_plum);

        int[] spinePalette = new int[]{colorTerracotta, colorSage, colorGold, colorDustyRose, colorPlum};

        currentReadsList = new ArrayList<>();
        currentReadsList.add(new Book("The Great Gatsby", "F. Scott Fitzgerald", "Page 112 of 180 (62%)", "4.5 ★", colorTerracotta, 112, 180, 4.5f, "Enjoying the classic narrative."));
        currentReadsList.add(new Book("Atomic Habits", "James Clear", "Page 95 of 320 (30%)", "4.8 ★", colorSage, 95, 320, 4.8f, "Great insights on identity-based habits."));
        currentReadsList.add(new Book("Dune", "Frank Herbert", "Page 240 of 688 (35%)", "4.7 ★", colorGold, 240, 688, 4.7f, "Epic worldbuilding!"));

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
        tbrList.add(new Book("Klara and the Sun", "Kazuo Ishiguro", "320 pages", "", colorSage, 0, 320, 0f, "Recommended by a friend."));
        tbrList.add(new Book("Tomorrow & Tomorrow", "Gabrielle Zevin", "416 pages", "", colorTerracotta, 0, 416, 0f, "Excited for this one."));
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

    // ---------------------------------------------------------------------------------------------
    // Requirement 1: Reading Metrics & Yearly Goal
    // ---------------------------------------------------------------------------------------------

    private void updateMetricsAndGoal() {
        SharedPreferences prefs = getUserPrefs();
        int goal = prefs.getInt(KEY_YEARLY_GOAL, DEFAULT_YEARLY_GOAL);
        if (goal <= 0) goal = DEFAULT_YEARLY_GOAL;

        int finishedCount = finishedList.size();
        int percent = Math.min(100, (int) Math.round((finishedCount * 100.0) / goal));

        goalStatusTextView.setText(finishedCount + " of " + goal + " books read (" + percent + "%)");
        goalProgressIndicator.setProgress(percent);

        // Stat Tile 1: Books Finished
        tvStatFinishedCount.setText(String.valueOf(finishedCount));

        // Stat Tile 2: Total Pages Read
        int totalPages = 0;
        for (Book b : finishedList) {
            if (b.getTotalPages() > 0) {
                totalPages += b.getTotalPages();
            } else if (b.getCurrentPage() > 0) {
                totalPages += b.getCurrentPage();
            } else {
                totalPages += 300; // Estimated avg pages if page count unspecified
            }
        }
        for (Book b : currentReadsList) {
            totalPages += b.getCurrentPage();
        }
        tvStatPagesRead.setText(String.format(Locale.US, "%,d", totalPages));

        // Stat Tile 3: Average Rating
        float ratingSum = 0;
        int ratingCount = 0;
        for (Book b : finishedList) {
            if (b.getRatingValue() > 0) {
                ratingSum += b.getRatingValue();
                ratingCount++;
            }
        }
        if (ratingCount > 0) {
            float avg = ratingSum / ratingCount;
            tvStatAvgRating.setText(String.format(Locale.US, "%.1f ★", avg));
        } else {
            tvStatAvgRating.setText("- ★");
        }
    }

    private void showEditGoalDialog() {
        SharedPreferences prefs = getUserPrefs();
        int currentGoal = prefs.getInt(KEY_YEARLY_GOAL, DEFAULT_YEARLY_GOAL);

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(currentGoal));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding, padding, padding);
        container.addView(input);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Set 2025 Reading Goal")
                .setMessage("Enter your target number of books for the year:")
                .setView(container)
                .setPositiveButton("Save", (dialog, which) -> {
                    String valStr = input.getText().toString().trim();
                    if (!valStr.isEmpty()) {
                        try {
                            int newGoal = Integer.parseInt(valStr);
                            if (newGoal > 0) {
                                prefs.edit().putInt(KEY_YEARLY_GOAL, newGoal).apply();
                                updateMetricsAndGoal();
                                Toast.makeText(this, "Yearly goal updated!", Toast.LENGTH_SHORT).show();
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------------------------------------------------------------------------------------
    // Requirement 2: Book of the Month Picker Card
    // ---------------------------------------------------------------------------------------------

    private void setupMonthChips() {
        monthChipGroup.removeAllViews();
        for (int i = 0; i < MONTH_NAMES.length; i++) {
            Chip chip = new Chip(this);
            chip.setText(MONTH_SHORT[i]);
            chip.setCheckable(true);
            chip.setClickable(true);
            int monthIndex = i;
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedMonthIndex = monthIndex;
                    updateBotmCard();
                }
            });
            monthChipGroup.addView(chip);
            if (i == selectedMonthIndex) {
                chip.setChecked(true);
            }
        }
    }

    private void updateBotmCard() {
        SharedPreferences prefs = getUserPrefs();
        String savedWinner = prefs.getString("botm_" + selectedMonthIndex, "");
        String monthName = MONTH_NAMES[selectedMonthIndex];

        if (savedWinner != null && !savedWinner.isEmpty()) {
            tvSelectedMonthWinnerLabel.setText(monthName + " Pick: " + savedWinner);
        } else {
            tvSelectedMonthWinnerLabel.setText(monthName + " Pick: No book chosen yet");
        }
    }

    private void showChooseBotmDialog() {
        List<String> optionsList = new ArrayList<>();
        for (Book b : finishedList) {
            optionsList.add(b.getTitle() + " (" + b.getAuthor() + ")");
        }
        optionsList.add("✏️ Enter custom book title...");

        String[] options = optionsList.toArray(new String[0]);
        String monthName = MONTH_NAMES[selectedMonthIndex];

        new MaterialAlertDialogBuilder(this)
                .setTitle("Select " + monthName + " Book of the Month")
                .setItems(options, (dialog, which) -> {
                    if (which < finishedList.size()) {
                        String title = finishedList.get(which).getTitle();
                        saveBotmSelection(title);
                    } else {
                        showCustomTitleInputDialog();
                    }
                })
                .show();
    }

    private void showCustomTitleInputDialog() {
        final EditText input = new EditText(this);
        input.setHint("Book Title");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding, padding, padding);
        container.addView(input);

        String monthName = MONTH_NAMES[selectedMonthIndex];

        new MaterialAlertDialogBuilder(this)
                .setTitle("Custom " + monthName + " Pick")
                .setMessage("Enter the title of your favorite read for " + monthName + ":")
                .setView(container)
                .setPositiveButton("Save", (dialog, which) -> {
                    String title = input.getText().toString().trim();
                    if (!title.isEmpty()) {
                        saveBotmSelection(title);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveBotmSelection(String bookTitle) {
        SharedPreferences prefs = getUserPrefs();
        prefs.edit().putString("botm_" + selectedMonthIndex, bookTitle).apply();
        Toast.makeText(this, MONTH_NAMES[selectedMonthIndex] + " pick set to \"" + bookTitle + "\"", Toast.LENGTH_SHORT).show();
        updateBotmCard();
        updateTournamentBracket();
    }

    // ---------------------------------------------------------------------------------------------
    // Requirement 3: Book of the Year Tournament Bracket (Tree Diagram)
    // ---------------------------------------------------------------------------------------------

    private void resetBracket() {
        SharedPreferences prefs = getUserPrefs();
        SharedPreferences.Editor editor = prefs.edit();
        for (int i = 0; i < 6; i++) editor.remove("bracket_r1_" + i);
        for (int i = 0; i < 3; i++) editor.remove("bracket_r2_" + i);
        editor.remove("bracket_r3_0");
        editor.remove("bracket_champion");
        editor.apply();

        Toast.makeText(this, "Tournament bracket reset!", Toast.LENGTH_SHORT).show();
        updateTournamentBracket();
    }

    private void updateTournamentBracket() {
        SharedPreferences prefs = getUserPrefs();

        // 1. Monthly Winners (Round 1 Participants: 12 items)
        String[] monthlyWinners = new String[12];
        for (int i = 0; i < 12; i++) {
            String saved = prefs.getString("botm_" + i, "");
            if (saved != null && !saved.isEmpty()) {
                monthlyWinners[i] = saved;
            } else {
                monthlyWinners[i] = MONTH_SHORT[i] + " Winner";
            }
        }

        // 2. Round 1 Winners (6 items)
        String[] r1Winners = new String[6];
        for (int i = 0; i < 6; i++) {
            r1Winners[i] = prefs.getString("bracket_r1_" + i, "");
        }

        // 3. Round 2 Winners (Semifinals: 3 items)
        String[] r2Winners = new String[3];
        for (int i = 0; i < 3; i++) {
            r2Winners[i] = prefs.getString("bracket_r2_" + i, "");
        }

        // 4. Round 3 Winner (Finals: 1 item)
        String r3Winner = prefs.getString("bracket_r3_0", "");

        // 5. Grand Champion (1 item)
        String champion = prefs.getString("bracket_champion", "");

        // Update Champion Card at top of bracket section
        if (champion != null && !champion.isEmpty()) {
            tvChampionTitle.setText("👑 " + champion + " 👑");
            tvChampionTitle.setTextColor(ContextCompat.getColor(this, R.color.terracotta_primary));
        } else {
            tvChampionTitle.setText("Tap bracket winners to crown your champion!");
            tvChampionTitle.setTextColor(ContextCompat.getColor(this, R.color.espresso_text));
        }

        bracketContainer.removeAllViews();

        float density = getResources().getDisplayMetrics().density;
        int cardWidthPx = (int) (180 * density);

        // ----------------------------------------------------
        // Column 1: ROUND 1 (Quarterfinals - 6 Matches)
        // ----------------------------------------------------
        LinearLayout col1 = createBracketColumn("ROUND 1");
        for (int i = 0; i < 6; i++) {
            final int matchIndex = i;
            String b1 = monthlyWinners[i * 2];
            String b2 = monthlyWinners[i * 2 + 1];
            String sel = r1Winners[i];

            String matchLabel = MONTH_SHORT[i * 2] + " vs " + MONTH_SHORT[i * 2 + 1];
            View matchCard = createMatchupCard(matchLabel, b1, b2, sel, cardWidthPx, selectedBook -> {
                prefs.edit().putString("bracket_r1_" + matchIndex, selectedBook).apply();
                updateTournamentBracket();
            });
            col1.addView(matchCard);
        }
        bracketContainer.addView(col1);

        bracketContainer.addView(createBracketConnector());

        // ----------------------------------------------------
        // Column 2: SEMIFINALS (3 Matches)
        // ----------------------------------------------------
        LinearLayout col2 = createBracketColumn("SEMIFINALS");
        for (int i = 0; i < 3; i++) {
            final int matchIndex = i;
            String b1 = !r1Winners[i * 2].isEmpty() ? r1Winners[i * 2] : "Match " + (i * 2 + 1) + " Winner";
            String b2 = !r1Winners[i * 2 + 1].isEmpty() ? r1Winners[i * 2 + 1] : "Match " + (i * 2 + 2) + " Winner";
            String sel = r2Winners[i];

            String matchLabel = "Semi " + (i + 1);
            View matchCard = createMatchupCard(matchLabel, b1, b2, sel, cardWidthPx, selectedBook -> {
                prefs.edit().putString("bracket_r2_" + matchIndex, selectedBook).apply();
                updateTournamentBracket();
            });
            col2.addView(matchCard);
        }
        bracketContainer.addView(col2);

        bracketContainer.addView(createBracketConnector());

        // ----------------------------------------------------
        // Column 3: FINALS (1 Match: Semi 1 Winner vs Semi 2 Winner)
        // ----------------------------------------------------
        LinearLayout col3 = createBracketColumn("FINALS");
        String f1 = !r2Winners[0].isEmpty() ? r2Winners[0] : "Semi 1 Winner";
        String f2 = !r2Winners[1].isEmpty() ? r2Winners[1] : "Semi 2 Winner";
        String selFinals = r3Winner;

        View finalsCard = createMatchupCard("Finals Match", f1, f2, selFinals, cardWidthPx, selectedBook -> {
            prefs.edit().putString("bracket_r3_0", selectedBook).apply();
            updateTournamentBracket();
        });
        col3.addView(finalsCard);
        bracketContainer.addView(col3);

        bracketContainer.addView(createBracketConnector());

        // ----------------------------------------------------
        // Column 4: CHAMPIONSHIP (1 Match: Finals Winner vs Semi 3 Winner)
        // ----------------------------------------------------
        LinearLayout col4 = createBracketColumn("CHAMPIONSHIP");
        String c1 = !r3Winner.isEmpty() ? r3Winner : "Finals Winner";
        String c2 = !r2Winners[2].isEmpty() ? r2Winners[2] : "Semi 3 Winner";
        String selChamp = champion;

        View champCard = createMatchupCard("Grand Championship", c1, c2, selChamp, cardWidthPx, selectedBook -> {
            prefs.edit().putString("bracket_champion", selectedBook).apply();
            Toast.makeText(StatsActivity.this, "🏆 " + selectedBook + " crowned Book of the Year!", Toast.LENGTH_LONG).show();
            updateTournamentBracket();
        });
        col4.addView(champCard);
        bracketContainer.addView(col4);
    }

    private LinearLayout createBracketColumn(String title) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView tvHeader = new TextView(this);
        tvHeader.setText(title);
        tvHeader.setTextSize(13);
        tvHeader.setTypeface(null, android.graphics.Typeface.BOLD);
        tvHeader.setTextColor(ContextCompat.getColor(this, R.color.espresso_text));
        tvHeader.setGravity(Gravity.CENTER);
        int p = (int) (8 * getResources().getDisplayMetrics().density);
        tvHeader.setPadding(0, 0, 0, p);

        col.addView(tvHeader);
        return col;
    }

    private View createBracketConnector() {
        TextView tv = new TextView(this);
        tv.setText("➔");
        tv.setTextSize(18);
        tv.setTextColor(ContextCompat.getColor(this, R.color.espresso_outline));
        tv.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        int margin = (int) (6 * getResources().getDisplayMetrics().density);
        lp.setMargins(margin, 0, margin, 0);
        tv.setLayoutParams(lp);

        return tv;
    }

    private interface OnWinnerSelectedListener {
        void onWinnerSelected(String selectedBook);
    }

    private View createMatchupCard(String label, String book1, String book2, String currentWinner, int widthPx, OnWinnerSelectedListener listener) {
        float density = getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT);
        int margin = (int) (6 * density);
        cardLp.setMargins(0, margin, 0, margin);
        card.setLayoutParams(cardLp);

        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
        card.setRadius(12 * density);
        card.setStrokeColor(ContextCompat.getColor(this, R.color.espresso_outline_variant));
        card.setStrokeWidth((int) (1 * density));
        card.setCardElevation(2 * density);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (10 * density);
        layout.setPadding(pad, pad, pad, pad);
        layout.setGravity(Gravity.CENTER);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextSize(11);
        tvLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        tvLabel.setTextColor(ContextCompat.getColor(this, R.color.terracotta_primary));
        tvLabel.setGravity(Gravity.CENTER);
        layout.addView(tvLabel);

        // Button 1
        MaterialButton btn1 = createMatchupButton(book1, book1.equals(currentWinner));
        btn1.setOnClickListener(v -> handleMatchupSelection(book1, listener));
        layout.addView(btn1);

        TextView tvVs = new TextView(this);
        tvVs.setText("VS");
        tvVs.setTextSize(10);
        tvVs.setTypeface(null, android.graphics.Typeface.BOLD);
        tvVs.setTextColor(ContextCompat.getColor(this, R.color.espresso_outline));
        tvVs.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams vsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vsLp.setMargins(0, (int) (2 * density), 0, (int) (2 * density));
        tvVs.setLayoutParams(vsLp);
        layout.addView(tvVs);

        // Button 2
        MaterialButton btn2 = createMatchupButton(book2, book2.equals(currentWinner));
        btn2.setOnClickListener(v -> handleMatchupSelection(book2, listener));
        layout.addView(btn2);

        card.addView(layout);
        return card;
    }

    private MaterialButton createMatchupButton(String text, boolean isSelected) {
        float density = getResources().getDisplayMetrics().density;
        MaterialButton btn = new MaterialButton(this);
        btn.setText(text);
        btn.setTextSize(11);
        btn.setCornerRadius((int) (8 * density));
        btn.setMaxLines(2);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        btn.setLayoutParams(lp);

        if (isSelected) {
            btn.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.terracotta_primary));
            btn.setTextColor(ContextCompat.getColor(this, R.color.white));
            btn.setStrokeWidth(0);
        } else {
            btn.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.parchment_surface_variant));
            btn.setTextColor(ContextCompat.getColor(this, R.color.espresso_text));
            btn.setStrokeColor(ContextCompat.getColorStateList(this, R.color.espresso_outline_variant));
            btn.setStrokeWidth((int) (1 * density));
        }

        return btn;
    }

    private void handleMatchupSelection(String bookTitle, OnWinnerSelectedListener listener) {
        if (bookTitle == null || bookTitle.isEmpty() || bookTitle.contains("Winner") || bookTitle.contains("TBD")) {
            Toast.makeText(this, "Please select the earlier round / monthly winner first!", Toast.LENGTH_SHORT).show();
            return;
        }
        listener.onWinnerSelected(bookTitle);
    }
}
