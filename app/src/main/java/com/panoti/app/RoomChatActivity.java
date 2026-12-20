package com.panoti.app;

import java.util.Locale;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RoomChatActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID="chat_room_id";
    private final FirebaseFirestore db=FirebaseFirestore.getInstance();
    private ListenerRegistration messagesListener;
    private ListenerRegistration memberListener;
    private ListenerRegistration roomListener;
    private TextView sendButton;
    private String roomId,uid,displayName="Player",hostUid;
    private LinearLayout messages;
    private EditText composer;
    private ScrollView scroll;
    private int rendered=0;
    private final List<String> localAiReplies = new ArrayList<>();
    private long lastMessageSentAt=0L;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private int color(int id){return ContextCompat.getColor(this,id);}
    private GradientDrawable shape(int fill,int radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int tint,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(tint);t.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));return t;}

    @Override protected void onCreate(Bundle state){super.onCreate(state);roomId=getIntent().getStringExtra(EXTRA_ROOM_ID);if(roomId==null||FirebaseAuth.getInstance().getCurrentUser()==null){finish();return;}uid=FirebaseAuth.getInstance().getCurrentUser().getUid();db.collection("users").document(uid).get().addOnSuccessListener(p->{String n=p.getString("displayName");if(n!=null)displayName=n;});render();listen();roomListener=db.collection("rooms").document(roomId).addSnapshotListener((snapshot,error)->{if(error==null&&snapshot!=null)hostUid=snapshot.getString("hostUid");});memberListener=db.collection("rooms").document(roomId).collection("members").document(uid)
                .addSnapshotListener((snapshot,error)->{if(error!=null||snapshot==null)return;boolean muted=Boolean.TRUE.equals(snapshot.getBoolean("isMuted"));
                    composer.setEnabled(!muted);sendButton.setEnabled(!muted);composer.setHint(muted?"MUTED BY ROOM HOST":"Drop a message...");
                    if(muted)toast("The host has muted chat for this account.");
                });}
    private void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(color(R.color.panoti_bg));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(20),dp(18),dp(20),dp(15));
        TextView back=text("",24,color(R.color.panoti_lime),true);Icons.start(back,R.drawable.ic_arrow_back,color(R.color.panoti_lime),24);back.setCompoundDrawablePadding(0);header.addView(back);back.setOnClickListener(v->finish());
        LinearLayout title=new LinearLayout(this);title.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,-2,1);tp.leftMargin=dp(14);header.addView(title,tp);
        title.addView(text("THE CREW CHAT",15,color(R.color.panoti_text),true));title.addView(text("ROOM ONLY  /  LIVE",9,color(R.color.panoti_lime),true));root.addView(header);
        scroll=new ScrollView(this);scroll.setFillViewport(false);messages=new LinearLayout(this);messages.setOrientation(LinearLayout.VERTICAL);messages.setPadding(dp(16),dp(12),dp(16),dp(20));scroll.addView(messages);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout inputBar=new LinearLayout(this);inputBar.setGravity(Gravity.CENTER_VERTICAL);inputBar.setPadding(dp(12),dp(10),dp(12),dp(12));inputBar.setBackgroundColor(color(R.color.panoti_surface));
        composer=new EditText(this);composer.setSingleLine(true);composer.setTextSize(14);composer.setTextColor(color(R.color.panoti_text));composer.setHintTextColor(color(R.color.panoti_muted));composer.setHint("Drop a message...");composer.setPadding(dp(14),0,dp(14),0);composer.setBackground(shape(color(R.color.panoti_surface_2),14));inputBar.addView(composer,new LinearLayout.LayoutParams(0,dp(48),1));
        sendButton=text("SEND",11,color(R.color.panoti_bg),true);sendButton.setGravity(Gravity.CENTER);sendButton.setBackground(shape(color(R.color.panoti_lime),12));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(82),dp(48));sp.leftMargin=dp(8);inputBar.addView(sendButton,sp);sendButton.setOnClickListener(v->sendMessage());root.addView(inputBar);setContentView(root);
    }
    private void listen(){
        messagesListener=db.collection("rooms").document(roomId).collection("messages").orderBy("createdAt",Query.Direction.ASCENDING).limitToLast(100)
                .addSnapshotListener((snapshots,error)->{if(error!=null){toast(error.getLocalizedMessage());return;}if(snapshots==null)return;
                    if(snapshots.getDocumentChanges().isEmpty()&&rendered==snapshots.size())return;
                    messages.removeAllViews();rendered=snapshots.size();
                    for(DocumentSnapshot d:snapshots.getDocuments()){String sender=d.getString("senderUid");String name=d.getString("displayName");String body=d.getString("text");boolean mine=uid.equals(sender);
                        LinearLayout bubble=new LinearLayout(this);bubble.setOrientation(LinearLayout.VERTICAL);bubble.setPadding(dp(13),dp(10),dp(13),dp(10));bubble.setBackground(shape(color(mine?R.color.panoti_surface_2:R.color.panoti_surface),14));
                        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(7);bp.leftMargin=mine?dp(42):0;bp.rightMargin=mine?0:dp(42);messages.addView(bubble,bp);
                        bubble.addView(text(mine?"YOU":(name==null?"PLAYER":name.toUpperCase(Locale.ROOT)),9,mine?color(R.color.panoti_lime):color(R.color.panoti_cyan),true));
                        TextView content=text(body==null?"":body,14,color(R.color.panoti_text),false);content.setPadding(0,dp(4),0,0);bubble.addView(content);
                        if(!mine&&sender!=null){
                            TextView report=text("REPORT MESSAGE",9,color(R.color.panoti_muted),true);
                            report.setPadding(0,dp(8),0,0);bubble.addView(report);
                            report.setOnClickListener(v->reportMessage(d.getId(),sender));
                            if(uid.equals(hostUid)){
                                TextView moderate=text("HOST TOOLS  /  MUTE OR REMOVE",9,color(R.color.panoti_cyan),true);
                                moderate.setPadding(0,dp(8),0,0);bubble.addView(moderate);
                                moderate.setOnClickListener(v->moderateMember(sender));
                            }
                        }
                    }
                    for (String reply : localAiReplies) addLocalAiBubble(reply);
                    scroll.post(()->scroll.fullScroll(ScrollView.FOCUS_DOWN));
                });
    }
    private void sendMessage(){
        String body=composer.getText().toString().trim();if(body.isEmpty())return;if(body.length()>500){composer.setError("Keep messages under 500 characters");return;}
        long now=System.currentTimeMillis();if(now-lastMessageSentAt<2000L){toast("Slow down a moment before sending again.");return;}
        composer.setEnabled(false);
        Map<String,Object> message=new HashMap<>();message.put("senderUid",uid);message.put("displayName",displayName);message.put("text",body);message.put("createdAt",FieldValue.serverTimestamp());
        com.google.firebase.firestore.DocumentReference room=db.collection("rooms").document(roomId);
        com.google.firebase.firestore.DocumentReference member=room.collection("members").document(uid);
        com.google.firebase.firestore.DocumentReference messageRef=room.collection("messages").document();
        WriteBatch batch=db.batch();
        batch.update(member,"lastMessageAt",FieldValue.serverTimestamp(),"lastMessageId",messageRef.getId());
        batch.set(messageRef,message);
        batch.commit().addOnSuccessListener(unused->{lastMessageSentAt=System.currentTimeMillis();composer.setText("");composer.setEnabled(true);if(body.toLowerCase(Locale.ROOT).contains("@ai"))appendLocalAiReply(body.replaceAll("(?i)@ai","").trim());})
                .addOnFailureListener(error->{composer.setEnabled(true);toast(error.getLocalizedMessage());});
    }
    private void appendLocalAiReply(String promptText) {
        if (OfflineAiModelManager.isModelInstalled(this)) {
            toast("The on-device Game Master is thinking…");
            OfflineAiModelManager.generate(this, promptText, new OfflineAiModelManager.ReplyCallback() {
                @Override public void onStatus(String message) { }
                @Override public void onReply(String reply) { showLocalAiReply(reply); }
                @Override public void onError(String error) {
                    showLocalAiReply("AI fallback: " + error + "\\n\\n" + OfflineGameMasterActivity.replyTo(promptText));
                }
            });
        } else {
            showLocalAiReply(OfflineGameMasterActivity.replyTo(promptText));
        }
    }

    private void showLocalAiReply(String reply) {
        localAiReplies.add(reply);
        addLocalAiBubble(reply);
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void addLocalAiBubble(String reply) {
        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.VERTICAL);
        bubble.setPadding(dp(13), dp(10), dp(13), dp(10));
        bubble.setBackground(shape(0xFF241D18, 14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(7);
        params.leftMargin = dp(18);
        params.rightMargin = dp(18);
        messages.addView(bubble, params);
        bubble.addView(text("OFFLINE GAME MASTER  /  THIS DEVICE", 9,
                color(R.color.panoti_purple), true));
        TextView content = text(reply, 14, color(R.color.panoti_text), false);
        content.setPadding(0, dp(4), 0, 0);
        bubble.addView(content);
    }

    private void moderateMember(String targetUid){
        if(!uid.equals(hostUid)||targetUid.equals(uid))return;
        db.collection("rooms").document(roomId).collection("members").document(targetUid).get()
                .addOnSuccessListener(member->{
                    if(!member.exists()){toast("That player is no longer in the room.");return;}
                    boolean muted=Boolean.TRUE.equals(member.getBoolean("isMuted"));
                    String muteLabel=muted?"UNMUTE CHAT":"MUTE CHAT";
                    new AlertDialog.Builder(this).setTitle("HOST MODERATION")
                            .setItems(new String[]{muteLabel,"REMOVE PLAYER FROM ROOM"},(dialog,which)->{
                                if(which==0){
                                    member.getReference().update("isMuted",!muted)
                                            .addOnSuccessListener(done->{logModerationEvent(muted?"UNMUTE":"MUTE",targetUid,member.getString("displayName"));toast(muted?"Player can chat again.":"Player muted.");})
                                            .addOnFailureListener(error->toast(error.getLocalizedMessage()));
                                }else{
                                    new AlertDialog.Builder(this).setTitle("REMOVE THIS PLAYER?")
                                            .setMessage("They will be removed from the room and their active game actions will be cleared.")
                                            .setNegativeButton("CANCEL",null)
                                            .setPositiveButton("REMOVE",(confirm,choice)->{
                                                com.google.firebase.firestore.DocumentReference room=db.collection("rooms").document(roomId);
                                                member.getReference().delete()
                                                        .addOnSuccessListener(done->{
                                                            room.collection("private").document(targetUid).delete();
                                                            room.collection("votes").document(targetUid).delete();
                                                            room.collection("nightActions").document(targetUid).delete();
                                                            logModerationEvent("KICK",targetUid,member.getString("displayName"));
                                                            toast("Player removed from the room.");
                                                        })
                                                        .addOnFailureListener(error->toast(error.getLocalizedMessage()));
                                            }).show();
                                }
                            }).setNegativeButton("CLOSE",null).show();
                }).addOnFailureListener(error->toast(error.getLocalizedMessage()));
    }

    private void logModerationEvent(String action,String targetUid,String targetName){
        if(!uid.equals(hostUid))return;
        Map<String,Object> event=new HashMap<>();
        event.put("actorUid",uid);
        event.put("action",action);
        event.put("targetUid",targetUid==null?"":targetUid);
        event.put("targetName",targetName==null?"":targetName);
        event.put("createdAt",FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).collection("moderationEvents").add(event)
                .addOnFailureListener(error->toast("Moderation action completed, but audit entry failed: "+error.getLocalizedMessage()));
    }
    private void reportMessage(String messageId,String reportedUid){
        if(reportedUid.equals(uid))return;
        String[] reasons={"Harassment or bullying","Hate or abusive language","Spam or flooding","Inappropriate content","Threatening behaviour"};
        new AlertDialog.Builder(this).setTitle("REPORT THIS MESSAGE")
                .setMessage("Choose the reason that best describes the issue. Reports are visible to the room host.")
                .setItems(reasons,(dialog,which)->{
                    Map<String,Object> report=new HashMap<>();
                    report.put("reporterUid",uid);report.put("reportedUid",reportedUid);
                    report.put("messageId",messageId);report.put("reason",reasons[which]);
                    report.put("status","OPEN");report.put("createdAt",FieldValue.serverTimestamp());
                    String reportId=uid+"_"+messageId;
                    db.collection("rooms").document(roomId).collection("reports").document(reportId)
                            .set(report)
                            .addOnSuccessListener(done->toast("Report sent to the room host."))
                            .addOnFailureListener(error->toast(error.getLocalizedMessage()));
                }).setNegativeButton("CANCEL",null).show();
    }
    private void toast(String s){Toast.makeText(this,s==null?"PANOTI chat":s,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy(){if(messagesListener!=null)messagesListener.remove();if(memberListener!=null)memberListener.remove();if(roomListener!=null)roomListener.remove();OfflineAiModelManager.release();super.onDestroy();}
}
