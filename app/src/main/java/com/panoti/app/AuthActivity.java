package com.panoti.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;

public class AuthActivity extends AppCompatActivity {
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private EditText nameInput;
    private EditText emailInput;
    private EditText passwordInput;
    private TextView title;
    private TextView subtitle;
    private TextView modeSwitch;
    private TextView resetPasswordButton;
    private Button submitButton;
    private ProgressBar progress;
    private boolean isRegisterMode = true;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.panoti_bg));
        getWindow().setNavigationBarColor(ContextCompat.getColor(this, R.color.panoti_bg));

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        buildScreen();
        if (auth.getCurrentUser() != null) {
            setLoading(true);
            ensureProfileThenOpenHome();
        }
    }

    private void buildScreen() {
        int bg = ContextCompat.getColor(this, R.color.panoti_bg);
        int surface = ContextCompat.getColor(this, R.color.panoti_surface);
        int lime = ContextCompat.getColor(this, R.color.panoti_lime);
        int white = ContextCompat.getColor(this, R.color.panoti_text);
        int muted = ContextCompat.getColor(this, R.color.panoti_muted);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bg);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(26), dp(38), dp(26), dp(28));

        TextView brand = new TextView(this);
        brand.setText("PANOTI.");
        brand.setTextColor(lime);
        brand.setTextSize(30);
        brand.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        content.addView(brand);

        TextView kicker = new TextView(this);
        kicker.setText("CAMPUS GAME CLUB  /  YOUR CREW AWAITS");
        kicker.setTextColor(muted);
        kicker.setTextSize(10);
        kicker.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams kickerParams = new LinearLayout.LayoutParams(-1, -2);
        kickerParams.topMargin = dp(42);
        content.addView(kicker, kickerParams);

        title = new TextView(this);
        title.setTextColor(white);
        title.setTextSize(32);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(8);
        content.addView(title, titleParams);

        subtitle = new TextView(this);
        subtitle.setTextColor(muted);
        subtitle.setTextSize(14);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(8);
        content.addView(subtitle, subtitleParams);

        nameInput = field("Your display name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, surface, white);
        emailInput = field("Email address", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, surface, white);
        passwordInput = field("Password (at least 6 characters)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, surface, white);

        addField(content, nameInput, 30);
        addField(content, emailInput, 12);
        addField(content, passwordInput, 12);

        resetPasswordButton = new TextView(this);
        resetPasswordButton.setText("FORGOT PASSWORD?");
        resetPasswordButton.setTextColor(lime);
        resetPasswordButton.setTextSize(10);
        resetPasswordButton.setTypeface(Typeface.DEFAULT_BOLD);
        resetPasswordButton.setGravity(Gravity.END);
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(-1, -2);
        resetParams.topMargin = dp(8);
        content.addView(resetPasswordButton, resetParams);
        resetPasswordButton.setOnClickListener(v -> sendPasswordReset());

        submitButton = new Button(this);
        submitButton.setTextColor(bg);
        submitButton.setTextSize(14);
        submitButton.setTypeface(Typeface.DEFAULT_BOLD);
        submitButton.setAllCaps(false);
        submitButton.setBackground(roundDrawable(lime));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(54));
        buttonParams.topMargin = dp(22);
        content.addView(submitButton, buttonParams);

        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-2, -2);
        progressParams.gravity = Gravity.CENTER_HORIZONTAL;
        progressParams.topMargin = dp(14);
        content.addView(progress, progressParams);

        modeSwitch = new TextView(this);
        modeSwitch.setTextColor(lime);
        modeSwitch.setTextSize(13);
        modeSwitch.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams switchParams = new LinearLayout.LayoutParams(-1, -2);
        switchParams.topMargin = dp(22);
        content.addView(modeSwitch, switchParams);

        TextView privacy = new TextView(this);
        privacy.setText("Your account is secured by Firebase Authentication. Never share your password.");
        privacy.setTextColor(muted);
        privacy.setTextSize(11);
        privacy.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams privacyParams = new LinearLayout.LayoutParams(-1, -2);
        privacyParams.topMargin = dp(34);
        content.addView(privacy, privacyParams);

        scroll.addView(content);
        setContentView(scroll);

        submitButton.setOnClickListener(v -> submit());
        modeSwitch.setOnClickListener(v -> {
            isRegisterMode = !isRegisterMode;
            updateMode();
        });
        updateMode();
    }

    private EditText field(String hint, int inputType, int background, int textColor) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setTextSize(14);
        edit.setTextColor(textColor);
        edit.setHintTextColor(0xFF92969F);
        edit.setHint(hint);
        edit.setInputType(inputType);
        edit.setPadding(dp(16), 0, dp(16), 0);
        edit.setBackground(roundDrawable(background));
        return edit;
    }

    private GradientDrawable roundDrawable(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(14));
        return drawable;
    }

    private void addField(LinearLayout parent, EditText field, int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(54));
        params.topMargin = dp(topMargin);
        parent.addView(field, params);
    }

    private void updateMode() {
        title.setText(isRegisterMode ? "CREATE YOUR\nPLAYER PROFILE." : "WELCOME\nBACK, PANOTI.");
        subtitle.setText(isRegisterMode
                ? "One account. Your campus crew. Endless chaos."
                : "Sign in and get back to your crew.");
        nameInput.setVisibility(isRegisterMode ? View.VISIBLE : View.GONE);
        resetPasswordButton.setVisibility(isRegisterMode ? View.GONE : View.VISIBLE);
        submitButton.setText(isRegisterMode ? "CREATE ACCOUNT  ↗" : "SIGN IN  ↗");
        modeSwitch.setText(isRegisterMode
                ? "Already have an account?  SIGN IN"
                : "New to PANOTI?  CREATE ACCOUNT");
    }

    private void sendPasswordReset() {
        String email = emailInput.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter your account email first");
            return;
        }
        setLoading(true);
        resetPasswordButton.setEnabled(false);
        auth.sendPasswordResetEmail(email).addOnCompleteListener(this, task -> {
            setLoading(false);
            resetPasswordButton.setEnabled(true);
            if (task.isSuccessful()) {
                Toast.makeText(this, "If an account exists for that email, a reset link has been sent.",
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, task.getException() == null
                        ? "Could not send a reset link. Try again."
                        : task.getException().getLocalizedMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void submit() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String displayName = nameInput.getText().toString().trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Enter a valid email address");
            return;
        }
        if (password.length() < 6) {
            passwordInput.setError("Password must be at least 6 characters");
            return;
        }
        if (isRegisterMode && displayName.length() < 2) {
            nameInput.setError("Enter a name with at least 2 characters");
            return;
        }

        setLoading(true);
        if (isRegisterMode) {
            register(email, password, displayName);
        } else {
            signIn(email, password);
        }
    }

    private void register(String email, String password, String displayName) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        setLoading(false);
                        showError(task.getException(), "Account creation failed.");
                        return;
                    }

                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        setLoading(false);
                        Toast.makeText(this, "Account created. Please sign in.", Toast.LENGTH_LONG).show();
                        isRegisterMode = false;
                        updateMode();
                        return;
                    }

                    UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                            .setDisplayName(displayName).build();
                    user.updateProfile(profileUpdate).addOnCompleteListener(profileTask -> {
                    Map<String, Object> profile = new HashMap<>();
                    profile.put("uid", user.getUid());
                    profile.put("displayName", displayName);
                    profile.put("email", email);
                    profile.put("username", email.substring(0, email.indexOf('@')).toLowerCase(Locale.ROOT));
                    profile.put("photoUrl", "");
                    profile.put("createdAt", FieldValue.serverTimestamp());

                    db.collection("users").document(user.getUid()).set(profile)
                            .addOnSuccessListener(unused -> publishPublicProfile(user.getUid(), displayName,
                                    email.substring(0, email.indexOf('@')).toLowerCase(Locale.ROOT)))
                            .addOnFailureListener(error -> {
                                setLoading(false);
                                Toast.makeText(this,
                                        "Account created, but profile save failed. Check Firestore rules and retry sign-in.",
                                        Toast.LENGTH_LONG).show();
                            });
                    });
                });
    }

    private void signIn(String email, String password) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        ensureProfileThenOpenHome();
                    } else {
                        showError(task.getException(), "Sign-in failed.");
                    }
                });
    }

    private void ensureProfileThenOpenHome() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            setLoading(false);
            return;
        }

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String name = snapshot.getString("displayName");
                        String username = snapshot.getString("username");
                        publishPublicProfile(user.getUid(), name == null ? "Player" : name,
                                username == null ? "player" : username);
                        return;
                    }

                    String email = user.getEmail() == null ? "" : user.getEmail();
                    String fallbackName = email.contains("@")
                            ? email.substring(0, email.indexOf('@')) : "Player";
                    Map<String, Object> profile = new HashMap<>();
                    profile.put("uid", user.getUid());
                    profile.put("displayName", fallbackName);
                    profile.put("email", email);
                    profile.put("username", fallbackName.toLowerCase(Locale.ROOT));
                    profile.put("photoUrl", "");
                    profile.put("createdAt", FieldValue.serverTimestamp());

                    db.collection("users").document(user.getUid()).set(profile)
                            .addOnSuccessListener(unused -> publishPublicProfile(user.getUid(), fallbackName,
                                    fallbackName.toLowerCase(Locale.ROOT)))
                            .addOnFailureListener(error -> {
                                setLoading(false);
                                showError(error, "Could not create your player profile.");
                            });
                })
                .addOnFailureListener(error -> {
                    setLoading(false);
                    showError(error, "Could not load your player profile.");
                });
    }

    private void publishPublicProfile(String playerUid, String displayName, String username) {
        db.collection("publicProfiles").document(playerUid).get().addOnSuccessListener(existing -> {
            Map<String, Object> publicProfile = new HashMap<>();
            publicProfile.put("displayName", displayName);
            publicProfile.put("username", username);
            if (!existing.exists() || existing.getLong("score") == null) {
                publicProfile.put("score", 0);
            }
            db.collection("publicProfiles").document(playerUid)
                    .set(publicProfile, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(unused -> openHome())
                    .addOnFailureListener(error -> {
                        setLoading(false);
                        showError(error, "Could not publish your player card.");
                    });
        }).addOnFailureListener(error -> {
            setLoading(false);
            showError(error, "Could not load your player card.");
        });
    }

    private void setLoading(boolean loading) {
        if (progress != null) {
            progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (submitButton != null) {
            submitButton.setEnabled(!loading);
        }
        if (modeSwitch != null) {
            modeSwitch.setEnabled(!loading);
        }
    }

    private void showError(Exception error, String fallback) {
        String message = error != null && error.getLocalizedMessage() != null
                ? error.getLocalizedMessage() : fallback;
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void openHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
