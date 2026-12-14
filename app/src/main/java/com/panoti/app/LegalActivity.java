package com.panoti.app;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/**
 * In-app beta privacy and safety information.
 * This is an informational draft, not a substitute for the operator's final legal review.
 */
public class LegalActivity extends AppCompatActivity {
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int id) {
        return ContextCompat.getColor(this, id);
    }

    private GradientDrawable panel() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color(R.color.panoti_surface));
        d.setCornerRadius(dp(16));
        return d;
    }

    private TextView text(String value, int size, int tint, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(tint);
        t.setTypeface(Typeface.create(bold ? "sans-serif-condensed" : "sans-serif",
                bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setLineSpacing(dp(3), 1f);
        return t;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(color(R.color.panoti_bg));
        getWindow().setNavigationBarColor(color(R.color.panoti_bg));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(color(R.color.panoti_bg));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(24), dp(22), dp(30));

        TextView brand = text("PANOTI.", 28, color(R.color.panoti_lime), true);
        page.addView(brand);
        TextView eyebrow = text("BETA INFORMATION  /  PRIVACY & SAFETY", 10,
                color(R.color.panoti_muted), true);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = dp(34);
        page.addView(eyebrow, ep);
        TextView heading = text("PLAY SAFE.\nKNOW YOUR DATA.", 34,
                color(R.color.panoti_text), true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(8);
        page.addView(heading, hp);
        TextView intro = text("A plain-language overview of what PANOTI uses while this beta is being tested.",
                13, color(R.color.panoti_muted), false);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = dp(8);
        page.addView(intro, ip);

        addSection(page, "01  /  ACCOUNT INFORMATION",
                "PANOTI uses Firebase Authentication for email and password sign-in. The app stores your player profile, including your display name, username and game score, in Firebase. A Firebase Cloud Messaging device token is also stored on your own user profile so the app can receive push messages when a trusted sender is configured. Your email and account record are not shown on public player cards.");
        addSection(page, "02  /  ROOMS & MESSAGES",
                "When you join a room, PANOTI stores room membership and game information in Cloud Firestore. Room chat messages and reports are visible to members or room hosts as described by the in-app controls. Host moderation actions such as lobby or chat mute, unmute, player removal, report review, Barf Pani freeze/unfreeze and Hide & Seek tags are recorded in a room audit history visible to the host. Do not post passwords, private contact details or sensitive personal information.");
        addSection(page, "03  /  LOCATION",
                "Hide & Seek uses device location to help players stay within the play zone. The current design keeps hiders' precise GPS coordinates on the device and does not upload those coordinates. Location permission can be denied in Android settings, but location-based gameplay will not work correctly.");
        addSection(page, "04  /  OFFLINE RADIO",
                "Offline Radio discovers nearby devices and sends text messages, short voice notes and live microphone audio directly between paired devices using Google Nearby Connections. Live audio is transmitted only to devices you have paired with and requires the radio screen to remain open. Radio content is not stored in PANOTI's Firestore database. Stop live voice when you no longer want to transmit.");
        addSection(page, "05  /  SAFETY & MODERATION",
                "Only play with people you trust and in places where running and movement are safe. Follow campus rules, avoid roads and restricted areas, and stop immediately if anyone feels unsafe. Hosts can moderate room chat and review reports, but PANOTI is a casual social game, not an emergency or security service.");
        addSection(page, "06  /  DATA CONTROL",
                "You can sign out from your profile. This beta does not yet provide an in-app account deletion control or a complete data export tool. Before public release, the app operator must publish a verified contact channel and a final process for access, correction and deletion requests.");
        addSection(page, "07  /  BETA NOTICE",
                "PANOTI is under active development. Features, data handling and game behavior may change during testing. This screen is a beta disclosure and must receive jurisdiction-specific legal review and final operator contact details before public distribution.");

        TextView back = text("BACK TO PANOTI", 12, color(R.color.panoti_bg), true);
        back.setGravity(Gravity.CENTER);
        back.setBackgroundColor(color(R.color.panoti_lime));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(50));
        bp.topMargin = dp(22);
        page.addView(back, bp);
        back.setOnClickListener(v -> finish());

        scroll.addView(page);
        setContentView(scroll);
    }

    private void addSection(LinearLayout page, String title, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(15), dp(15), dp(15));
        card.setBackground(panel());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(12);
        page.addView(card, cp);
        card.addView(text(title, 12, color(R.color.panoti_lime), true));
        TextView copy = text(body, 12, color(R.color.panoti_text), false);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = dp(8);
        card.addView(copy, tp);
    }
}
