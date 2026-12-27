package com.panoti.app;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;

import java.util.Locale;

/** Fully offline deterministic Game Master. No network, account, or model download required. */
public class OfflineGameMasterActivity extends AppCompatActivity {
    private static final String[][] QUESTIONS = {
        {"Which planet is known as the Red Planet?","Venus","Mars","Jupiter","Saturn","1"},
        {"What is the capital of Pakistan?","Lahore","Karachi","Islamabad","Peshawar","2"},
        {"Which data structure uses FIFO order?","Stack","Queue","Tree","Graph","1"},
        {"What does CPU stand for?","Central Processing Unit","Computer Personal Utility","Core Program Unit","Central Power Utility","0"},
        {"Which ocean is the largest?","Atlantic","Indian","Arctic","Pacific","3"},
        {"How many sides does a hexagon have?","Five","Six","Seven","Eight","1"},
        {"Which language runs natively on Android in this project?","Swift","Java","Ruby","PHP","1"},
        {"What is the chemical symbol for gold?","Ag","Gd","Au","Go","2"},
        {"Which protocol is commonly used for secure web browsing?","FTP","HTTP","HTTPS","SMTP","2"},
        {"Which continent contains the Sahara Desert?","Asia","Africa","Europe","Australia","1"},
        {"What is 12 multiplied by 8?","86","92","96","108","2"},
        {"Which one is an operating system?","MySQL","Linux","HTML","Firebase","1"},
        {"What does RAM primarily provide?","Long-term archive","Temporary working memory","Network routing","Power regulation","1"},
        {"Which planet has prominent rings?","Mars","Earth","Saturn","Mercury","2"},
        {"What is the binary representation of decimal 5?","101","110","111","100","0"},
        {"Which animal is known as the fastest land animal?","Lion","Cheetah","Horse","Leopard","1"},
        {"Which city is famous for the Badshahi Mosque?","Multan","Islamabad","Lahore","Quetta","2"},
        {"What does URL stand for?","Uniform Resource Locator","Universal Record Link","Unified Route List","User Reference Location","0"},
        {"Which sorting algorithm repeatedly swaps adjacent out-of-order items?","Merge sort","Bubble sort","Quick sort","Heap sort","1"},
        {"Which gas do plants absorb during photosynthesis?","Oxygen","Nitrogen","Carbon dioxide","Hydrogen","2"},
        {"Which Pakistani mountain is the second-highest in the world?","Nanga Parbat","K2","Broad Peak","Gasherbrum I","1"},
        {"What does SQL stand for?","Structured Query Language","Simple Question List","System Queue Logic","Standard Quick Link","0"},
        {"Which layer routes packets between networks?","Application","Transport","Network","Presentation","2"},
        {"How many bits are in one byte?","4","8","16","32","1"},
        {"Which instrument measures atmospheric pressure?","Thermometer","Barometer","Hygrometer","Anemometer","1"},
        {"What is the largest mammal on Earth?","African elephant","Blue whale","Giraffe","Orca","1"},
        {"Which country gifted the Statue of Liberty to the United States?","France","Italy","Spain","Canada","0"},
        {"What is the value of pi rounded to two decimal places?","3.12","3.14","3.16","3.18","1"},
        {"Which Android component declares app activities and permissions?","build.gradle","AndroidManifest.xml","strings.xml","settings.gradle","1"},
        {"Which one is a relational database?","Redis","MongoDB","PostgreSQL","Neo4j","2"}
    };

    private int questionIndex = 0;
    private int score = 0;
    private boolean answered = false;
    private TextView progress, question, feedback, scoreView, transcript;
    private LinearLayout options;
    private EditText prompt;
    private TextView aiStatus;
    private Button aiInstallButton;
    private ProgressBar aiProgress;

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private int bg() { return 0xFF17120F; }
    private int panel() { return 0xFF241D18; }
    private int gold() { return 0xFFD9B56D; }
    private int ink() { return 0xFFF5EBDD; }
    private int muted() { return 0xFFB3A08C; }

    @Override protected void onCreate(Bundle state) {
        setTheme(R.style.Theme_Panoti_NoirDetective);
        super.onCreate(state);
        render();
        showQuestion();
    }

    private GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.create("serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true); scroll.setBackgroundColor(bg());
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(24), dp(22), dp(28));
        TextView back = label("CAMPUS QUAD", 11, gold(), true);Icons.start(back, R.drawable.ic_arrow_back, gold(), 16);
        page.addView(back); back.setOnClickListener(v -> finish());
        TextView kicker = label("NOIR DETECTIVE  /  OFFLINE ENGINE", 10, gold(), true);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-1,-2); kp.topMargin=dp(30); page.addView(kicker,kp);
        TextView title = label("THE GAME MASTER.", 31, ink(), true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2); tp.topMargin=dp(8); page.addView(title,tp);
        TextView intro = label("A local quiz and clue companion. The built-in host works without internet; install the optional AI model for generative replies.", 13, muted(), false);
        intro.setLineSpacing(dp(3),1f); LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(7);page.addView(intro,ip);

        LinearLayout aiCard = new LinearLayout(this);
        aiCard.setOrientation(LinearLayout.VERTICAL);
        aiCard.setPadding(dp(16), dp(15), dp(16), dp(15));
        aiCard.setBackground(shape(0xFF1C2420, 0xFF83D9A4, 16));
        LinearLayout.LayoutParams aiCardParams = new LinearLayout.LayoutParams(-1, -2);
        aiCardParams.topMargin = dp(18);
        page.addView(aiCard, aiCardParams);
        TextView aiTitle = label("ON-DEVICE GENERATIVE AI", 12, 0xFF9BE6B6, true);
        aiCard.addView(aiTitle);
        TextView aiDescription = label("Optional one-time download. After installation, the language model runs on this phone without internet or an API key.", 12, ink(), false);
        aiDescription.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams aiDescParams = new LinearLayout.LayoutParams(-1, -2);
        aiDescParams.topMargin = dp(6);
        aiCard.addView(aiDescription, aiDescParams);
        aiStatus = label("", 11, muted(), false);
        LinearLayout.LayoutParams aiStatusParams = new LinearLayout.LayoutParams(-1, -2);
        aiStatusParams.topMargin = dp(9);
        aiCard.addView(aiStatus, aiStatusParams);
        aiProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        aiProgress.setMax(100);
        aiProgress.setVisibility(android.view.View.GONE);
        LinearLayout.LayoutParams aiProgressParams = new LinearLayout.LayoutParams(-1, dp(7));
        aiProgressParams.topMargin = dp(8);
        aiCard.addView(aiProgress, aiProgressParams);
        aiInstallButton = new Button(this);
        aiInstallButton.setAllCaps(false);
        aiInstallButton.setTextColor(bg());
        aiInstallButton.setBackground(shape(0xFF9BE6B6, 0, 12));
        LinearLayout.LayoutParams aiButtonParams = new LinearLayout.LayoutParams(-1, dp(46));
        aiButtonParams.topMargin = dp(10);
        aiCard.addView(aiInstallButton, aiButtonParams);
        aiInstallButton.setOnClickListener(v -> confirmAiDownload());
        refreshAiModelCard();
        if (OfflineAiModelManager.isDownloading(this)) startAiModelDownload();

        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17),dp(17),dp(17),dp(17)); card.setBackground(shape(panel(),gold(),18));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(24);page.addView(card,cp);
        progress=label("CASE 01 / 30",10,gold(),true);card.addView(progress);
        question=label("",21,ink(),true);LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(-1,-2);qp.topMargin=dp(14);card.addView(question,qp);
        options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(-1,-2);op.topMargin=dp(14);card.addView(options,op);
        feedback=label("Choose your answer, detective.",12,muted(),false);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=dp(12);card.addView(feedback,fp);
        scoreView=label("SCORE  /  0",10,gold(),true);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(12);card.addView(scoreView,sp);
        Button next=new Button(this);next.setText("NEXT CASE");next.setAllCaps(false);next.setTextColor(bg());next.setBackground(shape(gold(),0,12));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,dp(48));np.topMargin=dp(14);card.addView(next,np);next.setOnClickListener(v->nextQuestion());

        TextView chatTitle=label("ASK THE GAME MASTER",12,ink(),true);LinearLayout.LayoutParams ctp=new LinearLayout.LayoutParams(-1,-2);ctp.topMargin=dp(27);page.addView(chatTitle,ctp);
        transcript=label("MASTER: I am on duty. Ask for a hint, a clue, a roast, or a quick rule explanation.",12,muted(),false);
        transcript.setPadding(dp(13),dp(13),dp(13),dp(13));transcript.setBackground(shape(panel(),0,14));LinearLayout.LayoutParams trp=new LinearLayout.LayoutParams(-1,-2);trp.topMargin=dp(9);page.addView(transcript,trp);
        LinearLayout chat=new LinearLayout(this);chat.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams chp=new LinearLayout.LayoutParams(-1,dp(52));chp.topMargin=dp(9);page.addView(chat,chp);
        prompt=new EditText(this);prompt.setSingleLine(true);prompt.setTextColor(ink());prompt.setHintTextColor(muted());prompt.setHint("Ask the offline Game Master…");prompt.setTextSize(13);prompt.setBackground(shape(panel(),0,12));chat.addView(prompt,new LinearLayout.LayoutParams(0,-1,1));
        Button send=new Button(this);send.setText("ASK");send.setAllCaps(false);send.setTextColor(bg());send.setBackground(shape(gold(),0,12));LinearLayout.LayoutParams sendp=new LinearLayout.LayoutParams(dp(76),-1);sendp.leftMargin=dp(8);chat.addView(send,sendp);send.setOnClickListener(v->answerPrompt());
        scroll.addView(page);setContentView(scroll);
    }

    private void showQuestion() {
        if (questionIndex >= QUESTIONS.length) { question.setText("CASE FILE CLOSED."); progress.setText("ALL CASES COMPLETE"); feedback.setText("Final score: "+score+" / "+QUESTIONS.length+"."); options.removeAllViews(); return; }
        String[] q=QUESTIONS[questionIndex];progress.setText(String.format(Locale.ROOT,"CASE %02d / %02d",questionIndex+1,QUESTIONS.length));question.setText(q[0]);options.removeAllViews();answered=false;
        String[] letters={"A","B","C","D"};
        for(int i=0;i<4;i++){final int choice=i;TextView option=label(letters[i]+"   "+q[i+1],13,ink(),false);option.setPadding(dp(12),dp(13),dp(12),dp(13));option.setBackground(shape(0xFF31251D,0,11));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(7);options.addView(option,p);option.setOnClickListener(v->choose(choice));}
        feedback.setText("Choose your answer, detective.");scoreView.setText("SCORE  /  "+score);
    }

    private void choose(int choice) {
        if(answered||questionIndex>=QUESTIONS.length)return;answered=true;int correct=Integer.parseInt(QUESTIONS[questionIndex][5]);
        if(choice==correct){score++;feedback.setText("CORRECT. The evidence checks out.");}else feedback.setText("NOT QUITE. Correct answer: "+QUESTIONS[questionIndex][correct+1]+".");
        scoreView.setText("SCORE  /  "+score);
    }

    private void nextQuestion() {
        if(questionIndex>=QUESTIONS.length)return;
        if(!answered){Toast.makeText(this,"Answer this case before moving on.",Toast.LENGTH_SHORT).show();return;}
        questionIndex++;showQuestion();
    }

    private void answerPrompt() {
        String q=prompt.getText().toString().trim();
        if(q.isEmpty())return;
        prompt.setText("");
        if (OfflineAiModelManager.isModelInstalled(this)) {
            transcript.setText("YOU: "+q+"\n\nON-DEVICE AI: Loading the model and thinking…");
            OfflineAiModelManager.generate(this, q, new OfflineAiModelManager.ReplyCallback() {
                @Override public void onStatus(String message) {
                    transcript.setText("YOU: "+q+"\n\nON-DEVICE AI: "+message);
                }
                @Override public void onReply(String reply) {
                    transcript.setText("YOU: "+q+"\n\nGAME MASTER · ON-DEVICE AI:\n"+reply);
                }
                @Override public void onError(String message) {
                    transcript.setText("YOU: "+q+"\n\nON-DEVICE AI UNAVAILABLE: "+message+
                            "\n\nOFFLINE BACKUP HOST: "+replyTo(q));
                }
            });
        } else {
            transcript.setText("YOU: "+q+"\n\nOFFLINE GAME MASTER: "+replyTo(q)+
                    "\n\nTip: install the optional on-device AI above for generative replies.");
        }
    }

    private void refreshAiModelCard() {
        if (aiStatus == null || aiInstallButton == null) return;
        if (OfflineAiModelManager.isModelInstalled(this)) {
            aiStatus.setText("Qwen3-0.6B is installed in this phone's private storage. First reply loads the model.");
            aiInstallButton.setText("AI MODEL INSTALLED  ·  READY TO USE");
            aiInstallButton.setEnabled(false);
        } else {
            aiStatus.setText("Not installed · Download "+OfflineAiModelManager.modelSizeLabel()+" once while online.");
            aiInstallButton.setText("DOWNLOAD OFFLINE AI MODEL  ·  ~586 MB");
            aiInstallButton.setEnabled(true);
        }
    }

    private void confirmAiDownload() {
        new AlertDialog.Builder(this)
                .setTitle("Install the offline AI?")
                .setMessage("PANOTI will download the Qwen3-0.6B language model (about 586 MB) once. Internet is needed only for this download. After installation, Game Master replies are generated on this phone without internet. The model works best on phones with at least 4 GB RAM and enough free memory. The existing offline Game Master remains available either way.")
                .setNegativeButton("NOT NOW", (d, w) -> d.dismiss())
                .setPositiveButton("DOWNLOAD MODEL", (d, w) -> startAiModelDownload())
                .show();
    }

    private void startAiModelDownload() {
        aiInstallButton.setEnabled(false);
        aiProgress.setVisibility(android.view.View.VISIBLE);
        aiProgress.setProgress(0);
        aiStatus.setText("Connecting to the model host… You can leave this screen; the download continues.");
        OfflineAiModelManager.downloadModel(this, new OfflineAiModelManager.DownloadCallback() {
            @Override public void onStatus(String message) { aiStatus.setText(message); }
            @Override public void onProgress(int percent, long downloadedBytes, long totalBytes) {
                aiProgress.setProgress(percent);
                aiStatus.setText("Downloading on-device AI · "+percent+"% ("+
                        android.text.format.Formatter.formatShortFileSize(OfflineGameMasterActivity.this, downloadedBytes)+
                        (totalBytes > 0 ? " / "+android.text.format.Formatter.formatShortFileSize(OfflineGameMasterActivity.this, totalBytes) : "")+")");
            }
            @Override public void onComplete(boolean success, String message) {
                aiProgress.setVisibility(android.view.View.GONE);
                aiStatus.setText(message);
                if (success) {
                    aiInstallButton.setText("AI MODEL INSTALLED  ·  READY TO USE");
                    aiInstallButton.setEnabled(false);
                    Toast.makeText(OfflineGameMasterActivity.this, "Offline AI installed successfully.", Toast.LENGTH_LONG).show();
                } else {
                    aiInstallButton.setText("RETRY AI MODEL DOWNLOAD");
                    aiInstallButton.setEnabled(true);
                    Toast.makeText(OfflineGameMasterActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    @Override protected void onDestroy() {
        OfflineAiModelManager.release();
        super.onDestroy();
    }

    public static String replyTo(String input) {
        String q = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        if(q.isEmpty())return "I'm listening. Ask for a clue, game rule, fitness challenge or a little friendly roast.";
        if(q.contains("imposter"))return "NOIR FILE: compare each player's answers. The Imposter may know the topic but not the exact secret word. Discuss first, then vote together.";
        if(q.contains("mafia"))return "AFTER DARK: the Mafia acts at night. The Doctor protects one player, the Detective checks a suspect, and the town discusses and votes during the day.";
        if(q.contains("hide")||q.contains("seek"))return "SHADOW CAMPUS: hiders stay inside the agreed play zone. The seeker scans a player's tag to mark them found. Keep the boundaries safe and agreed.";
        if(q.contains("barf")||q.contains("pani"))return "STREET CHALLENGE: scan a player's QR tag to freeze them. Follow the round timer and the host's unfreeze decisions.";
        if(q.contains("ludo"))return "NEON SPRINT: roll a six to leave base, follow the track, use safe spaces, and bring each token home with an exact roll. A Turbo Roll gives two dice chances; Shield blocks one capture.";
        if(q.contains("grid")||q.contains("tic")||q.contains("toe"))return "GLITCH ARENA: take turns placing X and O. Complete a row, column or diagonal of three to win. In solo mode, the CPU plays O.";
        if(q.contains("squat")||q.contains("push")||q.contains("fitness")||q.contains("power"))return "CHALLENGE ARENA: the camera counter checks your movement on-device. In Ludo, five squats unlock a Turbo Roll and five push-ups unlock a one-capture Shield. Use a safe space and stop if uncomfortable.";
        if(q.contains("hint")||q.contains("clue"))return "Hint: read every clue twice, compare what each player knows, and watch for contradictions. Ask me about a specific world for its rules.";
        if(q.contains("roast"))return "The Game Master says: your strategy has the confidence of a loading screen at 1%. Even the campus Wi-Fi has moved ahead.";
        if(q.contains("rule")||q.contains("how"))return "Rule desk: take turns, keep moves visible to the crew, respect the agreed play area, and let the room host resolve disputes. Ask me for a specific game's rules.";
        if(q.contains("trivia")||q.contains("question"))return "Detective, the case file above has 30 questions. One point for each correct answer. Finish all cases to see your score.";
        if(q.contains("hello")||q.equals("hi")||q.startsWith("hey"))return "Greetings, player. The campus is quiet, but the leaderboard never sleeps. Which world are we entering?";
        if(q.contains("who are you")||q.contains("your name"))return "I'm PANOTI's offline Game Master. My built-in rules and trivia work without internet; install the optional on-device language model for open-ended generative conversation.";
        return "I heard you. Ask about Imposter, Mafia, Hide & Seek, Barf Pani, Ludo, Grid Battle, fitness power-ups, trivia, hints or rules. Install the optional on-device model for more open-ended answers.";
    }
}
