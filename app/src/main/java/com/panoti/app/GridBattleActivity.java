package com.panoti.app;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Fully offline 3x3 Grid Battle. Supports pass-and-play and an unbeatable local CPU opponent. */
public class GridBattleActivity extends AppCompatActivity {
    private static final char EMPTY = ' ';
    private final char[] board = new char[9];
    private final Button[] cells = new Button[9];
    private boolean vsCpu = false;
    private boolean gameOver = false;
    private char turn = 'X';
    private int xWins = 0, oWins = 0, draws = 0;
    private int roundVersion = 0;
    private TextView status, score;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private int lime() { return 0xFFB6FF3B; }
    private int pink() { return 0xFFFF4FD8; }
    private int ink() { return 0xFFF4F1FA; }
    private int muted() { return 0xFFAAA6B8; }
    private int panel() { return 0xFF171522; }

    @Override protected void onCreate(Bundle state) {
        setTheme(R.style.Theme_Panoti_ArcadeGlitch);
        super.onCreate(state);
        render();
        chooseMode();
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
        t.setTypeface(Typeface.create("sans-serif-condensed", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFF09080F);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(25), dp(22), dp(25));
        page.setBackgroundColor(0xFF09080F);
        TextView back = label("CAMPUS QUAD", 11, lime(), true);Icons.start(back, R.drawable.ic_arrow_back, lime(), 16);
        page.addView(back); back.setOnClickListener(v -> finish());
        TextView world = label("8-BIT GLITCH ARENA  /  OFFLINE WORLD", 10, pink(), true);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-1,-2); wp.topMargin=dp(34); page.addView(world,wp);
        TextView title = label("GRID BATTLE.", 34, ink(), true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(7);page.addView(title,tp);
        TextView intro = label("A quick tactical showdown. No account, internet or room required.",13,muted(),false);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(6);page.addView(intro,ip);
        status=label("X'S TURN",16,lime(),true);status.setGravity(Gravity.CENTER);
        status.setPadding(0,dp(18),0,dp(8));page.addView(status);
        score=label("",11,muted(),true);score.setGravity(Gravity.CENTER);page.addView(score);
        LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,-2);gp.topMargin=dp(18);page.addView(grid,gp);
        for(int r=0;r<3;r++){
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(104));if(r>0)rp.topMargin=dp(8);grid.addView(row,rp);
            for(int c=0;c<3;c++){
                final int index=r*3+c;Button b=new Button(this);cells[index]=b;
                b.setText("");b.setTextSize(34);b.setTypeface(Typeface.DEFAULT_BOLD);b.setAllCaps(false);
                b.setTextColor(lime());b.setBackground(shape(panel(),0xFF343044,15));
                LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-1,1);if(c>0)bp.leftMargin=dp(8);row.addView(b,bp);
                b.setOnClickListener(v->play(index));
            }
        }
        Button reset=new Button(this);reset.setText("NEW ROUND");reset.setAllCaps(false);reset.setTextColor(0xFF09080F);reset.setBackground(shape(lime(),0,13));
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,dp(50));np.topMargin=dp(22);page.addView(reset,np);reset.setOnClickListener(v->newRound());
        Button mode=new Button(this);mode.setText("CHANGE GAME MODE");mode.setAllCaps(false);mode.setTextColor(ink());mode.setBackground(shape(panel(),pink(),13));
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(48));mp.topMargin=dp(9);page.addView(mode,mp);mode.setOnClickListener(v->chooseMode());
        scroll.addView(page);setContentView(scroll);updateScore();
    }

    private void chooseMode() {
        new AlertDialog.Builder(this).setTitle("CHOOSE YOUR MATCH")
                .setItems(new String[]{"PASS & PLAY  /  TWO PLAYERS","CHALLENGE THE CPU  /  SOLO"},(d,which)->{
                    vsCpu=which==1; xWins=0;oWins=0;draws=0;newRound();
                }).setCancelable(false).show();
    }

    private void play(int index) {
        if(gameOver||board[index]!=EMPTY||(vsCpu&&turn=='O'))return;
        place(index,turn);
        if(!gameOver&&vsCpu&&turn=='O'){
            status.setText("CPU IS THINKING…");
            final int scheduledRound=roundVersion;
            cells[0].postDelayed(()->{
                if(roundVersion==scheduledRound&&!gameOver&&turn=='O'){int move=bestMove();if(move>=0)place(move,'O');}
            },280);
        }
    }

    private void place(int index,char mark) {
        board[index]=mark;cells[index].setText(String.valueOf(mark));
        cells[index].setTextColor(mark=='X'?lime():pink());
        if(winner(mark)){
            gameOver=true;if(mark=='X')xWins++;else oWins++;
            status.setText((mark=='X'?"X":"O")+(vsCpu&&mark=='O'?" CPU":"")+" WINS THIS ROUND!");
            updateScore();return;
        }
        if(full()){gameOver=true;draws++;status.setText("DRAW. WELL PLAYED.");updateScore();return;}
        turn=mark=='X'?'O':'X';
        status.setText(turn+(vsCpu&&turn=='O'?" / CPU'S TURN":"'S TURN"));
        updateScore();
    }

    private boolean winner(char p) {
        int[][] lines={{0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}};
        for(int[] line:lines)if(board[line[0]]==p&&board[line[1]]==p&&board[line[2]]==p)return true;
        return false;
    }
    private boolean full(){for(char c:board)if(c==EMPTY)return false;return true;}
    private int bestMove(){
        int best=-1000,move=-1;
        for(int i=0;i<9;i++)if(board[i]==EMPTY){board[i]='O';int value=minimax(false,0);board[i]=EMPTY;if(value>best){best=value;move=i;}}
        return move;
    }
    private int minimax(boolean cpu,int depth){
        if(winner('O'))return 10-depth;if(winner('X'))return depth-10;if(full())return 0;
        int best=cpu?-1000:1000;
        for(int i=0;i<9;i++)if(board[i]==EMPTY){board[i]=cpu?'O':'X';int value=minimax(!cpu,depth+1);board[i]=EMPTY;best=cpu?Math.max(best,value):Math.min(best,value);}
        return best;
    }
    private void newRound(){
        roundVersion++;
        for(int i=0;i<9;i++){board[i]=EMPTY;if(cells[i]!=null){cells[i].setText("");cells[i].setEnabled(true);}}
        turn='X';gameOver=false;status.setText("X'S TURN");updateScore();
    }
    private void updateScore(){if(score!=null)score.setText("X  "+xWins+"     DRAWS  "+draws+"     "+(vsCpu?"CPU":"O")+"  "+oWins);}
}
