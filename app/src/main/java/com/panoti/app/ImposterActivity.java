package com.panoti.app;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.functions.FirebaseFunctions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ImposterActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID = "imposter_room_id";
    public static final String EXTRA_JOIN_CODE = "imposter_join_code";

    private String roomId;
    private String joinCode;
    private String currentUid;
    private String hostUid;
    private String phase = "WAITING";
    private String role = "";
    private String secretWord = "";
    private String winner = "";
    private String eliminatedUid = "";
    private String imposterUid = "";
    private int votesSubmitted;
    private int playerCount;
    private boolean voteSent;
    private final List<Map<String, Object>> members = new ArrayList<>();
    private final List<ListenerRegistration> registrations = new ArrayList<>();
    private LinearLayout content;
    private TextView phaseLabel;
    private TextView roleCard;
    private TextView actionHint;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int id) {
        return ContextCompat.getColor(this, id);
    }

    private TextView text(String value, int size, int tint, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(tint);
        view.setTypeface(Typeface.create("sans-serif-condensed",
                bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        roomId = getIntent().getStringExtra(EXTRA_ROOM_ID);
        joinCode = getIntent().getStringExtra(EXTRA_JOIN_CODE);
        if (roomId == null || FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        renderShell();
        listenForGame();
    }

    private void renderShell() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(color(R.color.panoti_bg));
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(28), dp(22), dp(32));

        TextView back = text("←  ROOM LOBBY", 12, color(R.color.panoti_lime), true);
        content.addView(back);
        back.setOnClickListener(v -> finish());

        TextView brand = text("PANOTI.", 29, color(R.color.panoti_lime), true);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-1, -2);
        brandParams.topMargin = dp(28);
        content.addView(brand, brandParams);

        TextView title = text("IMPOSTER", 34, color(R.color.panoti_text), true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(8);
        content.addView(title, titleParams);

        phaseLabel = text("WAITING FOR HOST", 11, color(R.color.panoti_cyan), true);
        LinearLayout.LayoutParams phaseParams = new LinearLayout.LayoutParams(-1, -2);
        phaseParams.topMargin = dp(8);
        content.addView(phaseLabel, phaseParams);

        roleCard = text("Your secret role will appear here.", 20,
                color(R.color.panoti_text), true);
        roleCard.setGravity(Gravity.CENTER);
        roleCard.setPadding(dp(18), dp(28), dp(18), dp(28));
        roleCard.setBackground(shape(color(R.color.panoti_surface), 18,
                color(R.color.panoti_purple)));
        LinearLayout.LayoutParams roleParams = new LinearLayout.LayoutParams(-1, -2);
        roleParams.topMargin = dp(24);
        content.addView(roleCard, roleParams);

        actionHint = text("Stay alert. Discuss carefully. Find the imposter.", 13,
                color(R.color.panoti_muted), false);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(14);
        content.addView(actionHint, hintParams);

        scroll.addView(content);
        setContentView(scroll);
    }

    private void listenForGame() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        registrations.add(db.collection("rooms").document(roomId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) { toast(error.getLocalizedMessage()); return; }
                    if (snapshot == null || !snapshot.exists()) { toast("This room is no longer available."); finish(); return; }
                    hostUid = snapshot.getString("hostUid");
                    Map<String, Object> state = (Map<String, Object>) snapshot.get("gameState");
                    if (state != null) {
                        Object p = state.get("phase");
                        phase = p == null ? "WAITING" : String.valueOf(p);
                        votesSubmitted = number(state.get("votesSubmitted"));
                        playerCount = number(state.get("playerCount"));
                        winner = string(state.get("winner"));
                        eliminatedUid = string(state.get("eliminatedUid"));
                        imposterUid = string(state.get("imposterUid"));
                    }
                    renderState();
                }));
        registrations.add(db.collection("rooms").document(roomId).collection("private")
                .document(currentUid).addSnapshotListener((snapshot, error) -> {
                    if (error != null) { toast(error.getLocalizedMessage()); return; }
                    if (snapshot != null && snapshot.exists()) {
                        role = string(snapshot.get("role"));
                        secretWord = string(snapshot.get("secretWord"));
                        renderState();
                    }
                }));
        registrations.add(db.collection("rooms").document(roomId).collection("members")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { toast(error.getLocalizedMessage()); return; }
                    members.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot document : snapshots.getDocuments()) {
                            Map<String, Object> member = new HashMap<>(document.getData());
                            member.put("_uid", document.getId());
                            members.add(member);
                        }
                    }
                    renderState();
                }));
        registrations.add(db.collection("rooms").document(roomId).collection("votes")
                .document(currentUid).addSnapshotListener((snapshot, error) -> {
                    voteSent = snapshot != null && snapshot.exists();
                    renderState();
                }));
    }

    private int number(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private String string(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private boolean isHost() {
        return currentUid != null && currentUid.equals(hostUid);
    }

    private void renderState() {
        if (content == null) return;
        phaseLabel.setText(phase.replace('_', ' '));
        if ("IMPOSTER".equals(role)) {
            roleCard.setText("YOU ARE THE IMPOSTER\n\nBlend in. You have no secret word.");
        } else if ("CREW".equals(role) && !secretWord.isEmpty()) {
            roleCard.setText("YOUR SECRET WORD\n\n" + secretWord);
        } else {
            roleCard.setText("Your secret role will appear here.");
        }
        actionHint.setText("Players: " + members.size() + "   •   Votes: " + votesSubmitted + "/" +
                (playerCount > 0 ? playerCount : members.size()));

        while (content.getChildCount() > 6) content.removeViewAt(6);

        if ("WAITING".equals(phase)) {
            addHint("The host is preparing the round. Keep your secret role private.");
            if (isHost()) addAction("START ROUND", "startImposterRound");
        } else if ("DISCUSSION".equals(phase)) {
            addHint("Take turns describing your word without saying it. The imposter must bluff.");
            if (isHost()) addAction("OPEN VOTING", "openImposterVoting");
        } else if ("VOTING".equals(phase)) {
            addHint(voteSent ? "Your vote is locked. Wait for the others." :
                    "Choose the player you think is the imposter.");
            if (!voteSent) {
                for (Map<String, Object> member : members) {
                    String uid = string(member.get("_uid"));
                    if (!uid.equals(currentUid)) {
                        String name = string(member.get("displayName"));
                        addVoteButton(uid, name.isEmpty() ? "PLAYER" : name);
                    }
                }
            }
            if (isHost()) {
                TextView resolve = addActionView("RESOLVE VOTES (" + votesSubmitted + "/" + members.size() + ")");
                resolve.setEnabled(votesSubmitted == members.size() && members.size() > 0);
                resolve.setAlpha(resolve.isEnabled() ? 1f : 0.45f);
                resolve.setOnClickListener(v -> callFunction("resolveImposterVote"));
            }
        } else if ("RESULT".equals(phase)) {
            String result = "CREW".equals(winner) ? "THE CREW WINS!" : "THE IMPOSTER WINS!";
            addHint(result + (eliminatedUid.isEmpty() ? "\nThe vote was tied." :
                    "\nEliminated: " + displayName(eliminatedUid)) +
                    (imposterUid.isEmpty() ? "" : "\nThe imposter was: " + displayName(imposterUid)));
            if (isHost()) addAction("PLAY ANOTHER ROUND", "startImposterRound");
        }
    }

    private String displayName(String uid) {
        for (Map<String, Object> member : members) {
            if (uid.equals(string(member.get("_uid")))) return string(member.get("displayName"));
        }
        return "Unknown player";
    }

    private void addHint(String message) {
        TextView hint = text(message, 13, color(R.color.panoti_muted), false);
        hint.setPadding(dp(2), dp(18), dp(2), dp(12));
        content.addView(hint);
    }

    private TextView addActionView(String label) {
        TextView button = text(label, 13, color(R.color.panoti_bg), true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(16), dp(17), dp(16), dp(17));
        button.setBackground(shape(color(R.color.panoti_lime), 14, 0));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(10);
        content.addView(button, params);
        return button;
    }

    private void addAction(String label, String function) {
        TextView button = addActionView(label);
        button.setOnClickListener(v -> callFunction(function));
    }

    private void addVoteButton(String uid, String name) {
        TextView button = text("VOTE: " + name.toUpperCase(), 13,
                color(R.color.panoti_text), true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(16), dp(15), dp(16), dp(15));
        button.setBackground(shape(color(R.color.panoti_surface), 13,
                color(R.color.panoti_purple)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(8);
        content.addView(button, params);
        button.setOnClickListener(v -> {
            Map<String, Object> data = new HashMap<>();
            data.put("roomId", roomId);
            data.put("targetUid", uid);
            button.setEnabled(false);
            FirebaseFunctions.getInstance().getHttpsCallable("submitImposterVote")
                    .call(data).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            voteSent = true;
                            toast("Vote submitted.");
                            renderState();
                        } else {
                            button.setEnabled(true);
                            showTaskError(task.getException());
                        }
                    });
        });
    }

    private void callFunction(String name) {
        Map<String, Object> data = new HashMap<>();
        data.put("roomId", roomId);
        FirebaseFunctions.getInstance().getHttpsCallable(name).call(data)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        toast("Game updated.");
                    } else {
                        showTaskError(task.getException());
                    }
                });
    }

    private void showTaskError(Exception error) {
        String message = error == null ? "Something went wrong." : error.getLocalizedMessage();
        toast(message == null ? "Something went wrong." : message);
    }

    private void toast(String message) {
        Toast.makeText(this, message == null ? "PANOTI game update" : message,
                Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        for (ListenerRegistration registration : registrations) registration.remove();
        super.onDestroy();
    }
}
