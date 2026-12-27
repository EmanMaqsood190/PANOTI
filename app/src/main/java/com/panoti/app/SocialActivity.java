package com.panoti.app;

import java.util.Locale;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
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
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

public class SocialActivity extends AppCompatActivity {
    public static final String EXTRA_TAB = "social_tab";
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private ListenerRegistration incomingListener;
    private ListenerRegistration outgoingListener;
    private ListenerRegistration leaderboardListener;
    private ListenerRegistration acceptedIncomingListener;
    private ListenerRegistration acceptedOutgoingListener;
    private final Set<String> acceptedIncoming = new HashSet<>();
    private final Set<String> acceptedOutgoing = new HashSet<>();
    private LinearLayout body;
    private EditText usernameInput;
    private String uid;
    private String tab;

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }
    private int color(int id) { return ContextCompat.getColor(this, id); }
    private GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(fill); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke); return d;
    }
    private TextView text(String value, int size, int tint, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(tint);
        t.setTypeface(Typeface.create("sans-serif-condensed", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) { finish(); return; }
        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        tab = getIntent().getStringExtra(EXTRA_TAB);
        if (tab == null) tab = "FRIENDS";
        render();
        if ("FRIENDS".equals(tab)) listenRequests();
    }

    private void render() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(color(R.color.panoti_bg));
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(25), dp(22), dp(32));
        TextView back = text("BACK TO PANOTI", 11, color(R.color.panoti_lime), true);Icons.start(back, R.drawable.ic_arrow_back, color(R.color.panoti_lime), 16);
        page.addView(back); back.setOnClickListener(v -> finish());
        TextView brand = text("PANOTI.", 28, color(R.color.panoti_lime), true);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1,-2); bp.topMargin=dp(20); page.addView(brand,bp);
        TextView kicker = text("CAMPUS GAME CLUB  /  "+tab,10,color(R.color.panoti_muted),true);
        LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(-1,-2);kp.topMargin=dp(30);page.addView(kicker,kp);
        TextView title = text("FRIENDS".equals(tab) ? "YOUR CREW." : "THE SCOREBOARD.",34,color(R.color.panoti_text),true);
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(5);page.addView(title,tp);
        TextView intro = text("FRIENDS".equals(tab) ? "Find your people by their PANOTI username. No phone numbers, no awkward searches." : "Reputation is earned in the field. The campus remembers.",13,color(R.color.panoti_muted),false);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(7);page.addView(intro,ip);
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams bodyParams=new LinearLayout.LayoutParams(-1,-2);bodyParams.topMargin=dp(24);page.addView(body,bodyParams);
        scroll.addView(page); setContentView(scroll);
        if ("FRIENDS".equals(tab)) renderFriends(); else renderScores();
    }

    private void section(String label) {
        TextView t=text(label,11,color(R.color.panoti_lime),true);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(22);p.bottomMargin=dp(8);body.addView(t,p);
    }
    private void renderFriends() {
        section("ADD TO YOUR CREW");
        LinearLayout search=new LinearLayout(this);search.setGravity(Gravity.CENTER_VERTICAL);
        usernameInput=new EditText(this);usernameInput.setSingleLine(true);usernameInput.setTextSize(14);
        usernameInput.setTextColor(color(R.color.panoti_text));usernameInput.setHintTextColor(color(R.color.panoti_muted));
        usernameInput.setHint("@username");usernameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        usernameInput.setPadding(dp(14),0,dp(10),0);usernameInput.setBackground(shape(color(R.color.panoti_surface),color(R.color.panoti_surface_2),13));
        search.addView(usernameInput,new LinearLayout.LayoutParams(0,dp(52),1));
        TextView find=text("FIND",11,color(R.color.panoti_bg),true);find.setGravity(Gravity.CENTER);
        find.setBackground(shape(color(R.color.panoti_lime),0,12));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(dp(78),dp(52));fp.leftMargin=dp(8);search.addView(find,fp);
        body.addView(search);find.setOnClickListener(v -> findPlayer());
        section("INCOMING REQUESTS");
        LinearLayout incoming=new LinearLayout(this);incoming.setOrientation(LinearLayout.VERTICAL);incoming.setTag("incoming");body.addView(incoming);
        section("SENT REQUESTS");
        LinearLayout outgoing=new LinearLayout(this);outgoing.setOrientation(LinearLayout.VERTICAL);outgoing.setTag("outgoing");body.addView(outgoing);
        section("YOUR FRIENDS");
        LinearLayout friends=new LinearLayout(this);friends.setOrientation(LinearLayout.VERTICAL);friends.setTag("friends");body.addView(friends);
    }

    private void findPlayer() {
        String username=usernameInput.getText().toString().trim().replace("@","").toLowerCase(Locale.ROOT);
        if(username.length()<3){usernameInput.setError("Enter at least 3 characters");return;}
        db.collection("publicProfiles").whereEqualTo("username",username).limit(1).get()
                .addOnSuccessListener(result -> {
                    if(result.isEmpty()){toast("No player found with that username.");return;}
                    DocumentSnapshot player=result.getDocuments().get(0);String target=player.getId();
                    if(uid.equals(target)){toast("That's you. Main character energy.");return;}
                    String requestId=uid+"_"+target;
                    Map<String,Object> request=new HashMap<>();request.put("fromUid",uid);request.put("toUid",target);
                    request.put("status","PENDING");request.put("createdAt", FieldValue.serverTimestamp());
                    db.collection("friendRequests").document(requestId).get().addOnSuccessListener(existing -> {
                        if(existing.exists()){toast("You've already sent a request to this player.");return;}
                        db.collection("friendRequests").document(requestId).set(request)
                                .addOnSuccessListener(unused -> toast("Request sent to "+player.getString("displayName")+"."))
                                .addOnFailureListener(error -> toast(error.getLocalizedMessage()));
                    });
                }).addOnFailureListener(error -> toast(error.getLocalizedMessage()));
    }

    private void listenRequests() {
        incomingListener=db.collection("friendRequests").whereEqualTo("toUid",uid).addSnapshotListener((snapshots,error)->{
            if(error!=null){toast(error.getLocalizedMessage());return;}
            LinearLayout list=(LinearLayout)body.findViewWithTag("incoming");list.removeAllViews();
            if(snapshots==null||snapshots.isEmpty()){empty(list,"No incoming requests. Your crew will find you.");return;}
            for(DocumentSnapshot request:snapshots.getDocuments()){
                if(!"PENDING".equals(request.getString("status")))continue;
                String from=request.getString("fromUid");
                db.collection("publicProfiles").document(from).get().addOnSuccessListener(profile->{
                    String name=profile.getString("displayName");String username=profile.getString("username");
                    requestCard(list,(name==null?"Player":name)+"  @"+(username==null?"player":username),
                            "ACCEPT",()->acceptRequest(request.getId(),from));
                });
            }
        });
        outgoingListener=db.collection("friendRequests").whereEqualTo("fromUid",uid).addSnapshotListener((snapshots,error)->{
            if(error!=null)return;
            LinearLayout list=(LinearLayout)body.findViewWithTag("outgoing");list.removeAllViews();
            if(snapshots==null||snapshots.isEmpty()){empty(list,"No requests sent.");return;}
            for(DocumentSnapshot request:snapshots.getDocuments()){
                String to=request.getString("toUid");String status=request.getString("status");
                db.collection("publicProfiles").document(to).get().addOnSuccessListener(profile->{
                    String name=profile.getString("displayName");
                    requestCard(list,(name==null?"Player":name)+"  /  "+(status==null?"PENDING":status),"",null);
                });
            }
        });
        acceptedIncomingListener=db.collection("friendRequests").whereEqualTo("status","ACCEPTED").whereEqualTo("toUid",uid)
                .addSnapshotListener((snapshots,error)->updateAcceptedFriends(snapshots,error,false));
        acceptedOutgoingListener=db.collection("friendRequests").whereEqualTo("status","ACCEPTED").whereEqualTo("fromUid",uid)
                .addSnapshotListener((snapshots,error)->updateAcceptedFriends(snapshots,error,true));
    }

    private void updateAcceptedFriends(com.google.firebase.firestore.QuerySnapshot snapshots,
                                        Exception error, boolean outgoing) {
        if (error != null || snapshots == null) return;
        Set<String> destination = outgoing ? acceptedOutgoing : acceptedIncoming;
        destination.clear();
        for (DocumentSnapshot request : snapshots.getDocuments()) {
            String friend = outgoing ? request.getString("toUid") : request.getString("fromUid");
            if (friend != null) destination.add(friend);
        }
        renderAcceptedFriends();
    }

    private void renderAcceptedFriends() {
        LinearLayout list = (LinearLayout) body.findViewWithTag("friends");
        list.removeAllViews();
        Set<String> all = new LinkedHashSet<>();
        all.addAll(acceptedIncoming);
        all.addAll(acceptedOutgoing);
        if (all.isEmpty()) {
            empty(list, "Your crew list is empty. Send a request to change that.");
            return;
        }
        for (String friend : all) {
            db.collection("publicProfiles").document(friend).get().addOnSuccessListener(profile -> {
                String name = profile.getString("displayName");
                String username = profile.getString("username");
                requestCard(list, (name == null ? "Player" : name) + "  @" +
                        (username == null ? "player" : username), "CREW", null);
            });
        }
    }

    private void acceptRequest(String requestId,String fromUid) {
        db.collection("friendRequests").document(requestId).update("status","ACCEPTED")
                .addOnSuccessListener(unused->toast("You're officially crew."))
                .addOnFailureListener(error->toast(error.getLocalizedMessage()));
    }
    private void requestCard(LinearLayout list,String label,String action,Runnable click) {
        LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(14),dp(13),dp(14),dp(13));
        card.setBackground(shape(color(R.color.panoti_surface),color(R.color.panoti_surface_2),14));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(7);list.addView(card,cp);
        TextView name=text(label,13,color(R.color.panoti_text),true);card.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        if(action!=null&&!action.isEmpty()){TextView button=text(action,10,color(R.color.panoti_lime),true);card.addView(button);if(click!=null)button.setOnClickListener(v->click.run());}
    }
    private void empty(LinearLayout list,String message){TextView t=text(message,12,color(R.color.panoti_muted),false);t.setPadding(dp(4),dp(10),dp(4),dp(10));list.addView(t);}
    private void renderScores(){section("TOP PLAYERS");TextView loading=text("LOADING THE CAMPUS BOARD...",11,color(R.color.panoti_muted),true);body.addView(loading);
        leaderboardListener=db.collection("publicProfiles").orderBy("score", Query.Direction.DESCENDING).limit(25)
                .addSnapshotListener((snapshots,error)->{body.removeView(loading);if(error!=null){empty(body,"Scores will appear as players finish games.");return;}
                    if(snapshots==null||snapshots.isEmpty()){empty(body,"No champions yet. The first title is yours.");return;}
                    body.removeAllViews();section("TOP 25  /  CAMPUS RANKINGS");int rank=1;
                    for(DocumentSnapshot player:snapshots.getDocuments()){String name=player.getString("displayName");Long score=player.getLong("score");
                        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(14),dp(14),dp(14));row.setBackground(shape(color(R.color.panoti_surface),0,13));
                        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(7);body.addView(row,rp);
                        TextView number=text(String.format(java.util.Locale.US,"%02d",rank++),17,rank==2?color(R.color.panoti_lime):color(R.color.panoti_muted),true);row.addView(number);
                        TextView playerName=text(name==null?"PLAYER":name.toUpperCase(Locale.ROOT),13,color(R.color.panoti_text),true);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1);np.leftMargin=dp(14);row.addView(playerName,np);
                        row.addView(text((score==null?0:score)+" XP",11,color(R.color.panoti_lime),true));
                    }
                });
    }
    private void toast(String message){Toast.makeText(this,message==null?"PANOTI update":message,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy(){if(incomingListener!=null)incomingListener.remove();if(outgoingListener!=null)outgoingListener.remove();if(acceptedIncomingListener!=null)acceptedIncomingListener.remove();if(acceptedOutgoingListener!=null)acceptedOutgoingListener.remove();if(leaderboardListener!=null)leaderboardListener.remove();super.onDestroy();}
}
