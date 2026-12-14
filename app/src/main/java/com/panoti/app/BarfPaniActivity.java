package com.panoti.app;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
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
    private TextView countLabel;
    private TextView scanTagButton;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int id) {
        return ContextCompat.getColor(this, id);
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

        TextView back = text("←  ROOM LOBBY", 12, color(R.color.panoti_lime), true);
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
            renderMembers();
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
        }));
    }

    private void renderMembers() {
        if (list == null) return;
        if (scanTagButton != null) scanTagButton.setVisibility(isHost() ? android.view.View.VISIBLE : android.view.View.GONE);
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

            TextView avatar = text(name.substring(0, 1).toUpperCase(), 15,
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

            if (isHost()) {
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
    }

    private void scanPlayerTag() {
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

    private boolean isHost() {
        return currentUid != null && currentUid.equals(hostUid);
    }

    private void setFrozen(String uid, boolean frozen) {
        if (!isHost()) return;
        Map<String, Object> update = new HashMap<>();
        update.put("isFrozen", frozen);
        update.put(frozen ? "frozenAt" : "freedAt", FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).collection("members").document(uid)
                .update(update)
                .addOnSuccessListener(unused -> toast(frozen ? "Player frozen." : "Player is back in play."))
                .addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private void toast(String message) {
        Toast.makeText(this, message == null ? "PANOTI update" : message,
                Toast.LENGTH_SHORT).show();
    }

    @Override protected void onDestroy() {
        for (ListenerRegistration registration : registrations) registration.remove();
        super.onDestroy();
    }
}