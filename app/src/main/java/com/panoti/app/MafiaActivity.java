package com.panoti.app;

import java.util.Locale;

import android.app.AlertDialog;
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
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Random;

public class MafiaActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID="mafia_room_id";
    private final FirebaseFirestore db=FirebaseFirestore.getInstance();
    private final List<ListenerRegistration> listeners=new ArrayList<>();
    private final List<Map<String,Object>> members=new ArrayList<>();
    private String roomId,uid,hostUid,phase="LOBBY",role="UNKNOWN";
    private int round=0,votes=0;
    private LinearLayout body,roster,actions;
    private TextView phaseLabel,roleCard,voteLabel;
    private ListenerRegistration hostVotesRegistration;
    private boolean roleLoaded=false;
    private boolean voteSubmitted=false;
    private boolean nightActionSubmitted=false;
    private final Set<Integer> scoredRounds=new HashSet<>();

    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private int color(int id){return WorldTheme.colorForGame(this,id,getIntent().getStringExtra(WorldTheme.EXTRA_GAME_TYPE));}
    private GradientDrawable shape(int fill,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private TextView text(String s,int size,int tint,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(tint);t.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));return t;}

    @Override protected void onCreate(Bundle state){setTheme(WorldTheme.themeForGame(getIntent().getStringExtra(WorldTheme.EXTRA_GAME_TYPE)));super.onCreate(state);roomId=getIntent().getStringExtra(EXTRA_ROOM_ID);if(roomId==null||FirebaseAuth.getInstance().getCurrentUser()==null){finish();return;}uid=FirebaseAuth.getInstance().getCurrentUser().getUid();render();listen();}
    private void render(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(color(R.color.panoti_bg));
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(22),dp(24),dp(22),dp(32));
        TextView back=text("ROOM LOBBY", 11, color(R.color.panoti_lime), true);Icons.start(back, R.drawable.ic_arrow_back, color(R.color.panoti_lime), 16);body.addView(back);back.setOnClickListener(v->finish());
        TextView brand=text("PANOTI.",27,color(R.color.panoti_lime),true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(20);body.addView(brand,bp);
        TextView kicker=text("AFTER DARK  /  SOCIAL DEDUCTION",10,color(R.color.panoti_muted),true);LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(-1,-2);kp.topMargin=dp(28);body.addView(kicker,kp);
        TextView title=text("MAFIA.",40,color(R.color.panoti_text),true);body.addView(title);
        TextView subtitle=text("The town sleeps. Someone doesn't.",13,color(R.color.panoti_muted),false);body.addView(subtitle);
        LinearLayout secret=new LinearLayout(this);secret.setOrientation(LinearLayout.VERTICAL);secret.setPadding(dp(16),dp(17),dp(16),dp(17));secret.setBackground(shape(color(R.color.panoti_surface),color(R.color.panoti_purple),18));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(22);body.addView(secret,rp);
        phaseLabel=text("WAITING FOR THE HOST",10,color(R.color.panoti_lime),true);secret.addView(phaseLabel);
        roleCard=text("YOUR ROLE IS HIDDEN",24,color(R.color.panoti_text),true);LinearLayout.LayoutParams rcp=new LinearLayout.LayoutParams(-1,-2);rcp.topMargin=dp(9);secret.addView(roleCard,rcp);
        voteLabel=text("Your role is private. Keep it secret.",12,color(R.color.panoti_muted),false);LinearLayout.LayoutParams vlp=new LinearLayout.LayoutParams(-1,-2);vlp.topMargin=dp(7);secret.addView(voteLabel,vlp);
        actions=new LinearLayout(this);actions.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(18);body.addView(actions,ap);
        TextView rosterTitle=text("THE TOWN",11,color(R.color.panoti_text),true);LinearLayout.LayoutParams rtp=new LinearLayout.LayoutParams(-1,-2);rtp.topMargin=dp(28);body.addView(rosterTitle,rtp);
        roster=new LinearLayout(this);roster.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(9);body.addView(roster,lp);
        scroll.addView(body);setContentView(scroll);
    }
    private void listen(){
        com.google.firebase.firestore.DocumentReference room=db.collection("rooms").document(roomId);
        listeners.add(room.addSnapshotListener((snapshot,error)->{if(error!=null){toast(error.getLocalizedMessage());return;}if(snapshot==null||!snapshot.exists()){finish();return;}
            hostUid=snapshot.getString("hostUid");
            if(isHost()&&hostVotesRegistration==null){
                hostVotesRegistration=room.collection("votes").addSnapshotListener((voteSnapshot,voteError)->{
                    if(voteError==null&&voteSnapshot!=null){votes=voteSnapshot.size();if(voteLabel!=null&&"VOTING".equals(phase))voteLabel.setText(votes+" / "+activePlayers().size()+" votes submitted.");}
                });
            }
            Map<String,Object> game=(Map<String,Object>)snapshot.get("gameState");
            if(game!=null){phase=String.valueOf(game.get("phase"));round=game.get("round") instanceof Number?((Number)game.get("round")).intValue():0;phaseLabel.setText("ROUND "+round+"  /  "+phase.replace('_',' '));refreshActions();awardParticipationXp();}else{refreshActions();}
        }));
        listeners.add(room.collection("members").addSnapshotListener((snapshots,error)->{if(error!=null){toast(error.getLocalizedMessage());return;}members.clear();roster.removeAllViews();if(snapshots!=null)for(DocumentSnapshot d:snapshots.getDocuments()){Map<String,Object> m=new HashMap<>(d.getData());m.put("_uid",d.getId());members.add(m);String name=d.getString("displayName");TextView row=text((d.getId().equals(hostUid)?"HOST MODERATOR  /  ":"TOWN MEMBER  /  ")+(name==null?"Player":name),12,color(R.color.panoti_text),true);row.setPadding(dp(13),dp(13),dp(13),dp(13));row.setBackground(shape(color(R.color.panoti_surface),0,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);roster.addView(row,p);}refreshActions();}));
        listeners.add(room.collection("private").document(uid).addSnapshotListener((snapshot,error)->{if(error!=null)return;if(snapshot!=null&&snapshot.exists()&&"MAFIA".equals(snapshot.getString("game"))){role=snapshot.getString("role");roleLoaded=true;roleCard.setText(role==null?"ROLE ASSIGNED":role.replace('_',' '));roleCard.setTextColor("MAFIA".equals(role)?0xFFFF786F:"DOCTOR".equals(role)?color(R.color.panoti_cyan):color(R.color.panoti_lime));String result=snapshot.getString("investigationResult");voteLabel.setText(result==null?roleHint(role):"INVESTIGATION  /  "+result);awardParticipationXp();}}));
        listeners.add(room.collection("nightActions").document(uid).addSnapshotListener((snapshot,error)->{
            if(error==null){nightActionSubmitted=snapshot!=null&&snapshot.exists();if("NIGHT".equals(phase))refreshActions();}
        }));
        listeners.add(room.collection("votes").document(uid).addSnapshotListener((snapshot,error)->{
            if(error==null){voteSubmitted=snapshot!=null&&snapshot.exists();if("VOTING".equals(phase))refreshActions();}
        }));

    }
    private void awardParticipationXp(){
        if(isHost()||!("RESULT".equals(phase)||"GAME_OVER".equals(phase))||!roleLoaded||round<=0||scoredRounds.contains(round))return;
        scoredRounds.add(round);
        db.collection("publicProfiles").document(uid).update("score",FieldValue.increment(10))
                .addOnFailureListener(error->{scoredRounds.remove(round);toast("Round XP could not sync.");});
    }
    private String roleHint(String r){if("MAFIA".equals(r))return "You are the threat. Coordinate your night choice.";if("DOCTOR".equals(r))return "Protect one player during the night.";if("DETECTIVE".equals(r))return "Investigate one player during the night.";return "You are the town. Find the mafia before they take over.";}
    private List<Map<String,Object>> activePlayers(){List<Map<String,Object>> out=new ArrayList<>();for(Map<String,Object> m:members)if(!uidOf(m).equals(hostUid)&&!Boolean.TRUE.equals(m.get("isEliminated")))out.add(m);return out;}
    private String uidOf(Map<String,Object> m){Object id=m.get("_uid");return id==null?"":String.valueOf(id);}
    private boolean isHost(){return uid!=null&&uid.equals(hostUid);}
    private void refreshActions(){
        if(actions==null)return;actions.removeAllViews();
        if(isHost()&&("LOBBY".equals(phase)||"RESULT".equals(phase)||"GAME_OVER".equals(phase)))action("START A NEW NIGHT",this::startGame);
        if(isHost()&&"NIGHT".equals(phase))action("SUNRISE  /  RESOLVE NIGHT",this::resolveNight);
        if(isHost()&&"DAY".equals(phase))action("OPEN TOWN VOTE",this::openVoting);
        if(isHost()&&"VOTING".equals(phase))action("COUNT THE VOTES",this::resolveVotes);
        if(!isHost()&&"NIGHT".equals(phase)&&roleLoaded&&!"VILLAGER".equals(role)&&!nightActionSubmitted)action("MAKE YOUR NIGHT CHOICE",this::nightChoice);
        if(!isHost()&&"VOTING".equals(phase)&&!voteSubmitted)addVoteChoices();
        if(isHost()&&("RESULT".equals(phase)||"GAME_OVER".equals(phase)))action("PLAY AGAIN",this::startGame);
    }
     private void action(String label,Runnable run){TextView b=text(label,12,color(R.color.panoti_bg),true);b.setGravity(Gravity.CENTER);b.setPadding(dp(15),dp(17),dp(15),dp(17));b.setBackground(shape(color(R.color.panoti_lime),0,13));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);actions.addView(b,p);b.setOnClickListener(v->run.run());}
    private void startGame(){
        if(!isHost())return;List<Map<String,Object>> players=new ArrayList<>();for(Map<String,Object> member:members)if(!uidOf(member).equals(hostUid))players.add(member);if(players.size()<5){toast("Mafia needs at least five players plus the host moderator.");return;}
        List<Map<String,Object>> shuffled=new ArrayList<>(players);java.util.Collections.shuffle(shuffled);
        int mafiaCount=players.size()>=8?2:1;WriteBatch batch=db.batch();int assigned=0;
        for(Map<String,Object> player:shuffled){String playerUid=uidOf(player);String playerRole;
            batch.update(db.collection("rooms").document(roomId).collection("members").document(playerUid),"isEliminated",false);
            if(assigned<mafiaCount){playerRole="MAFIA";assigned++;}else if(assigned==mafiaCount){playerRole="DOCTOR";assigned++;}else if(assigned==mafiaCount+1){playerRole="DETECTIVE";assigned++;}else playerRole="VILLAGER";
            Map<String,Object> secret=new HashMap<>();secret.put("game","MAFIA");secret.put("round",round+1);secret.put("role",playerRole);secret.put("assignedAt",FieldValue.serverTimestamp());
            batch.set(db.collection("rooms").document(roomId).collection("private").document(playerUid),secret);
        }
        Map<String,Object> state=new HashMap<>();state.put("type","MAFIA");state.put("phase","NIGHT");state.put("round",round+1);state.put("nightResolved",false);state.put("startedAt",FieldValue.serverTimestamp());
        batch.update(db.collection("rooms").document(roomId),"gameState",state);
        batch.commit().addOnSuccessListener(v->toast("Night falls. Check your secret role.")).addOnFailureListener(e->toast(e.getLocalizedMessage()));
    }
    private void nightChoice(){
        List<String> names=new ArrayList<>();List<String> ids=new ArrayList<>();for(Map<String,Object> p:activePlayers()){String id=uidOf(p);if(!id.equals(uid)){ids.add(id);names.add(String.valueOf(p.get("displayName")));}}
        if(ids.isEmpty())return;new AlertDialog.Builder(this).setTitle("Choose a night target").setItems(names.toArray(new String[0]),(dialog,which)->{
            Map<String,Object> choice=new HashMap<>();choice.put("targetUid",ids.get(which));choice.put("role",role);choice.put("createdAt",FieldValue.serverTimestamp());
            db.collection("rooms").document(roomId).collection("nightActions").document(uid).set(choice)
                    .addOnSuccessListener(v->toast("Night choice locked.")).addOnFailureListener(e->toast(e.getLocalizedMessage()));
        }).show();
    }
    private void resolveNight(){
        if(!isHost())return;db.collection("rooms").document(roomId).collection("nightActions").get().addOnSuccessListener(actionsSnapshot->{
            String kill=null,save=null,investigate=null,detectiveUid=null;
            Map<String,Integer> mafiaVotes=new HashMap<>();
            Set<String> livingIds=new HashSet<>();
            for(Map<String,Object> player:activePlayers())livingIds.add(uidOf(player));
            for(DocumentSnapshot d:actionsSnapshot.getDocuments()){
                String target=d.getString("targetUid");String r=d.getString("role");
                if(!livingIds.contains(d.getId())||target==null||!livingIds.contains(target)||target.equals(d.getId()))continue;
                if("MAFIA".equals(r))mafiaVotes.put(target,mafiaVotes.getOrDefault(target,0)+1);
                if("DOCTOR".equals(r))save=target;
                if("DETECTIVE".equals(r)){investigate=target;detectiveUid=d.getId();}
            }
            int max=0;boolean mafiaTie=false;
            for(Map.Entry<String,Integer> e:mafiaVotes.entrySet()){
                if(e.getValue()>max){max=e.getValue();kill=e.getKey();mafiaTie=false;}
                else if(e.getValue()==max)mafiaTie=true;
            }
            if(mafiaTie)kill=null;
            final String killed=kill!=null&&kill.equals(save)?null:kill;
            if(investigate!=null&&detectiveUid!=null){
                final String investigator=detectiveUid;
                db.collection("rooms").document(roomId).collection("private").document(investigate).get()
                        .addOnSuccessListener(secret->{
                            String result="MAFIA".equals(secret.getString("role"))?"MAFIA":"CLEAR";
                            db.collection("rooms").document(roomId).collection("private").document(investigator)
                                    .update("investigationResult",result);
                        });
            }
            Map<String,Object> state=new HashMap<>();state.put("type","MAFIA");state.put("phase","DAY");state.put("round",round);state.put("nightVictim",killed==null?"":killed);state.put("dayStartedAt",FieldValue.serverTimestamp());
            db.collection("rooms").document(roomId).update("gameState",state).addOnSuccessListener(v->{
                if(killed!=null) {
                    db.collection("rooms").document(roomId).collection("members").document(killed)
                            .update("isEliminated",true)
                            .addOnSuccessListener(done->evaluateMafiaWinner());
                } else {
                    evaluateMafiaWinner();
                }
                toast(killed==null?"Nobody was eliminated last night.":"A player was eliminated. The town must discuss.");db.collection("rooms").document(roomId).collection("nightActions").get().addOnSuccessListener(old->{com.google.firebase.firestore.WriteBatch b=db.batch();for(DocumentSnapshot d:old.getDocuments())b.delete(d.getReference());b.commit();});}).addOnFailureListener(e->toast(e.getLocalizedMessage()));
        }).addOnFailureListener(e->toast(e.getLocalizedMessage()));
    }
    private void openVoting(){if(!isHost())return;Map<String,Object> s=new HashMap<>();s.put("type","MAFIA");s.put("phase","VOTING");s.put("round",round);s.put("votingStartedAt",FieldValue.serverTimestamp());db.collection("rooms").document(roomId).update("gameState",s).addOnSuccessListener(v->toast("Town vote is open.")).addOnFailureListener(e->toast(e.getLocalizedMessage()));}
    private void addVoteChoices(){
        for(Map<String,Object> p:activePlayers()){String target=uidOf(p);if(target.equals(uid))continue;String name=String.valueOf(p.get("displayName"));action("VOTE  /  "+name.toUpperCase(Locale.ROOT),()->{
            Map<String,Object> vote=new HashMap<>();vote.put("voterUid",uid);vote.put("targetUid",target);vote.put("createdAt",FieldValue.serverTimestamp());
            db.collection("rooms").document(roomId).collection("votes").document(uid).set(vote).addOnSuccessListener(v->toast("Vote submitted.")).addOnFailureListener(e->toast(e.getLocalizedMessage()));
        });}
    }
    private void resolveVotes(){
        if(!isHost())return;db.collection("rooms").document(roomId).collection("votes").get().addOnSuccessListener(snapshot->{
            Set<String> livingIds=new HashSet<>();
            for(Map<String,Object> player:activePlayers())livingIds.add(uidOf(player));
            Map<String,Integer> tally=new HashMap<>();
            com.google.firebase.firestore.WriteBatch invalidVotes=db.batch();
            int validVotes=0;int invalidCount=0;
            for(DocumentSnapshot d:snapshot.getDocuments()){
                String target=d.getString("targetUid");
                if(livingIds.contains(d.getId())&&target!=null&&livingIds.contains(target)&&!target.equals(d.getId())){
                    tally.put(target,tally.getOrDefault(target,0)+1);validVotes++;
                }else{
                    invalidVotes.delete(d.getReference());invalidCount++;
                }
            }
            if(invalidCount>0)invalidVotes.commit();
            if(validVotes!=livingIds.size()){
                toast(invalidCount>0?"Invalid or stale votes were cleared. Ask those players to vote again.":"Wait for every living player to vote.");
                return;
            }
            String eliminated="";int max=0;boolean tie=false;for(Map.Entry<String,Integer> e:tally.entrySet()){if(e.getValue()>max){max=e.getValue();eliminated=e.getKey();tie=false;}else if(e.getValue()==max)tie=true;}
            if(tie)eliminated="";String out=eliminated;
            Map<String,Object> state=new HashMap<>();state.put("type","MAFIA");state.put("phase","RESULT");state.put("round",round);state.put("eliminatedUid",out);state.put("winner",out.isEmpty()?"TIE":"TOWN VOTE COMPLETE");state.put("finishedAt",FieldValue.serverTimestamp());
            db.collection("rooms").document(roomId).update("gameState",state).addOnSuccessListener(v->{
                if(!out.isEmpty()) {
                    db.collection("rooms").document(roomId).collection("members").document(out)
                            .update("isEliminated",true)
                            .addOnSuccessListener(done->evaluateMafiaWinner());
                } else {
                    evaluateMafiaWinner();
                }
                toast(out.isEmpty()?"The vote is tied.":nameFor(out)+" was voted out.");db.collection("rooms").document(roomId).collection("votes").get().addOnSuccessListener(old->{com.google.firebase.firestore.WriteBatch b=db.batch();for(DocumentSnapshot d:old.getDocuments())b.delete(d.getReference());b.commit();});}).addOnFailureListener(e->toast(e.getLocalizedMessage()));
        }).addOnFailureListener(e->toast(e.getLocalizedMessage()));
    }
    /**
     * The host is the trusted moderator on Firebase Spark. After every elimination,
     * count the living roles and end the match as soon as either side has won.
     */
    private void evaluateMafiaWinner(){
        if(!isHost())return;
        com.google.firebase.firestore.CollectionReference memberRef=
                db.collection("rooms").document(roomId).collection("members");
        memberRef.get().addOnSuccessListener(memberSnapshot->{
            List<String> livingIds=new ArrayList<>();
            for(DocumentSnapshot member:memberSnapshot.getDocuments()){
                if(member.getId().equals(hostUid)||Boolean.TRUE.equals(member.getBoolean("isEliminated")))continue;
                livingIds.add(member.getId());
            }
            if(livingIds.isEmpty())return;
            List<Task<DocumentSnapshot>> roleReads=new ArrayList<>();
            for(String playerId:livingIds){
                roleReads.add(db.collection("rooms").document(roomId)
                        .collection("private").document(playerId).get());
            }
            Tasks.whenAllSuccess(roleReads).addOnSuccessListener(results->{
                int mafiaAlive=0;
                for(Object result:results){
                    DocumentSnapshot secret=(DocumentSnapshot)result;
                    if(!secret.exists()||!"MAFIA".equals(secret.getString("game")))return;
                    if("MAFIA".equals(secret.getString("role")))mafiaAlive++;
                }
                int living=results.size();
                String winner=null;
                if(mafiaAlive==0)winner="TOWN";
                else if(mafiaAlive*2>=living)winner="MAFIA";
                if(winner==null)return;
                final String resolvedWinner=winner;
                Map<String,Object> finalState=new HashMap<>();
                finalState.put("type","MAFIA");
                finalState.put("phase","GAME_OVER");
                finalState.put("round",round);
                finalState.put("winner",resolvedWinner);
                finalState.put("livingPlayers",living);
                finalState.put("mafiaPlayers",mafiaAlive);
                finalState.put("finishedAt",FieldValue.serverTimestamp());
                db.collection("rooms").document(roomId).update("gameState",finalState)
                        .addOnSuccessListener(done->{
                            phase="GAME_OVER";
                            phaseLabel.setText("GAME OVER  /  "+resolvedWinner);
                            voteLabel.setText("TOWN".equals(resolvedWinner)
                                    ?"The town survived. Every Mafia member has been eliminated."
                                    :"Mafia controls the majority. The town has fallen.");
                            refreshActions();
                            toast("GAME OVER  /  "+("TOWN".equals(resolvedWinner)?"Town wins!":"Mafia wins!"));
                        })
                        .addOnFailureListener(error->toast("Could not save the final result: "+error.getLocalizedMessage()));
            }).addOnFailureListener(error->toast("Could not verify Mafia roles: "+error.getLocalizedMessage()));
        }).addOnFailureListener(error->toast("Could not check remaining players: "+error.getLocalizedMessage()));
    }
    private String nameFor(String id){for(Map<String,Object> p:members)if(id.equals(uidOf(p)))return String.valueOf(p.get("displayName"));return "A player";}
    private void toast(String m){Toast.makeText(this,m==null?"PANOTI":m,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy(){for(ListenerRegistration l:listeners)l.remove();if(hostVotesRegistration!=null)hostVotesRegistration.remove();super.onDestroy();}
}
