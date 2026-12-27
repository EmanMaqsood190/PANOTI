package com.panoti.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class RoomSetupActivity extends AppCompatActivity {
    public static final String EXTRA_MODE = "room_mode";
    public static final String EXTRA_GAME_TYPE = "game_type";
    private EditText codeInput;
    private Spinner gamePicker;
    private Button actionButton;
    private TextView heading;
    private TextView description;
    private boolean createMode;
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        createMode = "create".equals(getIntent().getStringExtra(EXTRA_MODE));
        render();
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private void render() {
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
        content.setPadding(dp(24), dp(30), dp(24), dp(28));

        TextView back = label("BACK TO PANOTI", 12, lime, true);Icons.start(back, R.drawable.ic_arrow_back, lime, 16);
        content.addView(back);
        back.setOnClickListener(v -> finish());

        TextView brand = label("PANOTI.", 29, lime, true);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-1, -2);
        brandParams.topMargin = dp(42);
        content.addView(brand, brandParams);

        heading = label(createMode ? "BUILD YOUR\nGAME ROOM." : "JOIN THE\nCHAOS.", 34, white, true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(18);
        content.addView(heading, headingParams);

        description = label(createMode
                ? "Choose a game. We'll make a private room code for your crew."
                : "Enter the six-character code shared by your host.", 14, muted, false);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(10);
        content.addView(description, descriptionParams);

        if (createMode) {
            TextView gameLabel = label("SELECT GAME", 11, muted, true);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
            glp.topMargin = dp(34);
            content.addView(gameLabel, glp);

            gamePicker = new Spinner(this);
            // Keep this list in sync with the playable game cards on the home screen.
            String[] games = {"Imposter", "Hide & Seek", "Barf Pani", "Mafia", "Ludo"};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, games);
            gamePicker.setAdapter(adapter);
            String requestedGame = getIntent().getStringExtra(EXTRA_GAME_TYPE);
            if (requestedGame != null) {
                for (int i = 0; i < games.length; i++) {
                    if (games[i].equalsIgnoreCase(requestedGame)) gamePicker.setSelection(i);
                }
            }
            gamePicker.setBackground(rounded(surface, 14));
            LinearLayout.LayoutParams pickerParams = new LinearLayout.LayoutParams(-1, dp(54));
            pickerParams.topMargin = dp(10);
            content.addView(gamePicker, pickerParams);

            TextView gameNote = label("", 11, muted, false);
            gameNote.setLineSpacing(dp(3), 1f);
            LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(-1, -2);
            noteParams.topMargin = dp(13);
            content.addView(gameNote, noteParams);
            Runnable updateGameNote = () -> {
                String selected = String.valueOf(gamePicker.getSelectedItem());
                switch (selected) {
                    case "Imposter":
                        gameNote.setText("IMPOSTER  /  HOST MODERATED\nThe host runs the round and does not vote. Invite at least three other players.");
                        break;
                    case "Hide & Seek":
                        gameNote.setText("HIDE & SEEK  /  CAMPUS ZONE\nThe host sets the play zone and starts the timer. Invite at least two other players.");
                        break;
                    case "Mafia":
                        gameNote.setText("MAFIA  /  HOST MODERATED\nThe host manages night and day phases. Invite at least five other players.");
                        break;
                    case "Ludo":
                        gameNote.setText("LUDO  /  HOST MODERATED\nTwo to four players race four tokens around the board. The host rolls and moves tokens for the room.");
                        break;
                    case "Barf Pani":
                    default:
                        gameNote.setText("BARF PANI  /  HOST MODERATED\nThe host controls teams and freeze actions. Invite at least two other players.");
                        break;
                }
            };
            gamePicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                    updateGameNote.run();
                }
                @Override public void onNothingSelected(AdapterView<?> parent) { }
            });
            updateGameNote.run();
        } else {
            codeInput = new EditText(this);
            codeInput.setSingleLine(true);
            codeInput.setTextSize(23);
            codeInput.setLetterSpacing(0.18f);
            codeInput.setGravity(Gravity.CENTER);
            codeInput.setTextColor(white);
            codeInput.setHintTextColor(muted);
            codeInput.setHint("ABC123");
            codeInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            codeInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6), new InputFilter.AllCaps()});
            codeInput.setBackground(rounded(surface, 14));
            LinearLayout.LayoutParams codeParams = new LinearLayout.LayoutParams(-1, dp(62));
            codeParams.topMargin = dp(34);
            content.addView(codeInput, codeParams);
        }

        actionButton = new Button(this);
        actionButton.setText(createMode ? "CREATE ROOM" : "JOIN ROOM");
        actionButton.setAllCaps(false);
        actionButton.setTextColor(bg);
        actionButton.setTypeface(Typeface.DEFAULT_BOLD);
        actionButton.setBackground(rounded(lime, 15));
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, dp(54));
        actionParams.topMargin = dp(22);
        content.addView(actionButton, actionParams);

        scroll.addView(content);
        setContentView(scroll);
        actionButton.setOnClickListener(v -> submit());
    }

    private void submit() {
        actionButton.setEnabled(false);
        actionButton.setText("PLEASE WAIT...");
        RoomRepository repository = new RoomRepository();
        RoomRepository.RoomCallback callback = new RoomRepository.RoomCallback() {
            @Override public void onSuccess(String roomId, String joinCode) {
                Intent intent = new Intent(RoomSetupActivity.this, RoomLobbyActivity.class);
                intent.putExtra(RoomLobbyActivity.EXTRA_ROOM_ID, roomId);
                intent.putExtra(RoomLobbyActivity.EXTRA_JOIN_CODE, joinCode);
                startActivity(intent);
                finish();
            }
            @Override public void onError(Exception error) {
                actionButton.setEnabled(true);
                actionButton.setText(createMode ? "CREATE ROOM" : "JOIN ROOM");
                String message = error.getLocalizedMessage();
                Toast.makeText(RoomSetupActivity.this,
                        message == null ? "Room request failed. Please try again." : message,
                        Toast.LENGTH_LONG).show();
            }
        };

        if (createMode) {
            repository.createRoom(gamePicker.getSelectedItem().toString(), callback);
        } else {
            repository.joinRoom(codeInput.getText().toString(), callback);
        }
    }
}
