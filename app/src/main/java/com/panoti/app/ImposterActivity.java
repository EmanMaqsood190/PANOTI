package com.panoti.app;

import java.util.Locale;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ImposterActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID = "imposter_room_id";
    public static final String EXTRA_JOIN_CODE = "imposter_join_code";

    private static final String[][] WORD_PAIRS = {
            {"PIZZA", "BURGER"}, {"BEACH", "POOL"}, {"AIRPORT", "TRAIN STATION"},
            {"COFFEE", "TEA"}, {"MOVIE", "TV SHOW"}, {"FOOTBALL", "BASKETBALL"},
            {"LIBRARY", "BOOKSTORE"}, {"PILLOW", "BLANKET"}, {"RAIN", "SNOW"},
            {"PENCIL", "PEN"}, {"MOUNTAIN", "HILL"}, {"DOCTOR", "NURSE"},
            {"BIRYANI", "PULAO"}, {"CRICKET", "FOOTBALL"}, {"LAPTOP", "TABLET"}
    };

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final SecureRandom random = new SecureRandom();
    private final List<Map<String, Object>> members = new ArrayList<>();
    private final List<ListenerRegistration> registrations = new ArrayList<>();

    private String roomId;
    private String currentUid;
    private String hostUid;
    private String phase = "WAITING";
    private String role = "";
    private String secretWord = "";
    private String winner = "";
    private String eliminatedUid = "";
    private String imposterUid = "";
    private int round;
    private int votesSubmitted;
    private int playerCount;
    private boolean voteSent;
    private boolean rendering;
    private final Set<Integer> awardedRounds = new HashSet<>();
    private ListenerRegistration hostVotesRegistration;

    private LinearLayout content;
    private TextView phaseLabel;
    private TextView roleCard;
    private TextView actionHint;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int id) {
        return WorldTheme.colorForGame(this, id, getIntent().getStringExtra(WorldTheme.EXTRA_GAME_TYPE));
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
        setTheme(WorldTheme.themeForGame(getIntent().getStringExtra(WorldTheme.EXTRA_GAME_TYPE)));
        super.onCreate(state);
        roomId = getIntent().getStringExtra(EXTRA_ROOM_ID);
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
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(color(R.color.panoti_bg));
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(26), dp(22), dp(34));

        TextView back = text("ROOM LOBBY", 12, color(R.color.panoti_lime), true);Icons.start(back, R.drawable.ic_arrow_back, color(R.color.panoti_lime), 16);
        content.addView(back);
        back.setOnClickListener(v -> finish());

        TextView brand = text("PANOTI.", 27, color(R.color.panoti_lime), true);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-1, -2);
        brandParams.topMargin = dp(22);
        content.addView(brand, brandParams);

        TextView eyebrow = text("SOCIAL DEDUCTION  /  LIVE ROUND", 10,
                color(R.color.panoti_muted), true);
        LinearLayout.LayoutParams eyebrowParams = new LinearLayout.LayoutParams(-1, -2);
        eyebrowParams.topMargin = dp(25);
        content.addView(eyebrow, eyebrowParams);

        TextView title = text("IMPOSTER", 36, color(R.color.panoti_text), true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(5);
        content.addView(title, titleParams);

        phaseLabel = text("WAITING FOR HOST", 11, color(R.color.panoti_cyan), true);
        LinearLayout.LayoutParams phaseParams = new LinearLayout.LayoutParams(-1, -2);
        phaseParams.topMargin = dp(7);
        content.addView(phaseLabel, phaseParams);

        roleCard = text("Your secret role will appear here.", 21,
                color(R.color.panoti_text), true);
        roleCard.setGravity(Gravity.CENTER);
        roleCard.setPadding(dp(18), dp(30), dp(18), dp(30));
        roleCard.setBackground(shape(color(R.color.panoti_surface), 18,
                color(R.color.panoti_purple)));
        LinearLayout.LayoutParams roleParams = new LinearLayout.LayoutParams(-1, -2);
        roleParams.topMargin = dp(22);
        content.addView(roleCard, roleParams);

        actionHint = text("The host moderates. Players keep their roles secret.", 13,
                color(R.color.panoti_muted), false);
        actionHint.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(13);
        content.addView(actionHint, hintParams);

        scroll.addView(content);
        setContentView(scroll);
    }

    private void listenForGame() {
        com.google.firebase.firestore.DocumentReference roomRef =
                db.collection("rooms").document(roomId);
        registrations.add(roomRef.addSnapshotListener((snapshot, error) -> {
            if (error != null) { toast(error.getLocalizedMessage()); return; }
            if (snapshot == null || !snapshot.exists()) {
                toast("This room is no longer available.");
                finish();
                return;
            }
            hostUid = snapshot.getString("hostUid");
            if (isHost() && hostVotesRegistration == null) listenForHostVotes();
            Map<String, Object> state = (Map<String, Object>) snapshot.get("gameState");
            if (state != null) {
                phase = string(state.get("phase"), "WAITING");
                round = number(state.get("round"));
                playerCount = number(state.get("playerCount"));
                winner = string(state.get("winner"), "");
                eliminatedUid = string(state.get("eliminatedUid"), "");
                imposterUid = string(state.get("imposterUid"), "");
            } else {
                phase = "WAITING";
            }
            renderState();
        }));

        registrations.add(roomRef.collection("private").document(currentUid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) { toast(error.getLocalizedMessage()); return; }
                    if (snapshot != null && snapshot.exists()) {
                        role = string(snapshot.get("role"), "");
                        secretWord = string(snapshot.get("secretWord"), "");
                    } else {
                        role = "";
                        secretWord = "";
                    }
                    renderState();
                }));

        registrations.add(roomRef.collection("members").addSnapshotListener((snapshots, error) -> {
            if (error != null) { toast(error.getLocalizedMessage()); return; }
            members.clear();
            if (snapshots != null) {
                for (DocumentSnapshot document : snapshots.getDocuments()) {
                    Map<String, Object> member = new HashMap<>(document.getData());
                    member.put("_uid", document.getId());
                    members.add(member);
                }
            }
            if (!"WAITING".equals(phase)) playerCount = activePlayers().size();
            renderState();
        }));

        registrations.add(roomRef.collection("votes").document(currentUid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error == null) {
                        voteSent = snapshot != null && snapshot.exists();
                        renderState();
                    }
                }));
    }

    private void listenForHostVotes() {
        hostVotesRegistration = db.collection("rooms").document(roomId).collection("votes")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        toast(error.getLocalizedMessage());
                        return;
                    }
                    votesSubmitted = snapshots == null ? 0 : snapshots.size();
                    renderState();
                });
    }

    private int number(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private String string(Object value, String fallback) {
        return value == null ? fallback : String.valueOf(value);
    }

    private boolean isHost() {
        return currentUid != null && currentUid.equals(hostUid);
    }

    private List<Map<String, Object>> activePlayers() {
        List<Map<String, Object>> players = new ArrayList<>();
        for (Map<String, Object> member : members) {
            if (!string(member.get("_uid"), "").equals(hostUid)) players.add(member);
        }
        return players;
    }

    private void renderState() {
        if (content == null || rendering) return;
        rendering = true;
        phaseLabel.setText("ROUND " + Math.max(1, round) + "  /  " + phase.replace('_', ' '));
        if (isHost()) {
            roleCard.setText("YOU ARE THE HOST\n\nGame moderator. You do not receive a secret role or vote.");
        } else if ("IMPOSTER".equals(role)) {
            roleCard.setText("YOU ARE THE IMPOSTER\n\nBlend in. You have no secret word.");
        } else if ("CREW".equals(role) && !secretWord.isEmpty()) {
            roleCard.setText("YOUR SECRET WORD\n\n" + secretWord);
        } else {
            roleCard.setText("YOUR ROLE IS HIDDEN\n\nThe host has not started the round yet.");
        }

        actionHint.setText("Players: " + activePlayers().size() + "   •   Votes: " +
                (isHost() ? votesSubmitted + "/" + playerCount : voteSent ? "SUBMITTED" : "NOT OPEN"));
        while (content.getChildCount() > 7) content.removeViewAt(7);

        if ("WAITING".equals(phase)) {
            addHint(isHost()
                    ? "You are the moderator. Start a round when at least three other players have joined."
                    : "The host is preparing the round. Keep your role private once it appears.");
            if (isHost()) addAction("START ROUND", this::startRound);
        } else if ("DISCUSSION".equals(phase)) {
            addHint("Take turns describing your word without saying it. The imposter must bluff. The host opens voting when the crew is ready.");
            if (isHost()) addAction("OPEN VOTING", this::openVoting);
        } else if ("VOTING".equals(phase)) {
            addHint(voteSent ? "Your vote is locked. Wait for the other players." :
                    "Choose the player you think is the imposter. Your vote cannot be changed.");
            if (!isHost() && !voteSent) {
                for (Map<String, Object> member : activePlayers()) {
                    String uid = string(member.get("_uid"), "");
                    if (!uid.equals(currentUid)) {
                        String name = string(member.get("displayName"), "PLAYER");
                        addVoteButton(uid, name);
                    }
                }
            }
            if (isHost()) {
                TextView resolve = addActionView("RESOLVE VOTES  (" + votesSubmitted + "/" + playerCount + ")");
                resolve.setEnabled(playerCount > 0 && votesSubmitted == playerCount);
                resolve.setAlpha(resolve.isEnabled() ? 1f : 0.45f);
                resolve.setOnClickListener(v -> resolveVotes());
            }
        } else if ("RESULT".equals(phase)) {
            String result = "CREW".equals(winner) ? "THE CREW WINS!" : "THE IMPOSTER WINS!";
            addHint(result + (eliminatedUid.isEmpty() ? "\nThe vote was tied." :
                    "\nEliminated: " + displayName(eliminatedUid)) +
                    (imposterUid.isEmpty() ? "" : "\nThe imposter was: " + displayName(imposterUid)));
            if (isHost()) addAction("PLAY ANOTHER ROUND", this::startRound);
            awardRoundXp();
        }
        rendering = false;
    }

    private void awardRoundXp() {
        if (isHost() || currentUid == null || role.isEmpty() || round <= 0
                || awardedRounds.contains(round)) return;
        int points = role.equals(winner) ? 25 : 5;
        awardedRounds.add(round);
        db.collection("publicProfiles").document(currentUid)
                .update("score", FieldValue.increment(points))
                .addOnFailureListener(error -> {
                    awardedRounds.remove(round);
                    toast("Your round score could not sync. " + error.getLocalizedMessage());
                });
    }

    private void startRound() {
        if (!isHost()) return;
        List<Map<String, Object>> players = activePlayers();
        if (players.size() < 3) {
            toast("Imposter needs at least three players plus the host moderator.");
            return;
        }
        int imposterIndex = random.nextInt(players.size());
        String crewWord = WORD_PAIRS[random.nextInt(WORD_PAIRS.length)][0];
        int nextRound = round + 1;
        WriteBatch batch = db.batch();
        com.google.firebase.firestore.CollectionReference votesRef =
                db.collection("rooms").document(roomId).collection("votes");
        votesRef.get().addOnSuccessListener(oldVotes -> {
            for (DocumentSnapshot vote : oldVotes.getDocuments()) batch.delete(vote.getReference());
            for (int i = 0; i < players.size(); i++) {
                String uid = string(players.get(i).get("_uid"), "");
                Map<String, Object> secret = new HashMap<>();
                secret.put("game", "IMPOSTER");
                secret.put("round", nextRound);
                secret.put("role", i == imposterIndex ? "IMPOSTER" : "CREW");
                secret.put("secretWord", i == imposterIndex ? "" : crewWord);
                secret.put("assignedAt", FieldValue.serverTimestamp());
                batch.set(db.collection("rooms").document(roomId).collection("private").document(uid), secret);
            }
            Map<String, Object> state = new HashMap<>();
            state.put("type", "IMPOSTER");
            state.put("phase", "DISCUSSION");
            state.put("round", nextRound);
            state.put("playerCount", players.size());
            state.put("votesSubmitted", 0);
            state.put("startedAt", FieldValue.serverTimestamp());
            batch.update(db.collection("rooms").document(roomId), "gameState", state);
            batch.commit().addOnSuccessListener(unused -> toast("Round " + nextRound + " is live."))
                    .addOnFailureListener(error -> toast(error.getLocalizedMessage()));
        }).addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private void openVoting() {
        if (!isHost() || !"DISCUSSION".equals(phase)) return;
        Map<String, Object> state = new HashMap<>();
        state.put("phase", "VOTING");
        state.put("type", "IMPOSTER");
        state.put("round", round);
        state.put("playerCount", activePlayers().size());
        state.put("votesSubmitted", 0);
        state.put("votingStartedAt", FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).update("gameState", state)
                .addOnSuccessListener(unused -> toast("Voting is open."))
                .addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private void addVoteButton(String uid, String name) {
        TextView button = text("VOTE  /  " + name.toUpperCase(Locale.ROOT), 13,
                color(R.color.panoti_text), true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(16), dp(17), dp(16), dp(17));
        button.setBackground(shape(color(R.color.panoti_surface), 14,
                color(R.color.panoti_purple)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(9);
        content.addView(button, params);
        button.setOnClickListener(v -> {
            button.setEnabled(false);
            Map<String, Object> vote = new HashMap<>();
            vote.put("voterUid", currentUid);
            vote.put("targetUid", uid);
            vote.put("createdAt", FieldValue.serverTimestamp());
            db.collection("rooms").document(roomId).collection("votes")
                    .document(currentUid).set(vote)
                    .addOnSuccessListener(unused -> toast("Vote submitted. You cannot change it."))
                    .addOnFailureListener(error -> {
                        button.setEnabled(true);
                        toast(error.getLocalizedMessage());
                    });
        });
    }

    private void resolveVotes() {
        if (!isHost()) return;
        db.collection("rooms").document(roomId).collection("votes").get()
                .addOnSuccessListener(votes -> {
                    List<Map<String, Object>> players = activePlayers();
                    if (votes.size() != players.size() || players.isEmpty()) {
                        toast("Wait until every player has voted.");
                        return;
                    }
                    Map<String, Integer> tally = new HashMap<>();
                    for (DocumentSnapshot vote : votes.getDocuments()) {
                        String target = vote.getString("targetUid");
                        if (target != null) tally.put(target, tally.containsKey(target)
                                ? tally.get(target) + 1 : 1);
                    }
                    String eliminated = "";
                    int highest = 0;
                    boolean tied = false;
                    for (Map.Entry<String, Integer> entry : tally.entrySet()) {
                        if (entry.getValue() > highest) {
                            highest = entry.getValue();
                            eliminated = entry.getKey();
                            tied = false;
                        } else if (entry.getValue() == highest) {
                            tied = true;
                        }
                    }
                    if (tied) eliminated = "";
                    final String eliminatedResult = eliminated;
                    final boolean tiedResult = tied;
                    db.collection("rooms").document(roomId).collection("private").get()
                            .addOnSuccessListener(secrets -> {
                                String imposter = "";
                                for (DocumentSnapshot secret : secrets.getDocuments()) {
                                    if ("IMPOSTER".equals(secret.getString("role"))
                                            && number(secret.get("round")) == round) {
                                        imposter = secret.getId();
                                        break;
                                    }
                                }
                                finishResolution(eliminatedResult, imposter, tiedResult);
                            }).addOnFailureListener(error -> toast(error.getLocalizedMessage()));
                }).addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private void finishResolution(String eliminated, String imposter, boolean tied) {
        String finalEliminated = eliminated;
        String finalImposter = imposter;
        boolean crewWon = !tied && !finalImposter.isEmpty() && finalEliminated.equals(finalImposter);
        Map<String, Object> state = new HashMap<>();
        state.put("type", "IMPOSTER");
        state.put("phase", "RESULT");
        state.put("round", round);
        state.put("playerCount", playerCount);
        state.put("votesSubmitted", votesSubmitted);
        state.put("eliminatedUid", finalEliminated);
        state.put("imposterUid", finalImposter);
        state.put("winner", crewWon ? "CREW" : "IMPOSTER");
        state.put("finishedAt", FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).update("gameState", state)
                .addOnSuccessListener(unused -> toast("Round complete."))
                .addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private String displayName(String uid) {
        for (Map<String, Object> member : members) {
            if (uid.equals(string(member.get("_uid"), ""))) {
                return string(member.get("displayName"), "Player");
            }
        }
        return "Unknown player";
    }

    private void addHint(String message) {
        TextView hint = text(message, 13, color(R.color.panoti_muted), false);
        hint.setLineSpacing(dp(3), 1f);
        hint.setPadding(dp(2), dp(16), dp(2), dp(10));
        content.addView(hint);
    }

    private TextView addActionView(String label) {
        TextView button = text(label, 13, color(R.color.panoti_bg), true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(16), dp(18), dp(16), dp(18));
        button.setBackground(shape(color(R.color.panoti_lime), 14, 0));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(10);
        content.addView(button, params);
        return button;
    }

    private void addAction(String label, Runnable action) {
        TextView button = addActionView(label);
        button.setOnClickListener(v -> action.run());
    }

    private void toast(String message) {
        Toast.makeText(this, message == null ? "PANOTI game update" : message,
                Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        for (ListenerRegistration registration : registrations) registration.remove();
        if (hostVotesRegistration != null) hostVotesRegistration.remove();
        super.onDestroy();
    }
}