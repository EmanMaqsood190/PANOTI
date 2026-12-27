package com.panoti.app;

import java.util.Locale;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.Timestamp;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BarfPaniActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID = "barfpani_room_id";
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final List<ListenerRegistration> registrations = new ArrayList<>();
    private final List<Map<String, Object>> members = new ArrayList<>();
    private String roomId;
    private String currentUid;
    private String hostUid;
    private LinearLayout list;
    private LinearLayout scoreList;
    private final Map<String,Object> roundScores=new HashMap<>();
    private final Map<String,Object> teamScores=new HashMap<>();
    private TextView countLabel;
    private TextView scanTagButton;
    private TextView timerLabel;
    private TextView startRoundButton;
    private CountDownTimer roundTimer;
    private long activeEndMillis=-1L;
    private String roundPhase="READY";
    private boolean finishingRound=false;
    private boolean unfreezingOwnFlag=false;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int id) {
        return WorldTheme.colorForGame(this, id, getIntent().getStringExtra(WorldTheme.EXTRA_GAME_TYPE));
    }

    private GradientDrawable shape(int fill, int stroke, int radius) {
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

    @Override protected void onCreate(Bundle state) {
        setTheme(WorldTheme.themeForGame(getIntent().getStringExtra(WorldTheme.EXTRA_GAME_TYPE)));
        super.onCreate(state);
        roomId = getIntent().getStringExtra(EXTRA_ROOM_ID);
        if (roomId == null || FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        render();
        listen();
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(color(R.color.panoti_bg));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(26), dp(22), dp(32));

        TextView back = text("ROOM LOBBY", 12, color(R.color.panoti_lime), true);Icons.start(back, R.drawable.ic_arrow_back, color(R.color.panoti_lime), 16);
        content.addView(back);
        back.setOnClickListener(v -> finish());

        TextView brand = text("PANOTI.", 27, color(R.color.panoti_lime), true);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(22);
        content.addView(brand, bp);

        TextView kicker = text("TEAM TAG  /  LIVE MATCH", 10, color(R.color.panoti_muted), true);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-1, -2);
        kp.topMargin = dp(26);
        content.addView(kicker, kp);

        TextView title = text("BARF PANI", 36, color(R.color.panoti_text), true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = dp(5);
        content.addView(title, tp);

        TextView subtitle = text("Freeze them. Free your team.", 13, color(R.color.panoti_muted), false);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = dp(5);
        content.addView(subtitle, stp);

        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setBackground(shape(color(R.color.panoti_surface), 0, 16));
        status.setPadding(dp(15), dp(16), dp(15), dp(16));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(22);
        content.addView(status, statusParams);
        countLabel = text("LOADING PLAYERS", 12, color(R.color.panoti_lime), true);
        status.addView(countLabel);

        TextView instruction = text("HOST MODERATOR  /  Use the controls to freeze and free players. QR tagging is a later upgrade.", 11,
                color(R.color.panoti_muted), false);
        instruction.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = dp(12);
        content.addView(instruction, ip);

        LinearLayout roundPanel = new LinearLayout(this);
        roundPanel.setOrientation(LinearLayout.VERTICAL);
        roundPanel.setPadding(dp(15), dp(15), dp(15), dp(15));
        roundPanel.setBackground(shape(color(R.color.panoti_surface), color(R.color.panoti_lime), 16));
        LinearLayout.LayoutParams roundPanelParams = new LinearLayout.LayoutParams(-1, -2);
        roundPanelParams.topMargin = dp(16);
        content.addView(roundPanel, roundPanelParams);
        TextView roundKicker = text("LIVE ROUND  /  THREE MINUTES", 10, color(R.color.panoti_muted), true);
        roundPanel.addView(roundKicker);
        timerLabel = text("READY TO PLAY", 27, color(R.color.panoti_lime), true);
        LinearLayout.LayoutParams timerParams = new LinearLayout.LayoutParams(-1, -2);
        timerParams.topMargin = dp(5);
        roundPanel.addView(timerLabel, timerParams);
        startRoundButton = text("START ROUND  /  03:00", 12, color(R.color.panoti_bg), true);
        startRoundButton.setGravity(Gravity.CENTER);
        startRoundButton.setPadding(dp(14), dp(15), dp(14), dp(15));
        startRoundButton.setBackground(shape(color(R.color.panoti_lime), 0, 12));
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(-1, -2);
        startParams.topMargin = dp(12);
        roundPanel.addView(startRoundButton, startParams);
        startRoundButton.setVisibility(android.view.View.GONE);
        startRoundButton.setOnClickListener(v -> startRound());

        TextView qrHeading = text("YOUR PLAYER TAG  /  SHOW THIS TO THE HOST", 10,
                color(R.color.panoti_cyan), true);
        LinearLayout.LayoutParams qhp = new LinearLayout.LayoutParams(-1, -2);
        qhp.topMargin = dp(22);
        content.addView(qrHeading, qhp);
        ImageView myQr = new ImageView(this);
        myQr.setImageBitmap(QrCodeUtil.create("PANOTI:BARF:" + roomId + ":" + currentUid, dp(190)));
        myQr.setBackground(shape(0xFFFFFFFF, 0, 16));
        myQr.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams qrp = new LinearLayout.LayoutParams(dp(206), dp(206));
        qrp.gravity = Gravity.CENTER_HORIZONTAL;
        qrp.topMargin = dp(10);
        content.addView(myQr, qrp);

        TextView section = text("PLAYERS ON THE FIELD", 11, color(R.color.panoti_text), true);
        LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(-1, -2);
        sectionParams.topMargin = dp(28);
        content.addView(section, sectionParams);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(-1, -2);
        listParams.topMargin = dp(10);
        content.addView(list, listParams);
        TextView scoreHeading = text("ROUND SCOREBOARD", 10, color(R.color.panoti_cyan), true);
        LinearLayout.LayoutParams scoreHeadingParams = new LinearLayout.LayoutParams(-1, -2);
        scoreHeadingParams.topMargin = dp(24);
        content.addView(scoreHeading, scoreHeadingParams);
        scoreList = new LinearLayout(this);
        scoreList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams scoreListParams = new LinearLayout.LayoutParams(-1, -2);
        scoreListParams.topMargin = dp(8);
        content.addView(scoreList, scoreListParams);
        scanTagButton = text("SCAN PLAYER QR  /  TAG", 12, color(R.color.panoti_bg), true);
        scanTagButton.setGravity(Gravity.CENTER);
        scanTagButton.setBackground(shape(color(R.color.panoti_lime), 0, 13));
        LinearLayout.LayoutParams scanParams = new LinearLayout.LayoutParams(-1, dp(50));
        scanParams.topMargin = dp(16);
        content.addView(scanTagButton, scanParams);
        scanTagButton.setVisibility(android.view.View.GONE);
        scanTagButton.setOnClickListener(v -> scanPlayerTag());

        scroll.addView(content);
        setContentView(scroll);
    }

    private void listen() {
        com.google.firebase.firestore.DocumentReference room = db.collection("rooms").document(roomId);
        registrations.add(room.addSnapshotListener((snapshot, error) -> {
            if (error != null) { toast(error.getLocalizedMessage()); return; }
            if (snapshot == null || !snapshot.exists()) { finish(); return; }
            hostUid = snapshot.getString("hostUid");
            Object state = snapshot.get("gameState");
            handleRoundState(state instanceof Map ? (Map<String,Object>) state : null);
            renderMembers();
            releaseOwnFrozenFlag();
        }));
        registrations.add(room.collection("members").addSnapshotListener((snapshots, error) -> {
            if (error != null) { toast(error.getLocalizedMessage()); return; }
            members.clear();
            if (snapshots != null) {
                for (DocumentSnapshot document : snapshots.getDocuments()) {
                    Map<String, Object> member = new HashMap<>(document.getData());
                    member.put("_uid", document.getId());
                    members.add(member);
                }
            }
            renderMembers();
            releaseOwnFrozenFlag();
        }));
    }

    private void renderMembers() {
        if (list == null) return;
        if (scanTagButton != null) scanTagButton.setVisibility(isHost() && "RUNNING".equals(roundPhase) ? android.view.View.VISIBLE : android.view.View.GONE);
        if (startRoundButton != null) startRoundButton.setVisibility(isHost() && !"RUNNING".equals(roundPhase) && !"FINISHING".equals(roundPhase) ? android.view.View.VISIBLE : android.view.View.GONE);
        list.removeAllViews();
        int frozen = 0;
        int players = 0;
        for (Map<String, Object> member : members) {
            String uid = String.valueOf(member.get("_uid"));
            if (uid.equals(hostUid)) continue;
            players++;
            boolean isFrozen = Boolean.TRUE.equals(member.get("isFrozen"));
            if (isFrozen) frozen++;
            String name = String.valueOf(member.get("displayName") == null ? "Player" : member.get("displayName"));

            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(shape(color(R.color.panoti_surface), isFrozen
                    ? color(R.color.panoti_purple) : color(R.color.panoti_surface_2), 15));
            card.setPadding(dp(13), dp(12), dp(13), dp(12));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            cp.topMargin = dp(8);
            list.addView(card, cp);

            TextView avatar = text(name.substring(0, 1).toUpperCase(Locale.ROOT), 15,
                    color(R.color.panoti_bg), true);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(shape(isFrozen ? color(R.color.panoti_purple)
                    : color(R.color.panoti_lime), 0, 22));
            card.addView(avatar, new LinearLayout.LayoutParams(dp(38), dp(38)));

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, -2, 1);
            infoParams.leftMargin = dp(11);
            card.addView(info, infoParams);
            info.addView(text(name, 14, color(R.color.panoti_text), true));
            TextView state = text(isFrozen ? "FROZEN" : "IN PLAY", 9,
                    isFrozen ? color(R.color.panoti_purple) : color(R.color.panoti_lime), true);
            LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(-1, -2);
            stateParams.topMargin = dp(3);
            info.addView(state, stateParams);

            if (isHost() && "RUNNING".equals(roundPhase)) {
                TextView action = text(isFrozen ? "FREE" : "FREEZE", 10,
                        color(R.color.panoti_bg), true);
                action.setGravity(Gravity.CENTER);
                action.setPadding(dp(12), dp(11), dp(12), dp(11));
                action.setBackground(shape(isFrozen ? color(R.color.panoti_cyan)
                        : color(R.color.panoti_lime), 0, 11));
                card.addView(action);
                action.setOnClickListener(v -> setFrozen(uid, !isFrozen));
            }
        }
        countLabel.setText(frozen + " FROZEN   /   " + players + " PLAYERS");
        if (players == 0) list.addView(text("Waiting for players...", 12,
                color(R.color.panoti_muted), false));
        renderScoreboard();
    }

    private void renderScoreboard() {
        if (scoreList == null) return;
        scoreList.removeAllViews();
        if (!"FINISHED".equals(roundPhase) || roundScores.isEmpty()) {
            scoreList.addView(text("Teams are balanced automatically when a round starts.", 11,
                    color(R.color.panoti_muted), false));
            return;
        }
        for (String team : new String[]{"A", "B"}) {
            Object points = teamScores.get(team);
            TextView teamRow = text("TEAM " + team + "   /   " + String.valueOf(points == null ? 0 : points) + " PTS",
                    13, "A".equals(team) ? color(R.color.panoti_cyan) : color(R.color.panoti_purple), true);
            teamRow.setPadding(dp(12), dp(13), dp(12), dp(13));
            teamRow.setBackground(shape(color(R.color.panoti_surface_2), 0, 11));
            LinearLayout.LayoutParams teamParams = new LinearLayout.LayoutParams(-1, -2);
            teamParams.topMargin = dp(5);
            scoreList.addView(teamRow, teamParams);
        }
        for (Map<String,Object> member : members) {
            String playerUid=String.valueOf(member.get("_uid"));
            if (playerUid.equals(hostUid)) continue;
            Object points=roundScores.get(playerUid);
            String name=String.valueOf(member.get("displayName")==null?"Player":member.get("displayName"));
            String team=String.valueOf(member.get("team")==null?"—":member.get("team"));
            TextView row=text("TEAM "+team+"  /  "+name.toUpperCase(Locale.ROOT)+"   /   "+String.valueOf(points==null?0:points)+" PTS",
                    12,color(R.color.panoti_text),true);
            row.setPadding(dp(12),dp(12),dp(12),dp(12));
            row.setBackground(shape(color(R.color.panoti_surface),0,11));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.topMargin=dp(5);scoreList.addView(row,params);
        }
    }

    private void scanPlayerTag() {
        if (!isHost() || !"RUNNING".equals(roundPhase)) { toast("Start a round before tagging players."); return; }
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build();
        GmsBarcodeScanning.getClient(this, options).startScan()
                .addOnSuccessListener(barcode -> {
                    String raw = barcode.getRawValue();
                    String prefix = "PANOTI:BARF:" + roomId + ":";
                    if (raw == null || !raw.startsWith(prefix)) {
                        toast("That QR tag belongs to another room or game.");
                        return;
                    }
                    String targetUid = raw.substring(prefix.length());
                    boolean exists = false;
                    for (Map<String, Object> member : members) {
                        if (targetUid.equals(String.valueOf(member.get("_uid")))) exists = true;
                    }
                    if (!exists || targetUid.equals(hostUid)) {
                        toast("That player is not in this match.");
                        return;
                    }
                    setFrozen(targetUid, true);
                })
                .addOnCanceledListener(() -> toast("Scan cancelled."))
                .addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private void handleRoundState(Map<String,Object> state) {
        if (state == null || !"BARF_PANI".equals(state.get("type"))) {
            roundPhase = "READY";
            activeEndMillis = -1L;
            if (roundTimer != null) { roundTimer.cancel(); roundTimer = null; }
            if (timerLabel != null) timerLabel.setText("READY TO PLAY");
            if (startRoundButton != null) startRoundButton.setText("START ROUND  /  03:00");
            return;
        }
        String nextPhase = String.valueOf(state.get("phase"));
        roundPhase = nextPhase;
        if ("FINISHED".equals(nextPhase)) {
            finishingRound = false;
            if (roundTimer != null) { roundTimer.cancel(); roundTimer = null; }
            activeEndMillis = -1L;
            roundScores.clear();
            Object scoresValue = state.get("scores");
            if (scoresValue instanceof Map) roundScores.putAll((Map<String,Object>) scoresValue);
            teamScores.clear();
            Object teamScoreValue = state.get("teamScores");
            if (teamScoreValue instanceof Map) teamScores.putAll((Map<String,Object>) teamScoreValue);
            if (timerLabel != null) {
                Object survivors = state.get("survivorCount");
                Object frozen = state.get("frozenCount");
                timerLabel.setText("ROUND COMPLETE");
                countLabel.setText(String.valueOf(survivors == null ? 0 : survivors)
                        + " SURVIVED   /   " + String.valueOf(frozen == null ? 0 : frozen) + " FROZEN");
            }
            releaseOwnFrozenFlag();
            renderMembers();
            if (startRoundButton != null) startRoundButton.setText("PLAY AGAIN  /  03:00");
            return;
        }
        if (!"RUNNING".equals(nextPhase)) return;
        finishingRound = false;
        Object endValue = state.get("endsAt");
        long endMillis = endValue instanceof Timestamp
                ? ((Timestamp) endValue).toDate().getTime()
                : endValue instanceof Number ? ((Number) endValue).longValue() : -1L;
        // New rounds use Firestore's server timestamp as the shared clock origin.
        // Keep endsAt parsing for compatibility with rooms created by older builds.
        if (endMillis <= 0L && state.get("startedAt") instanceof Timestamp) {
            long startedAt = ((Timestamp) state.get("startedAt")).toDate().getTime();
            Object duration = state.get("durationSeconds");
            long seconds = duration instanceof Number ? ((Number) duration).longValue() : 180L;
            endMillis = startedAt + seconds * 1000L;
        }
        if (endMillis <= 0L) {
            if (timerLabel != null) timerLabel.setText("ROUND IN PROGRESS");
            return;
        }
        if (activeEndMillis == endMillis && roundTimer != null) return;
        activeEndMillis = endMillis;
        if (roundTimer != null) roundTimer.cancel();
        long remaining = Math.max(0L, endMillis - System.currentTimeMillis()) + 2000L;
        roundTimer = new CountDownTimer(remaining, 1000L) {
            @Override public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000L;
                if (timerLabel != null) timerLabel.setText(String.format(java.util.Locale.ROOT,
                        "%02d:%02d", seconds / 60L, seconds % 60L));
            }
            @Override public void onFinish() {
                if (timerLabel != null) timerLabel.setText("00:00");
                finishRound();
            }
        }.start();
        renderMembers();
    }

    private void startRound() {
        if (!isHost()) return;
        if (members.size() < 3) { toast("Invite at least two players before starting."); return; }
        if (roundTimer != null) { roundTimer.cancel(); roundTimer = null; }
        finishingRound = false;
        roundScores.clear();
        teamScores.clear();
        renderScoreboard();
        Map<String,Object> state = new HashMap<>();
        state.put("type", "BARF_PANI");
        state.put("phase", "RUNNING");
        state.put("durationSeconds", 180);
        state.put("startedAt", FieldValue.serverTimestamp());
        com.google.firebase.firestore.DocumentReference room=db.collection("rooms").document(roomId);
        room.collection("members").get().addOnSuccessListener(snapshot->{
            List<DocumentSnapshot> players=new ArrayList<>();
            for(DocumentSnapshot member:snapshot.getDocuments()){
                if(!member.getId().equals(hostUid))players.add(member);
            }
            players.sort((left,right)->left.getId().compareTo(right.getId()));
            if(players.size()<2){toast("At least two players are needed to start.");return;}
            com.google.firebase.firestore.WriteBatch batch=db.batch();
            for(int index=0;index<players.size();index++){
                DocumentSnapshot member=players.get(index);
                String team=index%2==0?"A":"B";
                Map<String,Object> changes=new HashMap<>();
                changes.put("team",team);
                if(Boolean.TRUE.equals(member.getBoolean("isFrozen"))){
                    changes.put("isFrozen",false);
                    changes.put("freedAt",FieldValue.serverTimestamp());
                }
                batch.update(member.getReference(),changes);
            }
            batch.update(room,"gameState",state);
            batch.commit().addOnSuccessListener(unused->toast("Round started. Teams balanced. Three minutes on the clock!"))
                    .addOnFailureListener(error->toast(error.getLocalizedMessage()));
        }).addOnFailureListener(error->toast(error.getLocalizedMessage()));
    }

    private void finishRound() {
        if (currentUid == null || !"RUNNING".equals(roundPhase) || finishingRound) return;
        finishingRound = true;
        roundPhase = "FINISHING";
        if (roundTimer != null) { roundTimer.cancel(); roundTimer = null; }
        db.collection("rooms").document(roomId).collection("members").get()
                .addOnSuccessListener(snapshot -> {
                    Map<String,Object> scores = new HashMap<>();
                    int survivors = 0;
                    int frozenCount = 0;
                    Map<String,Integer> teamTotals = new HashMap<>();
                    teamTotals.put("A",0);
                    teamTotals.put("B",0);
                    for (DocumentSnapshot member : snapshot.getDocuments()) {
                        if (member.getId().equals(hostUid)) continue;
                        boolean frozen = Boolean.TRUE.equals(member.getBoolean("isFrozen"));
                        if (frozen) frozenCount++; else survivors++;
                        scores.put(member.getId(), frozen ? 0 : 10);
                        String team = member.getString("team");
                        if (!"A".equals(team) && !"B".equals(team)) team = "A";
                        teamTotals.put(team,teamTotals.get(team)+(frozen ? 0 : 10));
                    }
                    final int finalSurvivors = survivors;
                    final int finalFrozenCount = frozenCount;
                    db.collection("rooms").document(roomId).update(
                            "gameState.phase", "FINISHED",
                            "gameState.survivorCount", finalSurvivors,
                            "gameState.frozenCount", finalFrozenCount,
                            "gameState.scores", scores,
                            "gameState.teamScores", teamTotals,
                            "gameState.finishedAt", FieldValue.serverTimestamp())
                            .addOnSuccessListener(unused -> {
                                roundPhase = "FINISHED";
                                finishingRound = false;
                                roundScores.clear();
                                roundScores.putAll(scores);
                                teamScores.clear();
                                teamScores.putAll(teamTotals);
                                if (timerLabel != null) timerLabel.setText("ROUND COMPLETE");
                                if (startRoundButton != null) startRoundButton.setText("PLAY AGAIN  /  03:00");
                                toast("Time! " + finalSurvivors + " players survived. Team scores are ready.");
                                releaseOwnFrozenFlag();
                                renderMembers();
                            }).addOnFailureListener(error -> {
                                finishingRound = false;
                                if (!"FINISHED".equals(roundPhase)) roundPhase = "RUNNING";
                                if (!"FINISHED".equals(roundPhase)) {
                                    toast("Could not finish the round: " + error.getLocalizedMessage());
                                }
                            });
                })
                .addOnFailureListener(error -> {
                    finishingRound = false;
                    if (!"FINISHED".equals(roundPhase)) roundPhase = "RUNNING";
                    if (!"FINISHED".equals(roundPhase)) {
                        toast("Could not calculate scores: " + error.getLocalizedMessage());
                    }
                });
    }

    private void releaseOwnFrozenFlag() {
        if (!"FINISHED".equals(roundPhase) || currentUid == null || unfreezingOwnFlag) return;
        for (Map<String,Object> member : members) {
            if (currentUid.equals(String.valueOf(member.get("_uid")))
                    && Boolean.TRUE.equals(member.get("isFrozen"))) {
                unfreezingOwnFlag = true;
                db.collection("rooms").document(roomId).collection("members").document(currentUid)
                        .update("isFrozen", false, "freedAt", FieldValue.serverTimestamp())
                        .addOnSuccessListener(unused -> unfreezingOwnFlag = false)
                        .addOnFailureListener(error -> {
                            unfreezingOwnFlag = false;
                            toast("Round ended, but your frozen status did not clear: " + error.getLocalizedMessage());
                        });
                return;
            }
        }
    }

    private boolean isHost() {
        return currentUid != null && currentUid.equals(hostUid);
    }

    private void setFrozen(String uid, boolean frozen) {
        if (!isHost()) return;
        if (!"RUNNING".equals(roundPhase)) { toast("Start a round before changing player status."); return; }
        Map<String, Object> update = new HashMap<>();
        update.put("isFrozen", frozen);
        update.put(frozen ? "frozenAt" : "freedAt", FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).collection("members").document(uid)
                .update(update)
                .addOnSuccessListener(unused -> {
                    logModerationEvent(frozen ? "FREEZE" : "UNFREEZE", uid, playerName(uid));
                    toast(frozen ? "Player frozen." : "Player is back in play.");
                })
                .addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private String playerName(String targetUid) {
        for (Map<String,Object> member : members) {
            if (targetUid.equals(String.valueOf(member.get("_uid")))) {
                Object name = member.get("displayName");
                return name == null ? "Player" : String.valueOf(name);
            }
        }
        return "Player";
    }

    private void logModerationEvent(String action,String targetUid,String targetName) {
        if (!isHost()) return;
        Map<String,Object> event = new HashMap<>();
        event.put("actorUid", currentUid);
        event.put("action", action);
        event.put("targetUid", targetUid);
        event.put("targetName", targetName);
        event.put("createdAt", FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).collection("moderationEvents").add(event)
                .addOnFailureListener(error -> toast("Could not save moderation history: " + error.getLocalizedMessage()));
    }

    private void toast(String message) {
        Toast.makeText(this, message == null ? "PANOTI update" : message,
                Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy() {
        for (ListenerRegistration registration : registrations) registration.remove();
        if (roundTimer != null) roundTimer.cancel();
        super.onDestroy();
    }
}