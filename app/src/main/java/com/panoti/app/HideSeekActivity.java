package com.panoti.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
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
import java.util.Random;

public class HideSeekActivity extends AppCompatActivity {
    public static final String EXTRA_ROOM_ID="hideseek_room_id";
    private static final int LOCATION_PERMISSION=41;
    private final FirebaseFirestore db=FirebaseFirestore.getInstance();
    private final List<ListenerRegistration> listeners=new ArrayList<>();
    private String roomId,uid,hostUid,seekerUid,phase="SETUP";
    private double centerLat,centerLon;
    private float radius=120f;
    private Location lastLocation;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private TextView zoneStatus,phaseStatus,roleStatus;
    private LinearLayout actions,players;
    private List<String> playerIds=new ArrayList<>();
    private List<String> playerNames=new ArrayList<>();

    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private int color(int id){return ContextCompat.getColor(this,id);}
    private TextView text(String s,int size,int tint,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(tint);t.setTypeface(android.graphics.Typeface.create("sans-serif-condensed",bold?1:0));return t;}
    private android.graphics.drawable.GradientDrawable shape(int fill,int stroke){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(15));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);roomId=getIntent().getStringExtra(EXTRA_ROOM_ID);
        if(roomId==null||FirebaseAuth.getInstance().getCurrentUser()==null){finish();return;}
        uid=FirebaseAuth.getInstance().getCurrentUser().getUid();locationManager=(LocationManager)getSystemService(LOCATION_SERVICE);
        render();listen();ensureLocationPermission();
    }
    private void render(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(color(R.color.panoti_bg));
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(22),dp(25),dp(22),dp(30));
        TextView back=text("←  ROOM LOBBY",11,color(R.color.panoti_lime),true);page.addView(back);back.setOnClickListener(v->finish());
        TextView brand=text("PANOTI.",27,color(R.color.panoti_lime),true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(22);page.addView(brand,bp);
        TextView kicker=text("CAMPUS FIELD GAME  /  GPS ZONES",10,color(R.color.panoti_muted),true);LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(-1,-2);kp.topMargin=dp(28);page.addView(kicker,kp);
        TextView title=text("HIDE & SEEK",36,color(R.color.panoti_text),true);page.addView(title);
        TextView copy=text("The campus is your arena. Your exact position stays on your phone; the room only sees your game status.",13,color(R.color.panoti_muted),false);copy.setLineSpacing(dp(3),1f);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(7);page.addView(copy,cp);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(16),dp(16),dp(16),dp(16));panel.setBackground(shape(color(R.color.panoti_surface),0));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(22);page.addView(panel,pp);
        phaseStatus=text("ROUND SETUP",11,color(R.color.panoti_lime),true);panel.addView(phaseStatus);
        roleStatus=text("Checking your role...",18,color(R.color.panoti_text),true);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(8);panel.addView(roleStatus,rp);
        zoneStatus=text("Zone not calibrated yet.",12,color(R.color.panoti_muted),false);LinearLayout.LayoutParams zp=new LinearLayout.LayoutParams(-1,-2);zp.topMargin=dp(8);panel.addView(zoneStatus,zp);
        ImageView myQr = new ImageView(this);
        myQr.setImageBitmap(QrCodeUtil.create("PANOTI:SEEK:" + roomId + ":" + uid, dp(176)));
        myQr.setBackground(shape(0xFFFFFFFF,0));
        myQr.setPadding(dp(7),dp(7),dp(7),dp(7));
        LinearLayout.LayoutParams qrParams = new LinearLayout.LayoutParams(dp(190),dp(190));
        qrParams.gravity=Gravity.CENTER_HORIZONTAL; qrParams.topMargin=dp(18); panel.addView(myQr,qrParams);
        TextView qrHint=text("YOUR PLAYER TAG  /  SHOW THE SEEKER",9,color(R.color.panoti_cyan),true);
        qrHint.setGravity(Gravity.CENTER); panel.addView(qrHint);
        TextView safety=text("LOCATION PRIVACY  /  Your GPS coordinates are checked locally and are never uploaded as a hider's live location.",10,color(R.color.panoti_cyan),true);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(15);panel.addView(safety,sp);
        actions=new LinearLayout(this);actions.setOrientation(1);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(18);page.addView(actions,ap);
        TextView heading=text("FIELD ROSTER",11,color(R.color.panoti_text),true);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(28);page.addView(heading,hp);
        players=new LinearLayout(this);players.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(9);page.addView(players,lp);
        scroll.addView(page);setContentView(scroll);
    }
    private void listen(){
        com.google.firebase.firestore.DocumentReference room=db.collection("rooms").document(roomId);
        listeners.add(room.addSnapshotListener((snapshot,error)->{if(error!=null){toast(error.getLocalizedMessage());return;}if(snapshot==null||!snapshot.exists()){finish();return;}
            hostUid=snapshot.getString("hostUid");Map<String,Object> game=(Map<String,Object>)snapshot.get("gameState");
            if(game!=null){phase=String.valueOf(game.get("phase"));seekerUid=String.valueOf(game.get("seekerUid"));Object lat=game.get("zoneLat"),lon=game.get("zoneLon"),r=game.get("zoneRadius");
                if(lat instanceof Number&&lon instanceof Number){centerLat=((Number)lat).doubleValue();centerLon=((Number)lon).doubleValue();radius=r instanceof Number?((Number)r).floatValue():120f;zoneStatus.setText("ZONE LOCKED  /  "+Math.round(radius)+"m radius");}
                phaseStatus.setText("FIELD STATUS  /  "+phase.replace('_',' '));
                roleStatus.setText(uid.equals(seekerUid)?"YOU ARE THE SEEKER":("IN_PROGRESS".equals(phase)?"YOU ARE A HIDER":"WAITING FOR HOST"));
                refreshActions();updateZoneStatus();
            } else {
                refreshActions();
            }
        }));
        listeners.add(room.collection("members").addSnapshotListener((snapshots,error)->{if(error!=null){toast(error.getLocalizedMessage());return;}playerIds.clear();playerNames.clear();players.removeAllViews();
            if(snapshots!=null)for(DocumentSnapshot d:snapshots.getDocuments()){if(d.getId().equals(hostUid))continue;playerIds.add(d.getId());String n=d.getString("displayName");playerNames.add(n==null?"Player":n);
                TextView row=text((d.getId().equals(seekerUid)?"⌖ SEEKER  /  ":"• HIDER  /  ")+playerNames.get(playerNames.size()-1)+(Boolean.TRUE.equals(d.getBoolean("isCaught"))?"  /  CAUGHT":""),12,color(R.color.panoti_text),true);
                row.setPadding(dp(13),dp(13),dp(13),dp(13));row.setBackground(shape(color(R.color.panoti_surface),0));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);players.addView(row,p);
            }
        }));
    }
    private void ensureLocationPermission(){
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},LOCATION_PERMISSION);
        }else startLocation();
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){super.onRequestPermissionsResult(requestCode,permissions,results);if(requestCode==LOCATION_PERMISSION&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startLocation();else toast("Location permission is needed for campus zone checks.");}
    private void startLocation(){
        if(ActivityCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;
        try{
            for(String provider:locationManager.getProviders(true)){Location l=locationManager.getLastKnownLocation(provider);if(l!=null&&(lastLocation==null||l.getTime()>lastLocation.getTime()))lastLocation=l;}
            locationListener=location->{lastLocation=location;updateZoneStatus();};
            if(locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER))
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,5000,5,locationListener);
            if(locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,7000,8,locationListener);
            updateZoneStatus();
        }catch(SecurityException error){toast("Location access was not granted.");}
    }
    private void updateZoneStatus(){
        if(zoneStatus==null||centerLat==0&&centerLon==0)return;
        if(lastLocation==null){zoneStatus.setText("ZONE READY  /  Waiting for your GPS fix...");return;}
        float[] distance=new float[1];Location.distanceBetween(lastLocation.getLatitude(),lastLocation.getLongitude(),centerLat,centerLon,distance);
        boolean inside=distance[0]<=radius;
        zoneStatus.setText((inside?"INSIDE THE ZONE  ✓":"OUTSIDE THE ZONE  !")+"  /  "+Math.round(distance[0])+"m from centre");
    }
    private void refreshActions(){
        actions.removeAllViews();
        if(uid.equals(hostUid)&&!"IN_PROGRESS".equals(phase)){
            action("01  /  CALIBRATE CAMPUS ZONE",this::calibrateZone);
            action("02  /  PICK SEEKER & START",this::startRound);
        }else if("IN_PROGRESS".equals(phase)&&uid.equals(seekerUid)){
            action("SCAN HIDER QR  /  TAG PLAYER",this::scanHiderTag);
        }else if("IN_PROGRESS".equals(phase)&&!uid.equals(seekerUid)){
            action("I'VE BEEN CAUGHT",this::markCaught);
        }else if(uid.equals(hostUid)){
            action("END ROUND",()->db.collection("rooms").document(roomId).update("gameState.phase","FINISHED"));
        }
    }
    private void action(String label,Runnable click){TextView b=text(label,12,color(R.color.panoti_bg),true);b.setGravity(Gravity.CENTER);b.setPadding(dp(15),dp(17),dp(15),dp(17));b.setBackground(shape(color(R.color.panoti_lime),0));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);actions.addView(b,p);b.setOnClickListener(v->click.run());}
    private void calibrateZone(){
        if(!uid.equals(hostUid))return;if(lastLocation==null){toast("Waiting for a GPS fix. Step outside or enable location.");return;}
        Map<String,Object> state=new HashMap<>();state.put("type","HIDE_SEEK");state.put("phase","CALIBRATED");state.put("zoneLat",lastLocation.getLatitude());state.put("zoneLon",lastLocation.getLongitude());state.put("zoneRadius",120);state.put("calibratedAt",FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).update("gameState",state).addOnSuccessListener(v->toast("Campus zone locked.")).addOnFailureListener(e->toast(e.getLocalizedMessage()));
    }
    private void startRound(){
        if(!uid.equals(hostUid)||playerIds.isEmpty()){toast("Invite players before starting.");return;}
        if(centerLat==0&&centerLon==0){toast("Calibrate the campus zone before starting.");return;}
        String seeker=playerIds.get(new Random().nextInt(playerIds.size()));Map<String,Object> state=new HashMap<>();
        state.put("type","HIDE_SEEK");state.put("phase","IN_PROGRESS");state.put("seekerUid",seeker);state.put("zoneLat",centerLat);state.put("zoneLon",centerLon);state.put("zoneRadius",radius);state.put("startedAt",FieldValue.serverTimestamp());
        db.collection("rooms").document(roomId).update("gameState",state).addOnSuccessListener(v->toast("The seeker is chosen. GO!")).addOnFailureListener(e->toast(e.getLocalizedMessage()));
    }
    private void scanHiderTag(){
        GmsBarcodeScannerOptions options=new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build();
        GmsBarcodeScanning.getClient(this,options).startScan()
                .addOnSuccessListener(barcode->{
                    String raw=barcode.getRawValue();String prefix="PANOTI:SEEK:"+roomId+":";
                    if(raw==null||!raw.startsWith(prefix)){toast("That tag belongs to another room or game.");return;}
                    String target=raw.substring(prefix.length());
                    if(target.equals(hostUid)||target.equals(seekerUid)||!playerIds.contains(target)){
                        toast("That player is not a hider in this match.");return;
                    }
                    db.collection("rooms").document(roomId).collection("members").document(target)
                            .update("isCaught",true,"caughtAt",FieldValue.serverTimestamp())
                            .addOnSuccessListener(v->toast("Tagged! Hider is caught."))
                            .addOnFailureListener(e->toast(e.getLocalizedMessage()));
                }).addOnCanceledListener(()->toast("Scan cancelled."))
                .addOnFailureListener(e->toast(e.getLocalizedMessage()));
    }
    private void markCaught(){
        db.collection("rooms").document(roomId).collection("members").document(uid).update("isCaught",true,"caughtAt",FieldValue.serverTimestamp())
                .addOnSuccessListener(v->toast("Caught. Wait for the round to finish.")).addOnFailureListener(e->toast(e.getLocalizedMessage()));
    }
    private void toast(String m){Toast.makeText(this,m==null?"PANOTI":m,Toast.LENGTH_LONG).show();}
    @Override protected void onDestroy(){for(ListenerRegistration l:listeners)l.remove();if(locationManager!=null&&locationListener!=null)locationManager.removeUpdates(locationListener);super.onDestroy();}
}
