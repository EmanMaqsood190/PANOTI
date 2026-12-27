package com.panoti.app;

import java.util.Locale;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LudoActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID = "room_id";
    private static final int[] PLAYER_COLORS = {
            0xFFFF5B62, 0xFF37C9A5, 0xFFFFC857, 0xFF8D83FF
    };
    private final SecureRandom random = new SecureRandom();
    private FirebaseFirestore db;
    private DocumentReference roomRef;
    private ListenerRegistration registration;
    private String roomId;
    private String currentUid;
    private boolean host;
    private boolean initializing;
    private boolean awardCheckInFlight;
    private Map<String, Object> game = new HashMap<>();
    private LinearLayout root;
    private LinearLayout playersPanel;
    private GridLayout trackGrid;
    private int[] trackIndexByCell = new int[0];
    private int[] homeLanePlayerByCell = new int[0];
    private int[] homeLaneStepByCell = new int[0];
    private boolean actionInFlight;
    private TextView statusText;
    private TextView diceText;
    private TextView turnText;
    private Button rollButton;
    private Button rematchButton;
    private Button powerUpButton;
    private static final int FITNESS_REQUEST = 731;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int id) {
        return WorldTheme.colorForGame(this, id, getIntent().getStringExtra(WorldTheme.EXTRA_GAME_TYPE));
    }

    private TextView label(String value, int size, int tint, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(tint);
        view.setTypeface(Typeface.create("sans-serif-condensed",
                bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private GradientDrawable shape(int fill, int stroke, int radius) {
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
        currentUid = FirebaseAuth.getInstance().getUid();
        if (roomId == null || currentUid == null) {
            finish();
            return;
        }
        db = FirebaseFirestore.getInstance();
        roomRef = db.collection("rooms").document(roomId);
        buildScreen();
        registration = roomRef.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                toast("Ludo sync error: " + error.getLocalizedMessage());
                return;
            }
            if (snapshot == null || !snapshot.exists()) {
                toast("This Ludo room is no longer available.");
                finish();
                return;
            }
            host = currentUid.equals(snapshot.getString("hostUid"));
            Object stateValue = snapshot.get("gameState");
            if (stateValue instanceof Map) {
                // Firestore snapshots return a detached map; rebuild nested collections
                // before applying local display logic.
                game = new HashMap<>((Map<String, Object>) stateValue);
                renderGame();
            } else if (host && !initializing) {
                initializeGame();
            } else {
                statusText.setText("WAITING FOR HOST TO SET UP THE BOARD");
            }
        });
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(color(R.color.panoti_bg));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(30));

        TextView back = label("BACK TO ROOM", 11, color(R.color.panoti_lime), true);Icons.start(back, R.drawable.ic_arrow_back, color(R.color.panoti_lime), 16);
        root.addView(back);
        back.setOnClickListener(v -> finish());

        TextView brand = label("PANOTI.", 27, color(R.color.panoti_lime), true);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(22);
        root.addView(brand, bp);

        TextView heading = label("LUDO.", 38, color(R.color.panoti_text), true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(7);
        root.addView(heading, hp);

        TextView subtitle = label("FOUR TOKENS. ONE FINISH LINE.", 10,
                color(R.color.panoti_cyan), true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(2);
        root.addView(subtitle, sp);

        statusText = label("SYNCING THE BOARD...", 11, color(R.color.panoti_muted), true);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = dp(18);
        root.addView(statusText, stp);

        LinearLayout boardCard = new LinearLayout(this);
        boardCard.setOrientation(LinearLayout.VERTICAL);
        boardCard.setPadding(dp(12), dp(14), dp(12), dp(14));
        boardCard.setBackground(shape(color(R.color.panoti_surface), 0, 17));
        LinearLayout.LayoutParams bcp = new LinearLayout.LayoutParams(-1, -2);
        bcp.topMargin = dp(15);
        root.addView(boardCard, bcp);
        boardCard.addView(label("THE SQUARE RACE TRACK", 11,
                color(R.color.panoti_text), true));
        TextView boardHint = label("52 spaces around the square. Four coloured bases. Roll six to leave base and an exact roll to finish.", 10,
                color(R.color.panoti_muted), false);
        boardHint.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams bhp = new LinearLayout.LayoutParams(-1, -2);
        bhp.topMargin = dp(4);
        boardCard.addView(boardHint, bhp);
        GridLayout track = new GridLayout(this);
        trackGrid = track;
        track.setColumnCount(14);
        track.setRowCount(14);
        trackIndexByCell = new int[196];
        Arrays.fill(trackIndexByCell, -1);
        List<Integer> pathCells = buildTrackPath();
        for (int i = 0; i < pathCells.size(); i++) trackIndexByCell[pathCells.get(i)] = i;
        homeLanePlayerByCell = new int[196];
        homeLaneStepByCell = new int[196];
        Arrays.fill(homeLanePlayerByCell, -1);
        Arrays.fill(homeLaneStepByCell, -1);
        int[][] lanes = {
                {6 * 14 + 1, 6 * 14 + 2, 6 * 14 + 3, 6 * 14 + 4, 6 * 14 + 5},
                {1 * 14 + 7, 2 * 14 + 7, 3 * 14 + 7, 4 * 14 + 7, 5 * 14 + 7},
                {7 * 14 + 12, 7 * 14 + 11, 7 * 14 + 10, 7 * 14 + 9, 7 * 14 + 8},
                {12 * 14 + 6, 11 * 14 + 6, 10 * 14 + 6, 9 * 14 + 6, 8 * 14 + 6}
        };
        for (int p = 0; p < lanes.length; p++) {
            for (int step = 0; step < lanes[p].length; step++) {
                homeLanePlayerByCell[lanes[p][step]] = p;
                homeLaneStepByCell[lanes[p][step]] = step + 1;
            }
        }
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(-1, -2);
        trackParams.topMargin = dp(12);
        boardCard.addView(track, trackParams);
        for (int cellIndex = 0; cellIndex < 196; cellIndex++) {
            int row = cellIndex / 14;
            int column = cellIndex % 14;
            int pathIndex = trackIndexByCell[cellIndex];
            int lanePlayer = homeLanePlayerByCell[cellIndex];
            int laneStep = homeLaneStepByCell[cellIndex];
            TextView cell = label(pathIndex >= 0 ? String.valueOf(pathIndex + 1)
                    : lanePlayer >= 0 ? String.valueOf(laneStep + 51)
                    : "", 7,
                    color(R.color.panoti_muted), true);
            cell.setGravity(Gravity.CENTER);
            int fill = pathIndex >= 0 ? color(R.color.panoti_surface_2)
                    : lanePlayer >= 0 ? PLAYER_COLORS[lanePlayer] & 0x55FFFFFF
                    : color(R.color.panoti_bg);
            if (pathIndex < 0 && row >= 2 && row <= 5 && column >= 2 && column <= 5) fill = 0x55FF5B62;
            if (pathIndex < 0 && row >= 2 && row <= 5 && column >= 8 && column <= 11) fill = 0x5537C9A5;
            if (pathIndex < 0 && row >= 8 && row <= 11 && column >= 8 && column <= 11) fill = 0x55FFC857;
            if (pathIndex < 0 && row >= 8 && row <= 11 && column >= 2 && column <= 5) fill = 0x558D83FF;
            if (pathIndex < 0 && row == 6 && column == 6) cell.setText("HOME");
            if (pathIndex < 0 && lanePlayer >= 0) cell.setTextColor(PLAYER_COLORS[lanePlayer]);
            cell.setBackground(shape(fill, 0, 3));
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = dp(20);
            params.columnSpec = GridLayout.spec(column, 1f);
            params.rowSpec = GridLayout.spec(row, 1f);
            params.setMargins(dp(1), dp(1), dp(1), dp(1));
            track.addView(cell, params);
        }

        LinearLayout diceCard = new LinearLayout(this);
        diceCard.setOrientation(LinearLayout.VERTICAL);
        diceCard.setGravity(Gravity.CENTER);
        diceCard.setPadding(dp(15), dp(15), dp(15), dp(15));
        diceCard.setBackground(shape(color(R.color.panoti_surface_2), color(R.color.panoti_lime), 16));
        LinearLayout.LayoutParams dcp = new LinearLayout.LayoutParams(-1, -2);
        dcp.topMargin = dp(14);
        root.addView(diceCard, dcp);
        turnText = label("WAITING FOR PLAYERS", 13, color(R.color.panoti_text), true);
        diceCard.addView(turnText);
        diceText = label("—", 42, color(R.color.panoti_lime), true);
        LinearLayout.LayoutParams dtp = new LinearLayout.LayoutParams(-1, -2);
        dtp.topMargin = dp(4);
        diceText.setGravity(Gravity.CENTER);
        diceCard.addView(diceText, dtp);
        rollButton = new Button(this);
        rollButton.setText("ROLL DICE");
        rollButton.setAllCaps(false);
        rollButton.setTextColor(color(R.color.panoti_bg));
        rollButton.setBackground(shape(color(R.color.panoti_lime), 0, 12));
        LinearLayout.LayoutParams rbp = new LinearLayout.LayoutParams(-1, dp(48));
        rbp.topMargin = dp(9);
        diceCard.addView(rollButton, rbp);
        rollButton.setOnClickListener(v -> rollDice());

        powerUpButton = new Button(this);
        powerUpButton.setText("EARN A POWER-UP  /  5 REPS");
        powerUpButton.setAllCaps(false);
        powerUpButton.setTextColor(color(R.color.panoti_text));
        powerUpButton.setBackground(shape(color(R.color.panoti_surface_2), color(R.color.panoti_cyan), 12));
        LinearLayout.LayoutParams powerParams = new LinearLayout.LayoutParams(-1, dp(44));
        powerParams.topMargin = dp(8);
        diceCard.addView(powerUpButton, powerParams);
        powerUpButton.setOnClickListener(v -> {
            if (!host || actionInFlight || !"PLAYING".equals(phase())) return;
            startActivityForResult(new Intent(this, FitnessChallengeActivity.class), FITNESS_REQUEST);
        });

        TextView playersHeading = label("CREW / TOKENS", 11, color(R.color.panoti_muted), true);
        LinearLayout.LayoutParams php = new LinearLayout.LayoutParams(-1, -2);
        php.topMargin = dp(23);
        root.addView(playersHeading, php);
        playersPanel = new LinearLayout(this);
        playersPanel.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ppp = new LinearLayout.LayoutParams(-1, -2);
        ppp.topMargin = dp(9);
        root.addView(playersPanel, ppp);

        rematchButton = new Button(this);
        rematchButton.setText("PLAY AGAIN");
        rematchButton.setAllCaps(false);
        rematchButton.setTextColor(color(R.color.panoti_text));
        rematchButton.setBackground(shape(color(R.color.panoti_surface), color(R.color.panoti_surface_2), 12));
        LinearLayout.LayoutParams rmp = new LinearLayout.LayoutParams(-1, dp(46));
        rmp.topMargin = dp(18);
        root.addView(rematchButton, rmp);
        rematchButton.setVisibility(android.view.View.GONE);
        rematchButton.setOnClickListener(v -> startRematch());

        TextView note = label("HOST-MODERATED MODE / The host operates the shared dice and token controls. All players see the same synced board.", 10,
                color(R.color.panoti_muted), false);
        note.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(14);
        root.addView(note, np);

        scroll.addView(root);
        setContentView(scroll);
    }

    private void initializeGame() {
        initializing = true;
        roomRef.collection("members").get().addOnSuccessListener(snapshot -> {
            List<String> players = new ArrayList<>();
            Map<String, Object> names = new HashMap<>();
            for (DocumentSnapshot member : snapshot.getDocuments()) {
                if (!currentUid.equals(member.getId())) {
                    players.add(member.getId());
                    names.put(member.getId(), member.getString("displayName") == null
                            ? "Player" : member.getString("displayName"));
                }
            }
            if (players.size() < 2 || players.size() > 4) {
                initializing = false;
                statusText.setText("LUDO NEEDS 2–4 PLAYERS PLUS THE HOST");
                toast("Ludo needs two to four players, plus the host moderator.");
                return;
            }
            Map<String, Object> positions = new HashMap<>();
            for (String uid : players) positions.put(uid, new ArrayList<>(Arrays.asList(0L, 0L, 0L, 0L)));
            Map<String, Object> fresh = new HashMap<>();
            fresh.put("type", "LUDO");
            fresh.put("phase", "PLAYING");
            fresh.put("roundId", "1");
            fresh.put("players", players);
            fresh.put("names", names);
            fresh.put("positions", positions);
            fresh.put("turnIndex", 0L);
            fresh.put("diceValue", 0L);
            fresh.put("lastMove", "The game is ready. Roll a six to bring a token out.");
            roomRef.update("gameState", fresh)
                    .addOnSuccessListener(unused -> initializing = false)
                    .addOnFailureListener(error -> {
                        initializing = false;
                        toast("Could not set up Ludo: " + error.getLocalizedMessage());
                    });
        }).addOnFailureListener(error -> {
            initializing = false;
            toast("Could not load the players: " + error.getLocalizedMessage());
        });
    }

    private List<String> players() {
        Object value = game.get("players");
        List<String> result = new ArrayList<>();
        if (value instanceof List) for (Object item : (List<?>) value) result.add(String.valueOf(item));
        return result;
    }

    private Map<String, Object> names() {
        Object value = game.get("names");
        return value instanceof Map ? (Map<String, Object>) value : new HashMap<>();
    }

    private Map<String, Object> positions() {
        Object value = game.get("positions");
        return value instanceof Map ? (Map<String, Object>) value : new HashMap<>();
    }

    private ArrayList<Long> tokenPositions(String uid) {
        Object value = positions().get(uid);
        ArrayList<Long> result = new ArrayList<>();
        if (value instanceof List) {
            for (Object item : (List<?>) value) result.add(((Number) item).longValue());
        }
        while (result.size() < 4) result.add(0L);
        return result;
    }

    private int turnIndex() {
        Object value = game.get("turnIndex");
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private int diceValue() {
        Object value = game.get("diceValue");
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private String phase() {
        Object value = game.get("phase");
        return value == null ? "PLAYING" : String.valueOf(value);
    }

    private void renderGame() {
        List<String> players = players();
        if (players.isEmpty()) return;
        int index = Math.max(0, Math.min(turnIndex(), players.size() - 1));
        String turnUid = players.get(index);
        String turnName = String.valueOf(names().getOrDefault(turnUid, "Player " + (index + 1)));
        int dice = diceValue();
        String lastMove = String.valueOf(game.getOrDefault("lastMove", "Game in progress."));
        if ("FINISHED".equals(phase())) {
            statusText.setText("GAME FINISHED / " + lastMove);
            turnText.setText("WINNER: " + turnName);
            diceText.setText("");diceText.setCompoundDrawablesRelative(null,Icons.tinted(this,R.drawable.ic_trophy,color(R.color.panoti_lime),44),null,null);
            rollButton.setEnabled(false);
            powerUpButton.setVisibility(android.view.View.GONE);
            rematchButton.setVisibility(host ? android.view.View.VISIBLE : android.view.View.GONE);
            rematchButton.setEnabled(host && !actionInFlight);
        } else {
            statusText.setText(lastMove);
            turnText.setText("TURN: " + turnName.toUpperCase(Locale.ROOT));
            diceText.setCompoundDrawablesRelative(null, null, null, null);
            diceText.setText(dice == 0 ? "—" : String.valueOf(dice));
            boolean hostCanRoll = host && turnUid != null && dice == 0 && !actionInFlight;
            rollButton.setEnabled(hostCanRoll);
            powerUpButton.setVisibility(host && "PLAYING".equals(phase()) ? android.view.View.VISIBLE : android.view.View.GONE);
            powerUpButton.setEnabled(host && !actionInFlight && "PLAYING".equals(phase()));
            powerUpButton.setText(host ? "EARN POWER-UP FOR ACTIVE PLAYER  /  5 REPS" : "HOST UNLOCKS POWER-UPS");
            rollButton.setText(host ? (dice == 0 ? "ROLL DICE" : "SELECT A TOKEN BELOW") : "HOST CONTROLS THE DICE");
            rematchButton.setVisibility(android.view.View.GONE);
        }
        awardXpIfNeeded();
        updateTrackMarkers(players);
        playersPanel.removeAllViews();
        for (int i = 0; i < players.size(); i++) {
            String uid = players.get(i);
            String name = String.valueOf(names().getOrDefault(uid, "Player " + (i + 1)));
            int tint = PLAYER_COLORS[i % PLAYER_COLORS.length];
            ArrayList<Long> tokens = tokenPositions(uid);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(11), dp(12), dp(11));
            card.setBackground(shape(color(R.color.panoti_surface), tint, 13));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            cp.topMargin = dp(7);
            playersPanel.addView(card, cp);
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            card.addView(top);
            TextView player = label((i == index ? "NOW  /  " : "") + name.toUpperCase(Locale.ROOT), 12, tint, true);
            top.addView(player, new LinearLayout.LayoutParams(0, -2, 1));
            int homeCount = 0;
            for (Long position : tokens) if (position == 57L) homeCount++;
            top.addView(label(homeCount + "/4 HOME", 9, color(R.color.panoti_muted), true));
            LinearLayout tokenRow = new LinearLayout(this);
            tokenRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams trp = new LinearLayout.LayoutParams(-1, -2);
            trp.topMargin = dp(8);
            card.addView(tokenRow, trp);
            for (int token = 0; token < 4; token++) {
                final int tokenIndex = token;
                long progress = tokens.get(token);
                String text = "P" + (token + 1) + "  " + (progress == 0 ? "BASE" : progress == 57 ? "HOME" : progress + "/57");
                Button pawn = new Button(this);
                pawn.setText(text);
                pawn.setTextSize(9);
                pawn.setAllCaps(false);
                pawn.setMinWidth(0);
                pawn.setPadding(dp(3), 0, dp(3), 0);
                pawn.setTextColor(color(R.color.panoti_text));
                pawn.setBackground(shape(color(R.color.panoti_surface_2), tint, 9));
                LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, dp(42), 1);
                pp.setMargins(dp(2), 0, dp(2), 0);
                tokenRow.addView(pawn, pp);
                boolean selectable = host && !actionInFlight && i == index && dice > 0
                        && (progress == 0 ? dice == 6 : progress < 57 && progress + dice <= 57);
                pawn.setEnabled(selectable && !"FINISHED".equals(phase()));
                pawn.setAlpha(pawn.isEnabled() ? 1f : 0.48f);
                pawn.setOnClickListener(v -> moveToken(uid, tokenIndex));
            }
        }
    }

    private void rollDice() {
        if (!host || actionInFlight || !"PLAYING".equals(phase()) || diceValue() != 0) return;
        List<String> players = players();
        if (players.isEmpty()) return;
        String uid = players.get(Math.max(0, Math.min(turnIndex(), players.size() - 1)));
        ArrayList<Long> tokens = tokenPositions(uid);
        int roll = random.nextInt(6) + 1;
        String turboOwner = String.valueOf(game.getOrDefault("turboRollOwnerUid", ""));
        long turboUses = game.get("turboRollUses") instanceof Number ? ((Number) game.get("turboRollUses")).longValue() : 0L;
        if (uid.equals(turboOwner) && turboUses > 0L) {
            roll = Math.max(roll, random.nextInt(6) + 1);
        }
        boolean legal = false;
        for (long progress : tokens) {
            if ((progress == 0 && roll == 6) || (progress > 0 && progress < 57 && progress + roll <= 57)) {
                legal = true;
                break;
            }
        }
        Map<String, Object> next = new HashMap<>(game);
        if (uid.equals(turboOwner) && turboUses > 0L) {
            next.remove("turboRollOwnerUid");
            next.put("turboRollUses", 0L);
            next.put("lastMove", "TURBO ROLL! The active player used a fitness power-up.");
        }
        if (!legal) {
            next.put("diceValue", 0L);
            next.put("turnIndex", (long) ((turnIndex() + 1) % players.size()));
            next.put("lastMove", "Rolled " + roll + ". No legal move; turn passed.");
        } else {
            next.put("diceValue", (long) roll);
            next.put("lastMove", "Rolled " + roll + ". Choose one highlighted token.");
        }
        saveState(next);
    }

    private void moveToken(String uid, int tokenIndex) {
        if (!host || actionInFlight || diceValue() == 0 || !"PLAYING".equals(phase())) return;
        List<String> players = players();
        if (players.isEmpty() || !players.get(turnIndex()).equals(uid)) return;
        int roll = diceValue();
        ArrayList<Long> moving = tokenPositions(uid);
        if (tokenIndex < 0 || tokenIndex >= moving.size()) return;
        long old = moving.get(tokenIndex);
        if (old == 0 && roll != 6) return;
        if (old > 0 && (old == 57 || old + roll > 57)) return;
        long updated = old == 0 ? 1 : old + roll;
        moving.set(tokenIndex, updated);

        Map<String, Object> allPositions = new HashMap<>(positions());
        allPositions.put(uid, moving);
        boolean captured = false;
        if (updated <= 51) {
            int playerIndex = players.indexOf(uid);
            int cell = (playerIndex * 13 + (int) updated - 1) % 52;
            if (!isSafeCell(cell)) {
                for (int p = 0; p < players.size(); p++) {
                    String opponentUid = players.get(p);
                    if (opponentUid.equals(uid)) continue;
                    ArrayList<Long> opponentTokens = tokenPositions(opponentUid);
                    for (int t = 0; t < opponentTokens.size(); t++) {
                        long progress = opponentTokens.get(t);
                        if (progress > 0 && progress < 57
                                && (p * 13 + (int) progress - 1) % 52 == cell) {
                            String shieldOwner = String.valueOf(game.getOrDefault("shieldOwnerUid", ""));
                            long shieldUses = game.get("shieldUses") instanceof Number ? ((Number) game.get("shieldUses")).longValue() : 0L;
                            if (opponentUid.equals(shieldOwner) && shieldUses > 0L) {
                                Map<String, Object> shieldState = new HashMap<>(game);
                                shieldState.remove("shieldOwnerUid");
                                shieldState.put("shieldUses", 0L);
                                game = shieldState;
                                captured = false;
                            } else {
                                opponentTokens.set(t, 0L);
                                captured = true;
                            }
                        }
                    }
                    allPositions.put(opponentUid, opponentTokens);
                }
            }
        }
        boolean won = true;
        for (long progress : moving) if (progress != 57) won = false;

        Map<String, Object> next = new HashMap<>(game);
        next.put("positions", allPositions);
        if (won) {
            next.put("phase", "FINISHED");
            next.put("winnerUid", uid);
            next.put("lastMove", String.valueOf(names().getOrDefault(uid, "Player")) + " brought all four tokens home!");
        } else if (roll == 6 || captured) {
            next.put("diceValue", 0L);
            next.put("lastMove", captured ? "Capture! The opponent token returns to base. Roll again." : "Six! Roll again.");
        } else {
            next.put("diceValue", 0L);
            next.put("turnIndex", (long) ((turnIndex() + 1) % players.size()));
            next.put("lastMove", "Token moved. Next player's turn.");
        }
        saveState(next);
    }

    private List<Integer> buildTrackPath() {
        List<Integer> cells = new ArrayList<>();
        for(int column=0;column<14;column++)cells.add(column);
        for(int row=1;row<14;row++)cells.add(row*14+13);
        for(int column=12;column>=0;column--)cells.add(13*14+column);
        for(int row=12;row>=1;row--)cells.add(row*14);
        return cells;
    }

    private void awardXpIfNeeded() {
        if(!"FINISHED".equals(phase())||awardCheckInFlight)return;
        List<String> players=players();
        if(!players.contains(currentUid))return;
        String winnerUid=String.valueOf(game.getOrDefault("winnerUid",""));
        int points=currentUid.equals(winnerUid)?25:5;
        String roundId=String.valueOf(game.getOrDefault("roundId","1"));
        DocumentReference awardRef=roomRef.collection("gameAwards").document(roundId+"_"+currentUid);
        DocumentReference profileRef=db.collection("publicProfiles").document(currentUid);
        awardCheckInFlight=true;
        db.runTransaction(transaction->{
            DocumentSnapshot existing=transaction.get(awardRef);
            if(existing.exists())return false;
            DocumentSnapshot profile=transaction.get(profileRef);
            if(!profile.exists())return false;
            Map<String,Object> award=new HashMap<>();
            award.put("uid",currentUid);
            award.put("roundId",roundId);
            award.put("points",(long)points);
            award.put("createdAt",FieldValue.serverTimestamp());
            transaction.update(profileRef,"score",FieldValue.increment(points));
            transaction.set(awardRef,award);
            return true;
        }).addOnSuccessListener(awarded->{
            awardCheckInFlight=false;
            if(awarded)toast("+"+points+" PANOTI points added to your campus score.");
        }).addOnFailureListener(error->{
            awardCheckInFlight=false;
            toast("Your Ludo score could not sync: "+error.getLocalizedMessage());
        });
    }

    private void updateTrackMarkers(List<String> players) {
        if(trackGrid==null)return;
        for(int cell=0;cell<trackIndexByCell.length;cell++){
            int pathIndex=trackIndexByCell[cell];
            if(pathIndex<0)continue;
            TextView view=(TextView)trackGrid.getChildAt(cell);
            if(view==null)continue;
            StringBuilder markers=new StringBuilder();
            int markerColor=color(R.color.panoti_muted);
            for(int p=0;p<players.size();p++){
                String uid=players.get(p);
                for(long progress:tokenPositions(uid)){
                    if(progress>=1&&progress<=51&&(p*13+(int)progress-1)%52==pathIndex){
                        markers.append(" ●");
                        markerColor=PLAYER_COLORS[p%PLAYER_COLORS.length];
                    }
                }
            }
            view.setText((pathIndex+1)+(markers.length()==0?"": "\n"+markers.toString().trim()));
            view.setTextColor(markerColor);
        }
        for(int cell=0;cell<homeLanePlayerByCell.length;cell++){
            int lanePlayer=homeLanePlayerByCell[cell];
            if(lanePlayer<0||lanePlayer>=players.size())continue;
            TextView view=(TextView)trackGrid.getChildAt(cell);
            if(view==null)continue;
            int laneStep=homeLaneStepByCell[cell];
            StringBuilder markers=new StringBuilder();
            for(long progress:tokenPositions(players.get(lanePlayer))){
                if(progress==51L+laneStep)markers.append("●");
            }
            view.setText(String.valueOf(laneStep+51)+(markers.length()==0?"":"\n"+markers));
            view.setTextColor(PLAYER_COLORS[lanePlayer]);
        }
        int[] baseCells={3*14+3,3*14+10,10*14+10,10*14+3};
        for(int p=0;p<Math.min(players.size(),4);p++){
            TextView base=(TextView)trackGrid.getChildAt(baseCells[p]);
            if(base==null)continue;
            int baseCount=0;
            for(long progress:tokenPositions(players.get(p)))if(progress==0)baseCount++;
            base.setText("BASE\n"+baseCount);
            base.setTextColor(PLAYER_COLORS[p]);
        }
    }

    private boolean isSafeCell(int cell) {
        return cell == 0 || cell == 8 || cell == 13 || cell == 21
                || cell == 26 || cell == 34 || cell == 39 || cell == 47;
    }

    private void saveState(Map<String, Object> next) {
        actionInFlight = true;
        renderGame();
        roomRef.update("gameState", next)
                .addOnSuccessListener(unused -> { actionInFlight = false; renderGame(); })
                .addOnFailureListener(error -> {
                    actionInFlight = false;
                    renderGame();
                    toast("Move was not saved: " + error.getLocalizedMessage());
                });
    }

    private void startRematch() {
        if (!host || actionInFlight) return;
        actionInFlight = true;
        renderGame();
        String completedRound = String.valueOf(game.getOrDefault("roundId", "1"));
        roomRef.collection("gameAwards").whereEqualTo("roundId", completedRound).get()
                .addOnSuccessListener(awards -> {
                    if (awards.size() < players().size()) {
                        actionInFlight = false;
                        renderGame();
                        toast("Waiting for every player's score to sync. Keep the game open on all phones, then try again.");
                        return;
                    }
                    Map<String, Object> nextState = new HashMap<>(game);
                    Map<String, Object> nextPositions = new HashMap<>();
                    for (String uid : players()) {
                        nextPositions.put(uid, new ArrayList<>(Arrays.asList(0L, 0L, 0L, 0L)));
                    }
                    nextState.put("positions", nextPositions);
                    nextState.put("turnIndex", 0L);
                    nextState.put("diceValue", 0L);
                    nextState.put("phase", "PLAYING");
                    long previousRound = 1L;
                    try {
                        previousRound = Long.parseLong(completedRound);
                    } catch (NumberFormatException ignored) { }
                    nextState.put("roundId", String.valueOf(previousRound + 1));
                    nextState.remove("winnerUid");
                    nextState.put("lastMove", "Rematch ready. Roll a six to leave base.");
                    saveState(nextState);
                })
                .addOnFailureListener(error -> {
                    actionInFlight = false;
                    renderGame();
                    toast("Could not verify Ludo score receipts: " + error.getLocalizedMessage());
                });
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != FITNESS_REQUEST || resultCode != RESULT_OK || data == null || !host) return;
        String powerUp = data.getStringExtra(FitnessChallengeActivity.EXTRA_POWER_UP);
        List<String> activePlayers = players();
        if (activePlayers.isEmpty()) {
            toast("Start a Ludo round before earning a power-up.");
            return;
        }
        String activeUid = activePlayers.get(Math.max(0, Math.min(turnIndex(), activePlayers.size() - 1)));
        Map<String, Object> next = new HashMap<>(game);
        if ("TURBO_ROLL".equals(powerUp)) {
            next.put("turboRollOwnerUid", activeUid);
            next.put("turboRollUses", 1L);
            next.put("lastMove", "Fitness power-up unlocked: the active player gets one boosted roll.");
        } else if ("SHIELD".equals(powerUp)) {
            next.put("shieldOwnerUid", activeUid);
            next.put("shieldUses", 1L);
            next.put("lastMove", "Fitness power-up unlocked: the active player is protected from one capture.");
        } else {
            return;
        }
        saveState(next);
        toast("Power-up unlocked for " + String.valueOf(names().getOrDefault(activeUid, "the active player")) + ".");
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        if (registration != null) registration.remove();
        super.onDestroy();
    }
}
