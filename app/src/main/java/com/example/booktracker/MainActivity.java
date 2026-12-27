package com.example.booktracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    private static final String GLOBAL_PREFS_NAME = "BookTrackerGlobal";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_ACTIVE_USERNAME = "active_username";
    private static final String KEY_ACCOUNTS_JSON = "accounts_json";
    private static final String KEY_SAVED_PASSWORD = "saved_password";

    private static final String DEMO_USERNAME = "reader";
    private static final String DEMO_PASSWORD = "1234";

    private TextInputEditText usernameEditText;
    private TextInputEditText passwordEditText;
    private TextInputLayout passwordInputLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if already logged in (Remember Me)
        SharedPreferences globalPrefs = getSharedPreferences(GLOBAL_PREFS_NAME, MODE_PRIVATE);
        if (globalPrefs.getBoolean(KEY_IS_LOGGED_IN, false)) {
            Intent intent = new Intent(MainActivity.this, BookshelfActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        passwordInputLayout = findViewById(R.id.passwordInputLayout);
        Button loginButton = findViewById(R.id.loginButton);
        Button createAccountButton = findViewById(R.id.createAccountButton);
        Button forgotPasswordButton = findViewById(R.id.forgotPasswordButton);

        TextWatcher clearErrorTextWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                passwordInputLayout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        usernameEditText.addTextChangedListener(clearErrorTextWatcher);
        passwordEditText.addTextChangedListener(clearErrorTextWatcher);

        loginButton.setOnClickListener(v -> handleLogin());
        createAccountButton.setOnClickListener(v -> showSignUpDialog());
        if (forgotPasswordButton != null) {
            forgotPasswordButton.setOnClickListener(v -> showForgotPasswordDialog());
        }
    }

    private JSONObject getAccountsMap(SharedPreferences globalPrefs) {
        String jsonStr = globalPrefs.getString(KEY_ACCOUNTS_JSON, "{}");
        try {
            return new JSONObject(jsonStr);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private void handleLogin() {
        String username = usernameEditText.getText() != null ? usernameEditText.getText().toString().trim() : "";
        String password = passwordEditText.getText() != null ? passwordEditText.getText().toString().trim() : "";

        if (username.isEmpty() || password.isEmpty()) {
            passwordInputLayout.setError(getString(R.string.error_invalid_credentials));
            return;
        }

        SharedPreferences globalPrefs = getSharedPreferences(GLOBAL_PREFS_NAME, MODE_PRIVATE);
        JSONObject accounts = getAccountsMap(globalPrefs);

        boolean isAuthenticated = false;
        String readerName = username;

        // 1. Check registered accounts in BookTrackerGlobal
        if (accounts.has(username)) {
            try {
                JSONObject userObj = accounts.getJSONObject(username);
                String storedPass = userObj.optString("password", "");
                if (storedPass.equals(password)) {
                    isAuthenticated = true;
                    readerName = userObj.optString("readerName", username);
                }
            } catch (JSONException ignored) {}
        } else if (DEMO_USERNAME.equalsIgnoreCase(username)) {
            // 2. Fallback check for uncustomized demo account if not in accounts_json yet
            if (DEMO_PASSWORD.equals(password)) {
                isAuthenticated = true;
                readerName = "Demo Reader";
            }
        }

        if (isAuthenticated) {
            passwordInputLayout.setError(null);

            // Set global active user & logged in state
            globalPrefs.edit()
                    .putString(KEY_ACTIVE_USERNAME, username)
                    .putBoolean(KEY_IS_LOGGED_IN, true)
                    .remove(KEY_SAVED_PASSWORD)
                    .remove("saved_password")
                    .apply();

            // Set profile_name in user-specific prefs if missing
            SharedPreferences userPrefs = getSharedPreferences("BookTrackerPrefs_" + username, MODE_PRIVATE);
            if (userPrefs.getString("profile_name", "").isEmpty()) {
                userPrefs.edit().putString("profile_name", readerName).apply();
            }

            Intent intent = new Intent(MainActivity.this, BookshelfActivity.class);
            startActivity(intent);
            finish();
        } else {
            passwordInputLayout.setError(getString(R.string.error_invalid_credentials));
        }
    }

    private void showSignUpDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_sign_up, null);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        TextInputLayout nameInputLayout = dialogView.findViewById(R.id.nameInputLayout);
        TextInputEditText nameEditText = dialogView.findViewById(R.id.nameEditText);

        TextInputLayout signUpUsernameInputLayout = dialogView.findViewById(R.id.signUpUsernameInputLayout);
        TextInputEditText signUpUsernameEditText = dialogView.findViewById(R.id.signUpUsernameEditText);

        TextInputLayout signUpPasswordInputLayout = dialogView.findViewById(R.id.signUpPasswordInputLayout);
        TextInputEditText signUpPasswordEditText = dialogView.findViewById(R.id.signUpPasswordEditText);

        TextInputLayout confirmPasswordInputLayout = dialogView.findViewById(R.id.confirmPasswordInputLayout);
        TextInputEditText confirmPasswordEditText = dialogView.findViewById(R.id.confirmPasswordEditText);

        MaterialButton btnCancelSignUp = dialogView.findViewById(R.id.btnCancelSignUp);
        MaterialButton btnSubmitSignUp = dialogView.findViewById(R.id.btnSubmitSignUp);

        btnCancelSignUp.setOnClickListener(v -> dialog.dismiss());

        btnSubmitSignUp.setOnClickListener(v -> {
            nameInputLayout.setError(null);
            signUpUsernameInputLayout.setError(null);
            signUpPasswordInputLayout.setError(null);
            confirmPasswordInputLayout.setError(null);

            String name = nameEditText.getText() != null ? nameEditText.getText().toString().trim() : "";
            String username = signUpUsernameEditText.getText() != null ? signUpUsernameEditText.getText().toString().trim() : "";
            String password = signUpPasswordEditText.getText() != null ? signUpPasswordEditText.getText().toString().trim() : "";
            String confirmPass = confirmPasswordEditText.getText() != null ? confirmPasswordEditText.getText().toString().trim() : "";

            boolean hasError = false;

            if (name.isEmpty()) {
                nameInputLayout.setError("Reader name is required");
                hasError = true;
            }
            if (username.isEmpty()) {
                signUpUsernameInputLayout.setError("Username is required");
                hasError = true;
            }
            if (password.isEmpty()) {
                signUpPasswordInputLayout.setError("Password is required");
                hasError = true;
            }
            if (confirmPass.isEmpty()) {
                confirmPasswordInputLayout.setError("Please confirm password");
                hasError = true;
            } else if (!password.isEmpty() && !password.equals(confirmPass)) {
                confirmPasswordInputLayout.setError("Passwords do not match");
                hasError = true;
            }

            if (hasError) {
                return;
            }

            SharedPreferences globalPrefs = getSharedPreferences(GLOBAL_PREFS_NAME, MODE_PRIVATE);
            JSONObject accounts = getAccountsMap(globalPrefs);

            // Register account into global map
            try {
                JSONObject userObj = new JSONObject();
                userObj.put("password", password);
                userObj.put("readerName", name);
                accounts.put(username, userObj);
            } catch (JSONException ignored) {}

            globalPrefs.edit()
                    .putString(KEY_ACCOUNTS_JSON, accounts.toString())
                    .putString(KEY_ACTIVE_USERNAME, username)
                    .putBoolean(KEY_IS_LOGGED_IN, true)
                    .remove(KEY_SAVED_PASSWORD)
                    .remove("saved_password")
                    .apply();

            // Set user-specific prefs for new account
            SharedPreferences userPrefs = getSharedPreferences("BookTrackerPrefs_" + username, MODE_PRIVATE);
            SharedPreferences.Editor userEditor = userPrefs.edit();

            userEditor.putString("profile_name", name);
            userEditor.putBoolean("is_initialized", true);
            userEditor.putString("current_reads", "[]");
            userEditor.putString("finished_reads", "[]");
            userEditor.putString("tbr_reads", "[]");

            // Clear any previous Book of the Month and bracket selections for this new user
            for (int i = 0; i < 12; i++) {
                userEditor.remove("botm_" + i);
            }
            for (int i = 0; i < 6; i++) {
                userEditor.remove("bracket_r1_" + i);
            }
            for (int i = 0; i < 3; i++) {
                userEditor.remove("bracket_r2_" + i);
            }
            userEditor.remove("bracket_r3_0");
            userEditor.remove("bracket_champion");

            userEditor.apply();

            Toast.makeText(this, "Account created! Welcome, " + name + "!", Toast.LENGTH_SHORT).show();

            dialog.dismiss();

            Intent intent = new Intent(MainActivity.this, BookshelfActivity.class);
            startActivity(intent);
            finish();
        });

        dialog.show();
    }

    private void showForgotPasswordDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        TextInputLayout forgotUsernameInputLayout = dialogView.findViewById(R.id.forgotUsernameInputLayout);
        TextInputEditText forgotUsernameEditText = dialogView.findViewById(R.id.forgotUsernameEditText);

        TextInputLayout newPasswordInputLayout = dialogView.findViewById(R.id.newPasswordInputLayout);
        TextInputEditText newPasswordEditText = dialogView.findViewById(R.id.newPasswordEditText);

        TextInputLayout confirmNewPasswordInputLayout = dialogView.findViewById(R.id.confirmNewPasswordInputLayout);
        TextInputEditText confirmNewPasswordEditText = dialogView.findViewById(R.id.confirmNewPasswordEditText);

        MaterialButton btnCancelForgotPassword = dialogView.findViewById(R.id.btnCancelForgotPassword);
        MaterialButton btnSubmitForgotPassword = dialogView.findViewById(R.id.btnSubmitForgotPassword);

        // Pre-fill username if currently entered in login box
        String currentLoginUser = usernameEditText.getText() != null ? usernameEditText.getText().toString().trim() : "";
        if (!currentLoginUser.isEmpty()) {
            forgotUsernameEditText.setText(currentLoginUser);
        }

        btnCancelForgotPassword.setOnClickListener(v -> dialog.dismiss());

        btnSubmitForgotPassword.setOnClickListener(v -> {
            forgotUsernameInputLayout.setError(null);
            newPasswordInputLayout.setError(null);
            confirmNewPasswordInputLayout.setError(null);

            String username = forgotUsernameEditText.getText() != null ? forgotUsernameEditText.getText().toString().trim() : "";
            String newPassword = newPasswordEditText.getText() != null ? newPasswordEditText.getText().toString().trim() : "";
            String confirmPass = confirmNewPasswordEditText.getText() != null ? confirmNewPasswordEditText.getText().toString().trim() : "";

            boolean hasError = false;

            if (username.isEmpty()) {
                forgotUsernameInputLayout.setError("Username is required");
                hasError = true;
            }
            if (newPassword.isEmpty()) {
                newPasswordInputLayout.setError("New password is required");
                hasError = true;
            }
            if (confirmPass.isEmpty()) {
                confirmNewPasswordInputLayout.setError("Please confirm new password");
                hasError = true;
            } else if (!newPassword.isEmpty() && !newPassword.equals(confirmPass)) {
                confirmNewPasswordInputLayout.setError("Passwords do not match");
                hasError = true;
            }

            if (hasError) {
                return;
            }

            SharedPreferences globalPrefs = getSharedPreferences(GLOBAL_PREFS_NAME, MODE_PRIVATE);
            JSONObject accounts = getAccountsMap(globalPrefs);

            boolean updated = false;

            if (accounts.has(username)) {
                try {
                    JSONObject userObj = accounts.getJSONObject(username);
                    userObj.put("password", newPassword);
                    accounts.put(username, userObj);

                    globalPrefs.edit()
                            .putString(KEY_ACCOUNTS_JSON, accounts.toString())
                            .remove(KEY_SAVED_PASSWORD)
                            .remove("saved_password")
                            .apply();

                    updated = true;
                } catch (JSONException ignored) {}
            } else if (DEMO_USERNAME.equalsIgnoreCase(username)) {
                try {
                    JSONObject userObj = new JSONObject();
                    userObj.put("password", newPassword);
                    userObj.put("readerName", "Demo Reader");
                    accounts.put(DEMO_USERNAME, userObj);

                    globalPrefs.edit()
                            .putString(KEY_ACCOUNTS_JSON, accounts.toString())
                            .remove(KEY_SAVED_PASSWORD)
                            .remove("saved_password")
                            .apply();

                    updated = true;
                } catch (JSONException ignored) {}
            }

            if (updated) {
                SharedPreferences userPrefs = getSharedPreferences("BookTrackerPrefs_" + username, MODE_PRIVATE);
                userPrefs.edit().remove("saved_password").remove(KEY_SAVED_PASSWORD).apply();

                Toast.makeText(this, "Password updated! You can now log in.", Toast.LENGTH_SHORT).show();
                usernameEditText.setText(username);
                passwordEditText.setText("");
                dialog.dismiss();
            } else {
                forgotUsernameInputLayout.setError("Account with this username was not found");
            }
        });

        dialog.show();
    }
}
