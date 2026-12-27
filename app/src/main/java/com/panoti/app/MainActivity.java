package com.panoti.app;

import java.util.Locale;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int id) {
        return ContextCompat.getColor(this, id);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(color(R.color.panoti_bg));
        getWindow().setNavigationBarColor(color(R.color.panoti_bg));
        showHome("PLAY");
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if ("PLAY".equals(currentPage)) finish(); else showHome("PLAY");
            }
        });
        requestNotificationPermission();
        PanotiMessagingService.registerCurrentToken(this);
        if (state == null) showOnboardingIfNeeded();
    }

    private void requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 84);
        }
    }

    private void showOnboardingIfNeeded() {
        android.content.SharedPreferences prefs = getSharedPreferences("panoti_onboarding", MODE_PRIVATE);
        if (prefs.getBoolean("completed", false)) return;
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("WELCOME TO PANOTI.")
                .setMessage("Create a room and share its six-character code with your crew. Choose a game, respect the play zone, and use chat moderation if needed. Offline Radio supports nearby text, voice notes and live voice; keep the screen open while speaking and stop the microphone when finished. PANOTI is a beta, so play safely and report anything broken.")
                .setPositiveButton("LET'S PLAY", (d, which) ->
                        prefs.edit().putBoolean("completed", true).apply())
                .setNeutralButton("PRIVACY & SAFETY", (d, which) -> {
                    prefs.edit().putBoolean("completed", true).apply();
                    startActivity(new Intent(this, LegalActivity.class));
                })
                .setNegativeButton("LATER", (d, which) ->
                        prefs.edit().putBoolean("completed", true).apply())
                .create();
        dialog.setOnDismissListener(d ->
                prefs.edit().putBoolean("completed", true).apply());
        dialog.show();
    }

    private GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private TextView text(String value, int size, int tint, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(tint);
        view.setTypeface(Typeface.create(bold ? "sans-serif-condensed" : "sans-serif",
                bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private void pad(View view, int left, int top, int right, int bottom) {
        view.setPadding(dp(left), dp(top), dp(right), dp(bottom));
    }

    private String currentPage = "PLAY";

    private void showHome(String page) {
        currentPage = page;
        int bg = color(R.color.panoti_bg);
        int surface = color(R.color.panoti_surface);
        int lime = color(R.color.panoti_lime);
        int white = color(R.color.panoti_text);
        int muted = color(R.color.panoti_muted);

        LinearLayout root = column();
        root.setBackgroundColor(bg);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        LinearLayout content = column();
        pad(content, 22, 17, 22, 25);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String initial = user != null && user.getEmail() != null && !user.getEmail().isEmpty()
                ? user.getEmail().substring(0, 1).toUpperCase(Locale.ROOT) : "P";

        LinearLayout top = row();
        TextView brand = text("PANOTI.", 28, lime, true);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView campus = text("CAMPUS / 01", 9, muted, true);
        campus.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(campus);
        TextView avatar = text(initial, 13, bg, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(shape(lime, 0, 18));
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        avatarParams.leftMargin = dp(12);
        top.addView(avatar, avatarParams);
        avatar.setOnClickListener(v -> showTab("PROFILE"));
        if (user != null) {
            FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(snapshot -> {
                        String name = snapshot.getString("displayName");
                        if (name != null && !name.trim().isEmpty()) {
                            avatar.setText(name.trim().substring(0, 1).toUpperCase(Locale.ROOT));
                        }
                    });
        }
        content.addView(top);

        if ("PLAY".equals(page)) {
            TextView eyebrow = text("CAMPUS QUAD  /  YOUR PEOPLE, YOUR PLAYGROUND", 10, muted, true);
            LinearLayout.LayoutParams eyebrowParams = new LinearLayout.LayoutParams(-1, -2);
            eyebrowParams.topMargin = dp(34);
            content.addView(eyebrow, eyebrowParams);

            TextView headline = text("WELCOME TO\nCAMPUS QUAD.", 37, white, true);
            headline.setLineSpacing(dp(1), 1f);
            LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(-1, -2);
            headlineParams.topMargin = dp(7);
            content.addView(headline, headlineParams);

            TextView subtitle = text("A living campus hub for games, friends and spontaneous chaos.", 13, muted, false);
            LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
            subtitleParams.topMargin = dp(8);
            content.addView(subtitle, subtitleParams);

            LinearLayout hero = column();
            hero.setBackground(shape(surface, 0, 20));
            pad(hero, 17, 17, 17, 17);
            LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, -2);
            heroParams.topMargin = dp(24);
            content.addView(hero, heroParams);

            LinearLayout heroTop = row();
            TextView liveLabel = text("YOUR NEXT ADVENTURE STARTS HERE", 10, lime, true);
            Icons.start(liveLabel, R.drawable.ic_star, lime, 12);
            heroTop.addView(liveLabel, new LinearLayout.LayoutParams(0, -2, 1));
            TextView beta = text("BETA  /  01", 9, muted, true);
            heroTop.addView(beta);
            hero.addView(heroTop);

            TextView heroTitle = text("OPEN A PORTAL.", 23, white, true);
            LinearLayout.LayoutParams heroTitleParams = new LinearLayout.LayoutParams(-1, -2);
            heroTitleParams.topMargin = dp(17);
            hero.addView(heroTitle, heroTitleParams);

            TextView heroCopy = text("Pick a world, create a room and bring your crew along. No complicated setup.", 12, muted, false);
            heroCopy.setLineSpacing(dp(2), 1f);
            LinearLayout.LayoutParams heroCopyParams = new LinearLayout.LayoutParams(-1, -2);
            heroCopyParams.topMargin = dp(5);
            hero.addView(heroCopy, heroCopyParams);

            LinearLayout actions = row();
            LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, dp(50));
            actionsParams.topMargin = dp(16);
            TextView create = text("CREATE ROOM", 12, bg, true);
            Icons.start(create, R.drawable.ic_add, bg, 16);
            create.setGravity(Gravity.CENTER);
            create.setBackground(shape(lime, 0, 13));
            actions.addView(create, new LinearLayout.LayoutParams(0, -1, 1.1f));
            TextView join = text("JOIN", 12, white, true);
            join.setGravity(Gravity.CENTER);
            join.setBackground(shape(color(R.color.panoti_surface_2), color(R.color.panoti_surface_2), 13));
            LinearLayout.LayoutParams joinParams = new LinearLayout.LayoutParams(0, -1, 0.75f);
            joinParams.leftMargin = dp(9);
            actions.addView(join, joinParams);
            hero.addView(actions);
            create.setOnClickListener(v -> openRoomSetup("create", null));
            join.setOnClickListener(v -> openRoomSetup("join", null));

            TextView scores = text("CAMPUS LEADERBOARD", 13, white, true);
            scores.setGravity(Gravity.CENTER);
            scores.setBackground(shape(surface, color(R.color.panoti_lime), 15));
            LinearLayout.LayoutParams scoresParams = new LinearLayout.LayoutParams(-1, dp(52));
            scoresParams.topMargin = dp(20);
            content.addView(scores, scoresParams);
            scores.setOnClickListener(v -> showTab("SCORES"));

        } else if ("GAMES".equals(page)) {
            LinearLayout sectionHeader = row();
            LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(-1, -2);
            sectionParams.topMargin = dp(29);
            content.addView(sectionHeader, sectionParams);
            sectionHeader.addView(text("STEP INTO A WORLD", 12, white, true),
                    new LinearLayout.LayoutParams(0, -2, 1));
            sectionHeader.addView(text("01 — 05", 10, muted, true));

            content.addView(gameCard("01", "NOIR DETECTIVE  /  IMPOSTER", "Read the room. Find the one who does not belong.",
                    R.drawable.ic_search, color(R.color.panoti_purple), "Imposter", true));
            content.addView(gameCard("02", "SHADOW CAMPUS  /  HIDE & SEEK", "Disappear into the campus. Stay one step ahead.",
                    R.drawable.ic_target, color(R.color.panoti_cyan), "Hide & Seek", true));
            content.addView(gameCard("03", "STREET CHALLENGE  /  BARF PANI", "Freeze the other team. Bring your people back.",
                    R.drawable.ic_snowflake, lime, "Barf Pani", true));
            content.addView(gameCard("04", "AFTER DARK  /  MAFIA", "The town sleeps. Trust is a dangerous game.",
                    R.drawable.ic_moon, 0xFFFF8B65, "Mafia", true));

            content.addView(gameCard("05", "NEON STREET SPRINT  /  LUDO", "Roll, race and capture your way to the finish.",
                    R.drawable.ic_dice, color(R.color.panoti_lime), "Ludo", true));

        TextView quiz = text("QUIZ CASES  /  30 questions, offline", 13, white, true);
            quiz.setBackground(shape(surface, color(R.color.panoti_purple), 15));
            pad(quiz, 15, 18, 15, 18);
            LinearLayout.LayoutParams quizParams = new LinearLayout.LayoutParams(-1, -2);
            quizParams.topMargin = dp(18);
            content.addView(quiz, quizParams);
            quiz.setOnClickListener(v -> startActivity(new Intent(this, OfflineGameMasterActivity.class)
                    .putExtra(OfflineGameMasterActivity.EXTRA_QUIZ, true)));
        } else {
            TextView offlineTitle = text("NO INTERNET\nNEEDED.", 34, white, true);
            LinearLayout.LayoutParams offlineParams = new LinearLayout.LayoutParams(-1, -2);
            offlineParams.topMargin = dp(30);
            content.addView(offlineTitle, offlineParams);

            LinearLayout gridBattle = row();
            gridBattle.setBackground(shape(color(R.color.panoti_surface), color(R.color.panoti_purple), 15));
            pad(gridBattle, 15, 14, 15, 14);
            LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(-1, -2);
            gridParams.topMargin = dp(18);
            content.addView(gridBattle, gridParams);
            LinearLayout gridInfo = column();
            gridBattle.addView(gridInfo, new LinearLayout.LayoutParams(0, -2, 1));
            gridInfo.addView(text("8-BIT GLITCH ARENA", 13, color(R.color.panoti_purple), true));
            gridInfo.addView(text("GRID BATTLE  /  Play offline against a friend or CPU.", 10, muted, false));
            gridBattle.addView(Icons.view(this, R.drawable.ic_arrow_forward, color(R.color.panoti_purple), 22));
            gridBattle.setOnClickListener(v -> startActivity(new Intent(this, GridBattleActivity.class)));

            LinearLayout radio = row();
            radio.setBackground(shape(color(R.color.panoti_surface_2), color(R.color.panoti_cyan), 15));
            pad(radio, 15, 14, 15, 14);
            LinearLayout.LayoutParams radioParams = new LinearLayout.LayoutParams(-1, -2);
            radioParams.topMargin = dp(20);
            content.addView(radio, radioParams);
            LinearLayout radioInfo = column();
            radio.addView(radioInfo, new LinearLayout.LayoutParams(0, -2, 1));
            radioInfo.addView(text("OFFLINE RADIO", 13, color(R.color.panoti_text), true));
            radioInfo.addView(text("No signal? Your crew is still in range.", 10, muted, false));
            radio.addView(Icons.view(this, R.drawable.ic_arrow_forward, color(R.color.panoti_cyan), 22));
            radio.setOnClickListener(v -> startActivity(new Intent(this, OfflineRadioActivity.class)));

            LinearLayout gameMaster = row();
            gameMaster.setBackground(shape(color(R.color.panoti_surface), color(R.color.panoti_purple), 15));
            pad(gameMaster, 15, 14, 15, 14);
            LinearLayout.LayoutParams masterParams = new LinearLayout.LayoutParams(-1, -2);
            masterParams.topMargin = dp(11);
            content.addView(gameMaster, masterParams);
            LinearLayout masterInfo = column();
            gameMaster.addView(masterInfo, new LinearLayout.LayoutParams(0, -2, 1));
            masterInfo.addView(text("OFFLINE GAME MASTER", 13, white, true));
            masterInfo.addView(text("Trivia, clues and crew banter. No signal required.", 10, muted, false));
            gameMaster.addView(Icons.view(this, R.drawable.ic_arrow_forward, color(R.color.panoti_purple), 22));
            gameMaster.setOnClickListener(v -> startActivity(new Intent(this, OfflineGameMasterActivity.class)));

        }

        TextView footer = text("PANOTI TITLE  /  EARNED, NEVER GIVEN", 9, muted, true);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, -2);
        footerParams.topMargin = dp(24);
        content.addView(footer, footerParams);

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(bottomNav(page));
        setContentView(root);
    }

    private View gameCard(String number, String title, String description, int glyph,
                          int accent, String game, boolean available) {
        LinearLayout card = row();
        card.setBackground(shape(color(R.color.panoti_surface), 0, 17));
        pad(card, 13, 13, 13, 13);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(9);
        card.setLayoutParams(cardParams);

        LinearLayout icon = column();
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(shape(color(R.color.panoti_surface_2), accent, 13));
        icon.addView(Icons.view(this, glyph, accent, 26));
        card.addView(icon, new LinearLayout.LayoutParams(dp(52), dp(55)));

        LinearLayout info = column();
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, -2, 1);
        infoParams.leftMargin = dp(13);
        card.addView(info, infoParams);
        info.addView(text(number + "  /  " + WorldTheme.worldNameForGame(game).toUpperCase(Locale.ROOT), 9, accent, true));
        TextView name = text(title, 16, color(R.color.panoti_text), true);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
        nameParams.topMargin = dp(2);
        info.addView(name, nameParams);
        TextView detail = text(description, 10, color(R.color.panoti_muted), false);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(3);
        info.addView(detail, detailParams);

        View action;
        if (available) {
            action = Icons.view(this, R.drawable.ic_arrow_forward, accent, 22);
        } else {
            TextView soon = text("SOON", 8, color(R.color.panoti_muted), true);
            soon.setGravity(Gravity.CENTER);
            action = soon;
        }
        card.addView(action);
        card.setAlpha(available ? 1f : 0.72f);
        if (available) {
            card.setOnClickListener(v -> {
                card.animate().scaleX(0.985f).scaleY(0.985f).setDuration(80).withEndAction(() -> {
                    card.animate().scaleX(1f).scaleY(1f).setDuration(130).start();
                    openRoomSetup("create", game);
                }).start();
            });
        } else {
            card.setOnClickListener(v -> Toast.makeText(this,
                    game + " is in development.", Toast.LENGTH_SHORT).show());
        }
        return card;
    }

    private View bottomNav(String active) {
        LinearLayout nav = row();
        nav.setBackgroundColor(color(R.color.panoti_surface));
        pad(nav, 7, 8, 7, 8);
        String[] labels = {"PLAY", "GAMES", "OFFLINE", "FRIENDS", "PROFILE"};
        int[] icons = {R.drawable.ic_home, R.drawable.ic_dice, R.drawable.ic_target, R.drawable.ic_group, R.drawable.ic_person};
        for (int i = 0; i < labels.length; i++) {
            final String destination = labels[i];
            boolean selected = destination.equals(active);
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);
            item.addView(Icons.view(this, icons[i], selected ? color(R.color.panoti_lime)
                    : color(R.color.panoti_muted), 22));
            TextView label = text(labels[i], 8, selected ? color(R.color.panoti_lime)
                    : color(R.color.panoti_muted), true);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-1, -2);
            labelParams.topMargin = dp(2);
            item.addView(label, labelParams);
            nav.addView(item, new LinearLayout.LayoutParams(0, dp(43), 1));
            item.setOnClickListener(v -> {
                if ("PLAY".equals(destination) || "GAMES".equals(destination)
                        || "OFFLINE".equals(destination)) showHome(destination);
                else showTab(destination);
            });
        }
        return nav;
    }

    private void showTab(String tab) {
        if ("PROFILE".equals(tab)) currentPage = tab;
        int bg = color(R.color.panoti_bg);
        LinearLayout root = column();
        root.setBackgroundColor(bg);
        LinearLayout content = column();
        pad(content, 23, 25, 23, 24);

        TextView brand = text("PANOTI.", 28, color(R.color.panoti_lime), true);
        content.addView(brand);
        TextView eyebrow = text("CAMPUS GAME CLUB  /  " + tab, 10,
                color(R.color.panoti_muted), true);
        LinearLayout.LayoutParams eyebrowParams = new LinearLayout.LayoutParams(-1, -2);
        eyebrowParams.topMargin = dp(38);
        content.addView(eyebrow, eyebrowParams);

        TextView title = text(tabTitle(tab), 34, color(R.color.panoti_text), true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(8);
        content.addView(title, titleParams);

        TextView description = text(tabDescription(tab), 13, color(R.color.panoti_muted), false);
        description.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(9);
        content.addView(description, descriptionParams);

        if ("FRIENDS".equals(tab) || "SCORES".equals(tab)) {
            Intent social = new Intent(this, SocialActivity.class);
            social.putExtra(SocialActivity.EXTRA_TAB, tab);
            startActivity(social);
            return;
        }
        if ("PROFILE".equals(tab)) {
            loadProfile(content);
        } else {
            LinearLayout empty = column();
            empty.setGravity(Gravity.CENTER);
            empty.setBackground(shape(color(R.color.panoti_surface), 0, 18));
            pad(empty, 20, 28, 20, 28);
            LinearLayout.LayoutParams emptyParams = new LinearLayout.LayoutParams(-1, -2);
            emptyParams.topMargin = dp(28);
            content.addView(empty, emptyParams);
            empty.addView(Icons.view(this, R.drawable.ic_star, color(R.color.panoti_lime), 30));
            TextView status = text("COMING IN THE NEXT UPDATE", 11,
                    color(R.color.panoti_lime), true);
            status.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
            statusParams.topMargin = dp(12);
            empty.addView(status, statusParams);
            TextView note = text("This section is being built. Your progress and data will appear here once the feature is ready.",
                    12, color(R.color.panoti_muted), false);
            note.setGravity(Gravity.CENTER);
            note.setLineSpacing(dp(3), 1f);
            LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(-1, -2);
            noteParams.topMargin = dp(8);
            empty.addView(note, noteParams);
        }

        View spacer = new View(this);
        content.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));
        ScrollView tabScroll = new ScrollView(this);
        tabScroll.addView(content);
        root.addView(tabScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(bottomNav(tab));
        setContentView(root);
    }

    private String tabTitle(String tab) {
        if ("FRIENDS".equals(tab)) return "YOUR CREW.";
        if ("SCORES".equals(tab)) return "THE LEADERBOARD.";
        return "PLAYER PROFILE.";
    }

    private String tabDescription(String tab) {
        if ("FRIENDS".equals(tab)) return "Find your people, build a squad, and invite them into your next room.";
        if ("SCORES".equals(tab)) return "The campus scoreboard. Titles are earned through play.";
        return "Your PANOTI identity, account details and sign-in controls.";
    }

    private void loadProfile(LinearLayout content) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        LinearLayout card = column();
        card.setBackground(shape(color(R.color.panoti_surface), 0, 18));
        pad(card, 17, 18, 17, 18);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(26);
        content.addView(card, cardParams);

        TextView name = text("LOADING PROFILE...", 19, color(R.color.panoti_text), true);
        card.addView(name);
        TextView email = text(user == null ? "" : user.getEmail(), 12,
                color(R.color.panoti_muted), false);
        LinearLayout.LayoutParams emailParams = new LinearLayout.LayoutParams(-1, -2);
        emailParams.topMargin = dp(6);
        card.addView(email, emailParams);

        if (user != null) {
            FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(snapshot -> {
                        String displayName = snapshot.getString("displayName");
                        name.setText(displayName == null || displayName.trim().isEmpty()
                                ? "PANOTI PLAYER" : displayName.toUpperCase(Locale.ROOT));
                    })
                    .addOnFailureListener(error -> name.setText("PANOTI PLAYER"));
        }

        TextView editProfile = text("EDIT DISPLAY NAME", 11, color(R.color.panoti_text), true);
        editProfile.setGravity(Gravity.CENTER);
        editProfile.setBackground(shape(color(R.color.panoti_surface_2), 0, 13));
        LinearLayout.LayoutParams editProfileParams = new LinearLayout.LayoutParams(-1, dp(46));
        editProfileParams.topMargin = dp(14);
        content.addView(editProfile, editProfileParams);
        editProfile.setOnClickListener(v -> {
            if (user == null) return;
            android.widget.EditText input = new android.widget.EditText(this);
            input.setSingleLine(true);
            input.setTextColor(color(R.color.panoti_text));
            input.setHintTextColor(color(R.color.panoti_muted));
            input.setHint("Your display name");
            input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(snapshot -> {
                        String currentName = snapshot.getString("displayName");
                        input.setText(currentName == null ? "" : currentName);
                        new android.app.AlertDialog.Builder(this)
                                .setTitle("EDIT PLAYER NAME")
                                .setView(input)
                                .setNegativeButton("CANCEL", null)
                                .setPositiveButton("SAVE", (dialog, which) -> {
                                    String updatedName = input.getText().toString().trim();
                                    if (updatedName.length() < 2 || updatedName.length() > 24) {
                                        Toast.makeText(this, "Use 2 to 24 characters.", Toast.LENGTH_LONG).show();
                                        return;
                                    }
                                    com.google.firebase.firestore.WriteBatch batch =
                                            FirebaseFirestore.getInstance().batch();
                                    batch.update(FirebaseFirestore.getInstance().collection("users").document(user.getUid()),
                                            "displayName", updatedName);
                                    batch.update(FirebaseFirestore.getInstance().collection("publicProfiles").document(user.getUid()),
                                            "displayName", updatedName);
                                    batch.commit().addOnSuccessListener(unused -> {
                                        name.setText(updatedName.toUpperCase(Locale.ROOT));
                                        Toast.makeText(this, "Player name updated.", Toast.LENGTH_SHORT).show();
                                    }).addOnFailureListener(error -> Toast.makeText(this,
                                            "Could not update your name: " + error.getLocalizedMessage(),
                                            Toast.LENGTH_LONG).show());
                                }).show();
                    }).addOnFailureListener(error -> Toast.makeText(this,
                            "Could not load your profile: " + error.getLocalizedMessage(),
                            Toast.LENGTH_LONG).show());
        });

        TextView privacy = text("PRIVACY, SAFETY & BETA TERMS", 11,
                color(R.color.panoti_lime), true);
        privacy.setGravity(Gravity.CENTER);
        privacy.setBackground(shape(color(R.color.panoti_surface_2), 0, 13));
        LinearLayout.LayoutParams privacyParams = new LinearLayout.LayoutParams(-1, dp(50));
        privacyParams.topMargin = dp(18);
        content.addView(privacy, privacyParams);
        privacy.setOnClickListener(v -> startActivity(new Intent(this, LegalActivity.class)));

        TextView signOut = text("SIGN OUT", 12, color(R.color.panoti_text), true);
        signOut.setGravity(Gravity.CENTER);
        signOut.setBackground(shape(color(R.color.panoti_surface_2), 0, 13));
        LinearLayout.LayoutParams signOutParams = new LinearLayout.LayoutParams(-1, dp(50));
        signOutParams.topMargin = dp(14);
        content.addView(signOut, signOutParams);
        signOut.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(this, AuthActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void openRoomSetup(String mode, String game) {
        Intent intent = new Intent(this, RoomSetupActivity.class);
        intent.putExtra(RoomSetupActivity.EXTRA_MODE, mode);
        if (game != null) intent.putExtra(RoomSetupActivity.EXTRA_GAME_TYPE, game);
        startActivity(intent);
    }
}