package com.panoti.app;

import java.util.Locale;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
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
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.Query;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class RoomLobbyActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID = "room_id";
    public static final String EXTRA_JOIN_CODE = "join_code";
    private String roomId;
    private String joinCode;
    private LinearLayout memberList;
    private TextView gameTitle;
    private TextView status;
    private TextView roomNote;
    private TextView startButton;
    private TextView leaveButton;
    private TextView reportsButton;
    private TextView historyButton;
    private boolean isHost;
    private ListenerRegistration registration;
    private boolean gameOpened;

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private int color(int id) { return ContextCompat.getColor(this, id); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        roomId = getIntent().getStringExtra(EXTRA_ROOM_ID);
        joinCode = getIntent().getStringExtra(EXTRA_JOIN_CODE);
        if (roomId == null || joinCode == null) {
            finish();
            return;
        }
        render();
        registration = new RoomRepository().listen(roomId, new RoomRepository.RoomListener() {
            @Override public void onRoomUpdated(Map<String, Object> room, List<Map<String, Object>> members) {
                runOnUiThread(() -> updateRoom(room, members));
            }
            @Override public void onError(Exception error) {
                runOnUiThread(() -> Toast.makeText(RoomLobbyActivity.this,
                        error.getLocalizedMessage() == null ? "Unable to refresh room." : error.getLocalizedMessage(),
                        Toast.LENGTH_LONG).show());
            }
        });
    }

    private GradientDrawable rounded(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView text(String value, int size, int tint, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(tint);
        t.setTypeface(Typeface.create("sans-serif-condensed", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private void render() {
        int bg = color(R.color.panoti_bg);
        int surface = color(R.color.panoti_surface);
        int lime = color(R.color.panoti_lime);
        int white = color(R.color.panoti_text);
        int muted = color(R.color.panoti_muted);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(30), dp(24), dp(26));

        TextView brand = text("PANOTI.", 28, lime, true);
        content.addView(brand);
        TextView eyebrow = text("MULTIPLAYER  /  ROOM LOBBY", 10, muted, true);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = dp(35);
        content.addView(eyebrow, ep);
        gameTitle = text("YOUR CREW IS ASSEMBLING.", 27, white, true);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
        gp.topMargin = dp(8);
        content.addView(gameTitle, gp);
        status = text("WAITING FOR PLAYERS", 11, lime, true);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = dp(9);
        content.addView(status, stp);
        roomNote = text("", 11, muted, false);
        roomNote.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(-1, -2);
        noteParams.topMargin = dp(9);
        content.addView(roomNote, noteParams);
        roomNote.setVisibility(android.view.View.GONE);

        LinearLayout codeCard = new LinearLayout(this);
        codeCard.setOrientation(LinearLayout.VERTICAL);
        codeCard.setGravity(Gravity.CENTER);
        codeCard.setBackground(rounded(surface, 0, 18));
        codeCard.setPadding(dp(18), dp(22), dp(18), dp(22));
        LinearLayout.LayoutParams ccp = new LinearLayout.LayoutParams(-1, -2);
        ccp.topMargin = dp(24);
        content.addView(codeCard, ccp);
        codeCard.addView(text("SHARE THIS ROOM CODE", 10, muted, true));
        TextView code = text(joinCode, 34, lime, true);
        code.setGravity(Gravity.CENTER);
        code.setLetterSpacing(0.2f);
        LinearLayout.LayoutParams codeParams = new LinearLayout.LayoutParams(-1, -2);
        codeParams.topMargin = dp(8);
        codeCard.addView(code, codeParams);
        TextView copy = text("TAP TO COPY", 10, white, true);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(-1, -2);
        copyParams.topMargin = dp(9);
        codeCard.addView(copy, copyParams);
        codeCard.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("PANOTI room code", joinCode));
            Toast.makeText(this, "Room code copied.", Toast.LENGTH_SHORT).show();
        });

        TextView membersHeading = text("PLAYERS IN THIS ROOM", 12, muted, true);
        LinearLayout.LayoutParams mhp = new LinearLayout.LayoutParams(-1, -2);
        mhp.topMargin = dp(28);
        content.addView(membersHeading, mhp);
        memberList = new LinearLayout(this);
        memberList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
        mlp.topMargin = dp(12);
        content.addView(memberList, mlp);

        TextView note = text("The host can share the code with friends. Everyone who joins appears here live.", 12, muted, false);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(22);
        content.addView(note, np);

        TextView chatButton = text("OPEN CREW CHAT  /  LIVE MESSAGES", 12, lime, true);
        chatButton.setGravity(Gravity.CENTER);
        chatButton.setBackground(rounded(surface, color(R.color.panoti_surface_2), 14));
        LinearLayout.LayoutParams chatParams = new LinearLayout.LayoutParams(-1, dp(48));
        chatParams.topMargin = dp(18);
        content.addView(chatButton, chatParams);
        chatButton.setOnClickListener(v -> {
            Intent chat = new Intent(this, RoomChatActivity.class);
            chat.putExtra(RoomChatActivity.EXTRA_ROOM_ID, roomId);
            startActivity(chat);
        });
        reportsButton = text("REVIEW PLAYER REPORTS", 11, color(R.color.panoti_cyan), true);
        reportsButton.setGravity(Gravity.CENTER);
        reportsButton.setBackground(rounded(surface, color(R.color.panoti_cyan), 14));
        LinearLayout.LayoutParams reportsParams = new LinearLayout.LayoutParams(-1, dp(46));
        reportsParams.topMargin = dp(8);
        content.addView(reportsButton, reportsParams);
        reportsButton.setVisibility(android.view.View.GONE);
        reportsButton.setOnClickListener(v -> reviewReports());
        historyButton = text("MODERATION HISTORY", 11, color(R.color.panoti_text), true);
        historyButton.setGravity(Gravity.CENTER);
        historyButton.setBackground(rounded(surface, color(R.color.panoti_surface_2), 14));
        LinearLayout.LayoutParams historyParams = new LinearLayout.LayoutParams(-1, dp(44));
        historyParams.topMargin = dp(8);
        content.addView(historyButton, historyParams);
        historyButton.setVisibility(android.view.View.GONE);
        historyButton.setOnClickListener(v -> showModerationHistory());

        startButton = text("START GAME", 13, bg, true);
        startButton.setGravity(Gravity.CENTER);
        startButton.setBackground(rounded(lime, 0, 14));
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(-1, dp(52));
        startParams.topMargin = dp(22);
        content.addView(startButton, startParams);
        startButton.setOnClickListener(v -> {
            startButton.setEnabled(false);
            startButton.setText("STARTING...");
            new RoomRepository().startRoom(roomId, new RoomRepository.RoomCallback() {
                @Override public void onSuccess(String ignoredId, String ignoredCode) {
                    Toast.makeText(RoomLobbyActivity.this, "Game room started.", Toast.LENGTH_SHORT).show();
                }
                @Override public void onError(Exception error) {
                    startButton.setEnabled(true);
                    startButton.setText("START GAME");
                    Toast.makeText(RoomLobbyActivity.this,
                            error.getLocalizedMessage() == null ? "Could not start room." : error.getLocalizedMessage(),
                            Toast.LENGTH_LONG).show();
                }
            });
        });

        leaveButton = text("LEAVE ROOM", 12, white, true);
        leaveButton.setGravity(Gravity.CENTER);
        leaveButton.setBackground(rounded(surface, 0, 14));
        LinearLayout.LayoutParams leaveParams = new LinearLayout.LayoutParams(-1, dp(48));
        leaveParams.topMargin = dp(10);
        content.addView(leaveButton, leaveParams);
        leaveButton.setOnClickListener(v -> {
            leaveButton.setEnabled(false);
            new RoomRepository().leaveRoom(roomId, new RoomRepository.RoomCallback() {
                @Override public void onSuccess(String ignoredId, String ignoredCode) {
                    Toast.makeText(RoomLobbyActivity.this, "You left the room.", Toast.LENGTH_SHORT).show();
                    finish();
                }
                @Override public void onError(Exception error) {
                    leaveButton.setEnabled(true);
                    Toast.makeText(RoomLobbyActivity.this,
                            error.getLocalizedMessage() == null ? "Could not leave room." : error.getLocalizedMessage(),
                            Toast.LENGTH_LONG).show();
                }
            });
        });

        TextView back = text("BACK TO HOME", 12, lime, true);Icons.start(back, R.drawable.ic_arrow_back, lime, 16);
        back.setGravity(Gravity.CENTER);
        back.setBackground(rounded(surface, 0, 14));
        back.setPadding(dp(12), dp(16), dp(12), dp(16));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(28);
        content.addView(back, bp);
        back.setOnClickListener(v -> finish());

        scroll.addView(content);
        root.addView(scroll);
        setContentView(root);
    }


    private void logModerationEvent(String action, String targetUid, String targetName) {
        String actorUid = FirebaseAuth.getInstance().getUid();
        if (actorUid == null || !isHost) return;
        Map<String, Object> event = new HashMap<>();
        event.put("actorUid", actorUid);
        event.put("action", action);
        event.put("targetUid", targetUid == null ? "" : targetUid);
        event.put("targetName", targetName == null ? "" : targetName);
        event.put("createdAt", FieldValue.serverTimestamp());
        FirebaseFirestore.getInstance().collection("rooms").document(roomId)
                .collection("moderationEvents").add(event)
                .addOnFailureListener(error -> Toast.makeText(this,
                        "Action completed, but audit entry could not be saved: " + error.getLocalizedMessage(),
                        Toast.LENGTH_LONG).show());
    }

    private void showModerationHistory() {
        if (!isHost) return;
        FirebaseFirestore.getInstance().collection("rooms").document(roomId)
                .collection("moderationEvents").orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30).get().addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        new AlertDialog.Builder(this).setTitle("MODERATION HISTORY")
                                .setMessage("No moderation actions have been recorded yet.")
                                .setPositiveButton("CLOSE", null).show();
                        return;
                    }
                    StringBuilder history = new StringBuilder();
                    for (com.google.firebase.firestore.DocumentSnapshot event : snapshot.getDocuments()) {
                        String action = event.getString("action");
                        String target = event.getString("targetName");
                        com.google.firebase.Timestamp time = event.getTimestamp("createdAt");
                        history.append(action == null ? "ACTION" : action.replace('_', ' '))
                                .append("  /  ").append(target == null ? "Player" : target);
                        if (time != null) history.append("  /  ").append(
                                new java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault()).format(time.toDate()));
                        history.append("\n");
                    }
                    new AlertDialog.Builder(this).setTitle("MODERATION HISTORY / LAST 30")
                            .setMessage(history.toString())
                            .setPositiveButton("CLOSE", null).show();
                }).addOnFailureListener(error -> Toast.makeText(this,
                        "Could not load moderation history: " + error.getLocalizedMessage(),
                        Toast.LENGTH_LONG).show());
    }

    private void reviewReports() {
        if (!isHost) return;
        FirebaseFirestore.getInstance().collection("rooms").document(roomId).collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(25).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        new AlertDialog.Builder(this).setTitle("PLAYER REPORTS")
                                .setMessage("No reports have been submitted for this room.")
                                .setPositiveButton("CLOSE", null).show();
                        return;
                    }
                    String[] labels = new String[snapshot.size()];
                    List<com.google.firebase.firestore.DocumentSnapshot> reports = snapshot.getDocuments();
                    for (int i = 0; i < reports.size(); i++) {
                        com.google.firebase.firestore.DocumentSnapshot report = reports.get(i);
                        String reason = report.getString("reason");
                        String statusValue = report.getString("status");
                        labels[i] = (statusValue == null ? "OPEN" : statusValue) + "  /  "
                                + (reason == null ? "Player report" : reason);
                    }
                    new AlertDialog.Builder(this).setTitle("PLAYER REPORTS  /  TAP TO REVIEW")
                            .setItems(labels, (dialog, which) -> {
                                com.google.firebase.firestore.DocumentSnapshot report = reports.get(which);
                                if ("REVIEWED".equals(report.getString("status"))) {
                                    Toast.makeText(this, "This report is already reviewed.", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                report.getReference().update("status", "REVIEWED",
                                        "reviewedAt", FieldValue.serverTimestamp())
                                        .addOnSuccessListener(done -> { logModerationEvent("REPORT_REVIEWED", report.getString("reportedUid"), report.getString("reason")); Toast.makeText(this, "Report marked reviewed.", Toast.LENGTH_SHORT).show(); })
                                        .addOnFailureListener(error -> Toast.makeText(this, error.getLocalizedMessage(), Toast.LENGTH_LONG).show());
                            }).setNegativeButton("CLOSE", null).show();
                })
                .addOnFailureListener(error -> Toast.makeText(this,
                        "Could not load reports: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show());
    }

    private void updateRoom(Map<String, Object> room, List<Map<String, Object>> members) {
        String hostCheckUid = FirebaseAuth.getInstance().getCurrentUser() == null ? "" : FirebaseAuth.getInstance().getCurrentUser().getUid();
        isHost = hostCheckUid.equals(String.valueOf(room.get("hostUid")));
        if (reportsButton != null) reportsButton.setVisibility(isHost ? android.view.View.VISIBLE : android.view.View.GONE);
        if (historyButton != null) historyButton.setVisibility(isHost ? android.view.View.VISIBLE : android.view.View.GONE);
        Object game = room.get("gameType");
        if (game != null) {
            gameTitle.setText(String.valueOf(game).toUpperCase(Locale.ROOT) + " ROOM");
            boolean imposter = "Imposter".equalsIgnoreCase(String.valueOf(game));
            roomNote.setVisibility(imposter ? android.view.View.VISIBLE : android.view.View.GONE);
            if (imposter) roomNote.setText("HOST MODERATED  /  Host does not vote. Three additional players are required.");
        }
        Object roomStatus = room.get("status");
        String statusValue = String.valueOf(roomStatus == null ? "WAITING" : roomStatus);
        status.setText(statusValue.replace('_', ' '));
        if ("IN_PROGRESS".equals(statusValue) && !gameOpened) {
            String gameType = String.valueOf(room.get("gameType"));
            Intent gameIntent = null;
            if ("Imposter".equalsIgnoreCase(gameType)) {
                gameIntent = new Intent(this, ImposterActivity.class);
                gameIntent.putExtra(ImposterActivity.EXTRA_ROOM_ID, roomId);
                gameIntent.putExtra(ImposterActivity.EXTRA_JOIN_CODE, joinCode);
                gameIntent.putExtra(WorldTheme.EXTRA_GAME_TYPE, gameType);
            } else if ("Barf Pani".equalsIgnoreCase(gameType)) {
                gameIntent = new Intent(this, BarfPaniActivity.class);
                gameIntent.putExtra(BarfPaniActivity.EXTRA_ROOM_ID, roomId);
                gameIntent.putExtra(WorldTheme.EXTRA_GAME_TYPE, gameType);
            } else if ("Hide & Seek".equalsIgnoreCase(gameType)) {
                gameIntent = new Intent(this, HideSeekActivity.class);
                gameIntent.putExtra(HideSeekActivity.EXTRA_ROOM_ID, roomId);
                gameIntent.putExtra(WorldTheme.EXTRA_GAME_TYPE, gameType);
            } else if ("Mafia".equalsIgnoreCase(gameType)) {
                gameIntent = new Intent(this, MafiaActivity.class);
                gameIntent.putExtra(MafiaActivity.EXTRA_ROOM_ID, roomId);
                gameIntent.putExtra(WorldTheme.EXTRA_GAME_TYPE, gameType);
            } else if ("Ludo".equalsIgnoreCase(gameType)) {
                gameIntent = new Intent(this, LudoActivity.class);
                gameIntent.putExtra(LudoActivity.EXTRA_ROOM_ID, roomId);
                gameIntent.putExtra(WorldTheme.EXTRA_GAME_TYPE, gameType);
            }
            if (gameIntent != null) {
                gameOpened = true;
                startActivity(gameIntent);
            }
        }
        String currentUid = FirebaseAuth.getInstance().getCurrentUser() == null
                ? "" : FirebaseAuth.getInstance().getCurrentUser().getUid();
        boolean isHost = currentUid.equals(room.get("hostUid"));
        startButton.setVisibility(isHost ? android.view.View.VISIBLE : android.view.View.GONE);
        startButton.setEnabled(isHost && "WAITING".equals(statusValue));
        if ("IN_PROGRESS".equals(statusValue)) startButton.setText("GAME IN PROGRESS");
        else startButton.setText("START GAME");
        memberList.removeAllViews();
        if (members.isEmpty()) {
            memberList.addView(text("Waiting for the first player...", 13, color(R.color.panoti_muted), false));
            return;
        }
        for (Map<String, Object> member : members) {
            Object displayName = member.get("displayName");
            String name = String.valueOf(displayName == null ? "Player" : displayName);
            boolean host = "HOST".equals(member.get("role"));
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(15), dp(13), dp(15), dp(13));
            row.setBackground(rounded(color(R.color.panoti_surface), 0, 13));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.topMargin = dp(7);
            TextView initial = text(name.substring(0, 1).toUpperCase(Locale.ROOT), 16,
                    color(R.color.panoti_bg), true);
            initial.setGravity(Gravity.CENTER);
            initial.setBackground(rounded(color(R.color.panoti_lime), 0, 20));
            row.addView(initial, new LinearLayout.LayoutParams(dp(38), dp(38)));
            TextView player = text(name, 14, color(R.color.panoti_text), true);
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, -2, 1);
            pp.leftMargin = dp(12);
            row.addView(player, pp);
            if (host) {
                row.addView(text("HOST", 10, color(R.color.panoti_lime), true));
            } else if (isHost && "WAITING".equals(statusValue)) {
                String memberUid = String.valueOf(member.get("_uid"));
                boolean muted = Boolean.TRUE.equals(member.get("isMuted"));
                TextView mute = text(muted ? "UNMUTE" : "MUTE", 9,
                        color(R.color.panoti_cyan), true);
                LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-2, -2);
                mp.leftMargin = dp(8);
                row.addView(mute, mp);
                mute.setOnClickListener(v -> FirebaseFirestore.getInstance()
                        .collection("rooms").document(roomId).collection("members")
                        .document(memberUid).update("isMuted", !muted)
                        .addOnSuccessListener(unused -> logModerationEvent(muted ? "UNMUTE" : "MUTE", memberUid, name))
                        .addOnFailureListener(error -> Toast.makeText(this,
                                error.getLocalizedMessage(), Toast.LENGTH_LONG).show()));
                TextView kick = text("KICK", 9, 0xFFFF786F, true);
                LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-2, -2);
                kp.leftMargin = dp(10);
                row.addView(kick, kp);
                kick.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
                        .setTitle("Remove " + name + "?")
                        .setMessage("They will need a new room code to rejoin.")
                        .setNegativeButton("CANCEL", null)
                        .setPositiveButton("REMOVE", (dialog, which) ->
                                FirebaseFirestore.getInstance().collection("rooms").document(roomId)
                                        .collection("members").document(memberUid).delete()
                                        .addOnSuccessListener(unused -> logModerationEvent("KICK", memberUid, name))
                                        .addOnFailureListener(error -> Toast.makeText(this,
                                                error.getLocalizedMessage(), Toast.LENGTH_LONG).show()))
                        .show());
            }
            memberList.addView(row, rp);
        }
    }

    @Override protected void onDestroy() {
        if (registration != null) registration.remove();
        super.onDestroy();
    }
}
