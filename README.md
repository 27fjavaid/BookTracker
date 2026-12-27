BookTracker — Android Reading & Bookcase Application

A native Android reading tracker built in Java and Material Design 3 that combines live book discovery via the Open Library REST API with multi-user local persistence, custom RecyclerView bookcase rendering, and interactive reading analytics.

Key Features


1. Multi-Account Local Authentication

• User Registration & Login: Supports creating multiple user accounts on a single device, isolating each user's shelves, reading goals, and profile settings via namespaced SharedPreferences (BookTrackerPrefs_<username>).
• Password Management: Includes password validation, persistent login sessions, and an in-app password reset flow.

2. Three-Tab Bookshelf & Custom Wooden Bookcase UI

• Current Reads & TBR Lists: Displays books in a vertical RecyclerView with real cover artwork, page progress tracking (Page X of Y), and percentage completion.
• Finished Wooden Bookcase: Switches dynamically to a 6-column GridLayoutManager paired with a custom RecyclerView.ItemDecoration (WoodenBookcaseItemDecoration) to render completed books as upright, custom-colored spines on wooden shelves.
• Full CRUD & Custom Spine Colors: Add, edit, move, or delete books across shelves using a Material 3 dialog featuring a real-time HSV color slider picker, star ratings, and review notes.

3. Live Book Search & Cover Loading

• Open Library REST API Integration: Queries openlibrary.org/search.json asynchronously using HttpURLConnection and ExecutorService to fetch book titles, authors, median page counts, and cover IDs (cover_i).
• Image Caching & Fallbacks: Uses Glide (GlideUrl with custom headers) to load and cache cover thumbnails from covers.openlibrary.org, falling back smoothly to custom-colored spine initials when cover art is unavailable.

4. Reading Analytics & Book of the Year Bracket

• Progress Metrics: Automatically calculates total books finished, cumulative pages read, average star rating, and progress toward a customizable yearly reading goal.
• Tournament Bracket: Lets users crown a Book of the Month (January–December) and advance winners through a head-to-head elimination bracket to determine their Book of the Year.

Tech Stack

• Language: Java
• UI & Styling: XML Layouts, Material Design 3 (MaterialCardView, BottomNavigationView, TabLayout, Slider, ChipGroup), Custom RecyclerView.ItemDecoration
• Networking & JSON: HttpURLConnection, ExecutorService / Handler, org.json (JSONObject / JSONArray), Open Library Search & Covers API
• Image Loading: Glide (com.github.bumptech.glide:glide:4.16.0)
• Local Persistence: Namespaced SharedPreferences with JSON serialization

Screenshots


Login & Account Creation
<img width="1080" height="2400" alt="image" src="https://github.com/user-attachments/assets/529340cc-6baa-4ce1-809f-5b747be2362d" />




Bookshelf & Wooden Spines	Live Book Search	Stats & Tournament Bracket



Getting Started

1. Clone the repository:bash
git clone https://github.com<your-username>/BookTracker.git
Use code with caution.
2. Open the project in Android Studio.
3. Allow Gradle to sync dependencies (including Glide and Material Components).
4. Run the app configuration on an Android Emulator or physical device (API 24+).

Logging in & testing

1. Create a New Account: Tap 'Create an Account' on the launch screen to register a local profile (starts with a clean bookshlef).
2. Demo Credentials (if configured): Use your registered username and password, or reset credentials anytime via 'Forgot Password?'. 
