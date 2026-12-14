package com.panoti.app;

import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
    private int color(int id) { return ContextCompat.getColor(this, id); }
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); getWindow().setStatusBarColor(color(R.color.panoti_bg)); getWindow().setNavigationBarColor(color(R.color.panoti_bg)); showHome();
    }
    private GradientDrawable shape(int fill, int stroke, int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(fill); d.setCornerRadius(dp(radius)); if(stroke!=0)d.setStroke(dp(1),stroke); return d; }
    private TextView text(String value,int size,int tint,boolean bold) { TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(tint); t.setTypeface(Typeface.create(bold?"sans-serif-condensed":"sans-serif",bold?Typeface.BOLD:Typeface.NORMAL)); return t; }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void pad(View v,int l,int t,int r,int b){v.setPadding(dp(l),dp(t),dp(r),dp(b));}
    private void showHome(){
        int bg=color(R.color.panoti_bg),surface=color(R.color.panoti_surface),lime=color(R.color.panoti_lime),white=color(R.color.panoti_text),muted=color(R.color.panoti_muted);
        LinearLayout root=column();root.setBackgroundColor(bg);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout content=column();pad(content,22,18,22,24);
        LinearLayout top=row();TextView brand=text("PANOTI.",27,lime,true);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));FirebaseUser signedInUser = FirebaseAuth.getInstance().getCurrentUser();String initials = signedInUser != null && signedInUser.getEmail() != null && !signedInUser.getEmail().isEmpty() ? signedInUser.getEmail().substring(0,1).toUpperCase() : "P";TextView avatar=text(initials,13,bg,true);avatar.setGravity(Gravity.CENTER);avatar.setBackground(shape(lime,0,18));top.addView(avatar,new LinearLayout.LayoutParams(dp(42),dp(42)));avatar.setOnClickListener(v->{FirebaseAuth.getInstance().signOut();startActivity(new android.content.Intent(this,AuthActivity.class));finish();});if(signedInUser!=null){FirebaseFirestore.getInstance().collection("users").document(signedInUser.getUid()).get().addOnSuccessListener(snapshot->{String displayName=snapshot.getString("displayName");if(displayName!=null&&!displayName.trim().isEmpty())avatar.setText(displayName.trim().substring(0,1).toUpperCase());});}content.addView(top);
        TextView eyebrow=text("CAMPUS GAME CLUB  /  01",10,muted,true);LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-2,-2);ep.topMargin=dp(30);content.addView(eyebrow,ep);
        TextView headline=text("READY TO\nCAUSE CHAOS?",35,white,true);headline.setLineSpacing(dp(1),1f);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(8);content.addView(headline,hp);
        TextView sub=text("Your campus. Your crew. Our rules.",14,muted,false);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(8);content.addView(sub,sp);
        LinearLayout actions=row();LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(54));ap.topMargin=dp(22);TextView create=text("＋  CREATE ROOM",13,bg,true);create.setGravity(Gravity.CENTER);create.setBackground(shape(lime,0,15));actions.addView(create,new LinearLayout.LayoutParams(0,-1,1));TextView join=text("JOIN  ↗",13,white,true);join.setGravity(Gravity.CENTER);join.setBackground(shape(surface,0,15));LinearLayout.LayoutParams jp=new LinearLayout.LayoutParams(0,-1,0.78f);jp.leftMargin=dp(10);actions.addView(join,jp);content.addView(actions,ap);
        TextView section=text("PICK YOUR GAME",12,muted,true);LinearLayout.LayoutParams secp=new LinearLayout.LayoutParams(-1,-2);secp.topMargin=dp(30);content.addView(section,secp);
        content.addView(gameCard("01","IMPOSTER","One word. One liar. Zero trust.","🎭",color(R.color.panoti_purple),"Imposter"));content.addView(gameCard("02","HIDE & SEEK","Run smart. Stay in the zone.","⌖",color(R.color.panoti_cyan),"Hide & Seek"));content.addView(gameCard("03","BARF PANI","Freeze them. Free your team.","❄",lime,"Barf Pani"));content.addView(gameCard("04","MAFIA","Trust nobody after dark.","♠",0xFFFF8B65,"Mafia"));
        LinearLayout footer=row();footer.setGravity(Gravity.CENTER);footer.setBackground(shape(surface,0,18));pad(footer,14,15,14,15);footer.addView(text("✦  THE PANOTI TITLE IS WAITING FOR SOMEONE",10,muted,true));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=dp(20);content.addView(footer,fp);
        scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout nav=row();nav.setGravity(Gravity.CENTER);nav.setBackgroundColor(surface);pad(nav,10,12,10,12);String[] labels={"⌂  PLAY","♧  FRIENDS","▤  SCORES","◉  PROFILE"};for(int i=0;i<labels.length;i++){TextView n=text(labels[i],11,i==0?lime:muted,true);n.setGravity(Gravity.CENTER);nav.addView(n,new LinearLayout.LayoutParams(0,dp(30),1));}root.addView(nav);setContentView(root);
        create.setOnClickListener(v->{android.content.Intent intent=new android.content.Intent(this,RoomSetupActivity.class);intent.putExtra(RoomSetupActivity.EXTRA_MODE,"create");startActivity(intent);});join.setOnClickListener(v->{android.content.Intent intent=new android.content.Intent(this,RoomSetupActivity.class);intent.putExtra(RoomSetupActivity.EXTRA_MODE,"join");startActivity(intent);});
    }
    private View gameCard(String number,String title,String desc,String glyph,int accent,String game){
        LinearLayout card=row();card.setBackground(shape(color(R.color.panoti_surface),0,18));pad(card,15,14,15,14);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(11);
        LinearLayout icon=column();icon.setGravity(Gravity.CENTER);icon.setBackground(shape(0x22222222,accent,15));TextView symbol=text(glyph,25,accent,true);symbol.setGravity(Gravity.CENTER);icon.addView(symbol);card.addView(icon,new LinearLayout.LayoutParams(dp(54),dp(58)));
        LinearLayout info=column();LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,-2,1);ip.leftMargin=dp(14);card.addView(info,ip);info.addView(text(number+"  /  GAME",9,accent,true));TextView name=text(title,17,color(R.color.panoti_text),true);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(3);info.addView(name,np);TextView detail=text(desc,11,color(R.color.panoti_muted),false);LinearLayout.LayoutParams dpv=new LinearLayout.LayoutParams(-1,-2);dpv.topMargin=dp(3);info.addView(detail,dpv);card.addView(text("↗",22,accent,true));card.setOnClickListener(v->{if("Imposter".equals(game)){android.content.Intent intent=new android.content.Intent(this,RoomSetupActivity.class);intent.putExtra(RoomSetupActivity.EXTRA_MODE,"create");intent.putExtra(RoomSetupActivity.EXTRA_GAME_TYPE,game);startActivity(intent);}else{toast(game+" gameplay is in a later milestone.");}});card.setTag(game);card.setLayoutParams(cp);return card;
    }
    private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
}
