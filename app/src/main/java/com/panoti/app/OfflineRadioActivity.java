package com.panoti.app;

import android.Manifest;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.NoiseSuppressor;
import android.content.pm.PackageManager;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.nearby.Nearby;
import com.google.android.gms.nearby.connection.ConnectionInfo;
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback;
import com.google.android.gms.nearby.connection.ConnectionResolution;
import com.google.android.gms.nearby.connection.ConnectionsClient;
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes;
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo;
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback;
import com.google.android.gms.nearby.connection.Payload;
import com.google.android.gms.nearby.connection.PayloadCallback;
import com.google.android.gms.nearby.connection.PayloadTransferUpdate;
import com.google.android.gms.nearby.connection.Strategy;

import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class OfflineRadioActivity extends AppCompatActivity {
    private static final int PERMISSION_REQUEST=71;
    private static final int AUDIO_PERMISSION_REQUEST=72;
    private static final String SERVICE_ID="com.panoti.app.radio";
    private static final int LIVE_AUDIO_PERMISSION_REQUEST=73;
    private static final int LIVE_AUDIO_MAGIC=0x50414E56;
    private static final int LIVE_SAMPLE_RATE=16000;
    private final Set<String> connected=new HashSet<>();
    private final Map<String,String> discovered=new HashMap<>();
    private ConnectionsClient client;
    private LinearLayout peerList,feed;
    private EditText composer;
    private TextView status;
    private TextView voiceButton;
    private TextView liveVoiceButton;
    private AudioRecord liveRecorder;
    private AudioTrack livePlayer;
    private Thread liveThread;
    private volatile boolean liveVoiceActive;
    private final Object audioLock=new Object();
    private AcousticEchoCanceler echoCanceler;
    private NoiseSuppressor noiseSuppressor;
    private AudioManager audioManager;
    private int previousAudioMode=AudioManager.MODE_NORMAL;
    private boolean previousSpeakerphone;
    private boolean audioModeConfigured;
    private MediaRecorder recorder;
    private File voiceFile;
    private boolean recording=false;
    private final Map<Long,Payload> incomingVoice=new HashMap<>();
    private String localName="PANOTI PLAYER";

    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private int color(int id){return ContextCompat.getColor(this,id);}
    private android.graphics.drawable.GradientDrawable shape(int fill,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));return d;}
    private TextView text(String s,int size,int tint,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(tint);t.setTypeface(android.graphics.Typeface.create("sans-serif-condensed",bold ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL));return t;}

    @Override protected void onCreate(Bundle state){super.onCreate(state);client=Nearby.getConnectionsClient(this);String email=com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser()==null?null:com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getEmail();if(email!=null&&email.contains("@"))localName=email.substring(0,email.indexOf('@'));render();requestPermissionsIfNeeded();}
    private void render(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(color(R.color.panoti_bg));
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(22),dp(25),dp(22),dp(28));
        TextView back=text("BACK TO PANOTI", 11, color(R.color.panoti_lime), true);Icons.start(back, R.drawable.ic_arrow_back, color(R.color.panoti_lime), 16);page.addView(back);back.setOnClickListener(v->finish());
        TextView brand=text("PANOTI.",27,color(R.color.panoti_lime),true);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(20);page.addView(brand,bp);
        TextView kicker=text("NO SIGNAL  /  NO PROBLEM",10,color(R.color.panoti_cyan),true);LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(-1,-2);kp.topMargin=dp(28);page.addView(kicker,kp);
        TextView title=text("OFFLINE RADIO.",34,color(R.color.panoti_text),true);page.addView(title);
        TextView copy=text("A tiny campus broadcast. Find nearby PANOTI players and pass messages device-to-device. Internet and Firebase are not used for the radio link.",13,color(R.color.panoti_muted),false);copy.setLineSpacing(dp(3),1f);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(7);page.addView(copy,cp);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(15),dp(15),dp(15),dp(15));panel.setBackground(shape(color(R.color.panoti_surface),17));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(22);page.addView(panel,pp);
        status=text("RADIO STANDBY  /  GRANT NEARBY PERMISSIONS",10,color(R.color.panoti_lime),true);panel.addView(status);
        TextView live=text("CONNECT NEARBY  /  TAP ON BOTH PHONES",12,color(R.color.panoti_bg),true);live.setGravity(Gravity.CENTER);live.setBackground(shape(color(R.color.panoti_lime),12));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(52));ap.topMargin=dp(13);panel.addView(live,ap);live.setOnClickListener(v->goLive());
        TextView stop=text("STOP RADIO",10,color(R.color.panoti_muted),true);stop.setGravity(Gravity.CENTER);LinearLayout.LayoutParams stp=new LinearLayout.LayoutParams(-1,dp(40));stp.topMargin=dp(6);panel.addView(stop,stp);stop.setOnClickListener(v->stopRadio());
        TextView peers=text("NEARBY FREQUENCIES",11,color(R.color.panoti_text),true);LinearLayout.LayoutParams ph=new LinearLayout.LayoutParams(-1,-2);ph.topMargin=dp(27);page.addView(peers,ph);
        peerList=new LinearLayout(this);peerList.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(-1,-2);pl.topMargin=dp(8);page.addView(peerList,pl);
        TextView chat=text("RADIO CHAT  /  LOCAL ONLY",11,color(R.color.panoti_text),true);LinearLayout.LayoutParams ch=new LinearLayout.LayoutParams(-1,-2);ch.topMargin=dp(26);page.addView(chat,ch);
        feed=new LinearLayout(this);feed.setOrientation(LinearLayout.VERTICAL);feed.setPadding(dp(12),dp(10),dp(12),dp(10));feed.setBackground(shape(color(R.color.panoti_surface),15));feed.setMinimumHeight(dp(140));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=dp(8);page.addView(feed,fp);
        LinearLayout input=new LinearLayout(this);input.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(50));ip.topMargin=dp(9);page.addView(input,ip);
        composer=new EditText(this);composer.setSingleLine(true);composer.setTextColor(color(R.color.panoti_text));composer.setHintTextColor(color(R.color.panoti_muted));composer.setHint("Transmit a message...");composer.setPadding(dp(12),0,dp(12),0);composer.setBackground(shape(color(R.color.panoti_surface_2),12));input.addView(composer,new LinearLayout.LayoutParams(0,-1,1));
        TextView send=text("SEND",10,color(R.color.panoti_bg),true);send.setGravity(Gravity.CENTER);send.setBackground(shape(color(R.color.panoti_cyan),12));LinearLayout.LayoutParams sendp=new LinearLayout.LayoutParams(dp(70),-1);sendp.leftMargin=dp(8);input.addView(send,sendp);send.setOnClickListener(v->sendMessage());
        voiceButton=text("RECORD VOICE NOTE  /  UP TO 15 SECONDS",10,color(R.color.panoti_text),true);
        voiceButton.setGravity(Gravity.CENTER);voiceButton.setBackground(shape(color(R.color.panoti_surface_2),12));
        LinearLayout.LayoutParams voiceParams=new LinearLayout.LayoutParams(-1,dp(46));voiceParams.topMargin=dp(8);page.addView(voiceButton,voiceParams);
        voiceButton.setOnClickListener(v->{if(recording)stopVoiceRecordingAndSend();else requestAudioPermission();});
        liveVoiceButton=text("START LIVE VOICE  /  CONNECTED CREW ONLY",10,color(R.color.panoti_text),true);
        liveVoiceButton.setGravity(Gravity.CENTER);
        liveVoiceButton.setBackground(shape(color(R.color.panoti_surface_2),12));
        LinearLayout.LayoutParams liveParams=new LinearLayout.LayoutParams(-1,dp(46));
        liveParams.topMargin=dp(8);page.addView(liveVoiceButton,liveParams);
        liveVoiceButton.setOnClickListener(v->{if(liveVoiceActive)stopLiveVoice();else requestLiveVoicePermission();});
        scroll.addView(page);setContentView(scroll);addLine("SYSTEM","Radio is local to nearby devices. Keep this screen open while broadcasting.");
    }
    private void requestPermissionsIfNeeded(){
        ArrayList<String> missing=new ArrayList<>();
        if(Build.VERSION.SDK_INT>=31){for(String p:new String[]{Manifest.permission.BLUETOOTH_ADVERTISE,Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN})if(ContextCompat.checkSelfPermission(this,p)!=PackageManager.PERMISSION_GRANTED)missing.add(p);}
        if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.NEARBY_WIFI_DEVICES)!=PackageManager.PERMISSION_GRANTED)missing.add(Manifest.permission.NEARBY_WIFI_DEVICES);
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){missing.add(Manifest.permission.ACCESS_FINE_LOCATION);missing.add(Manifest.permission.ACCESS_COARSE_LOCATION);}
        if(!missing.isEmpty())ActivityCompat.requestPermissions(this,missing.toArray(new String[0]),PERMISSION_REQUEST);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==PERMISSION_REQUEST){boolean ok=true;for(int result:results)if(result!=PackageManager.PERMISSION_GRANTED)ok=false;if(!ok)toast("Nearby permissions are required to use Offline Radio.");else status.setText("RADIO READY  /  CHOOSE A FREQUENCY");}
        if(code==AUDIO_PERMISSION_REQUEST){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startVoiceRecording();else toast("Microphone permission is required to record a voice note.");}
        if(code==LIVE_AUDIO_PERMISSION_REQUEST){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startLiveVoice();else toast("Microphone permission is required for live voice.");}
    }

    private void requestLiveVoicePermission(){
        if(connected.isEmpty()){toast("Connect to at least one nearby player first.");return;}
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){startLiveVoice();return;}
        ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.RECORD_AUDIO},LIVE_AUDIO_PERMISSION_REQUEST);
    }
    private void startLiveVoice(){
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestLiveVoicePermission();return;}
        if(recording){toast("Send or cancel the current voice note before starting live voice.");return;}
        if(liveVoiceActive||connected.isEmpty())return;
        int minimum=AudioRecord.getMinBufferSize(LIVE_SAMPLE_RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
        if(minimum<=0){toast("Live audio is not supported on this device.");return;}
        int bufferSize=Math.max(minimum,LIVE_SAMPLE_RATE/5);
        try{
            liveRecorder=new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION,LIVE_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,bufferSize);
            if(liveRecorder.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("Microphone could not be initialized.");
            audioManager=(AudioManager)getSystemService(AUDIO_SERVICE);
            configureVoiceAudioMode();
            liveRecorder.startRecording();
            int session=liveRecorder.getAudioSessionId();
            if(AcousticEchoCanceler.isAvailable()){echoCanceler=AcousticEchoCanceler.create(session);if(echoCanceler!=null)echoCanceler.setEnabled(true);}
            if(NoiseSuppressor.isAvailable()){noiseSuppressor=NoiseSuppressor.create(session);if(noiseSuppressor!=null)noiseSuppressor.setEnabled(true);}
            liveVoiceActive=true;
            liveVoiceButton.setText("STOP LIVE VOICE  /  MICROPHONE ON");
            liveVoiceButton.setTextColor(0xFFFF786F);
            voiceButton.setEnabled(false);
            addLine("SYSTEM","Live voice is on. Keep this screen open; only paired nearby players receive audio.");
            liveThread=new Thread(()->{
                byte[] pcm=new byte[1280]; // 40 ms of 16 kHz, mono, 16-bit audio.
                while(liveVoiceActive&&!Thread.currentThread().isInterrupted()){
                    int count;
                    try{count=liveRecorder.read(pcm,0,pcm.length);}catch(RuntimeException error){break;}
                    if(count<=0)continue;
                    byte[] packet=ByteBuffer.allocate(8+count).putInt(LIVE_AUDIO_MAGIC).putInt((int)(System.nanoTime()/1000000L)).put(pcm,0,count).array();
                    for(String endpoint:new HashSet<>(connected)){
                        try{client.sendPayload(endpoint,Payload.fromBytes(packet));}
                        catch(RuntimeException ignored){}
                    }
                }
            },"PANOTI-Live-Mic");
            liveThread.start();
        }catch(RuntimeException error){
            liveVoiceActive=false;
            releaseLiveAudio();
            toast("Could not start live voice: "+error.getLocalizedMessage());
        }
    }
    private void receiveLiveAudio(byte[] packet){
        if(packet==null||packet.length<=8)return;
        ByteBuffer buffer=ByteBuffer.wrap(packet);
        if(buffer.getInt()!=LIVE_AUDIO_MAGIC)return;
        buffer.getInt(); // Sender timestamp; retained for future jitter diagnostics.
        byte[] pcm=new byte[buffer.remaining()];
        buffer.get(pcm);
        synchronized(audioLock){
            try{
                if(livePlayer==null){
                    int minimum=AudioTrack.getMinBufferSize(LIVE_SAMPLE_RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
                    audioManager=(AudioManager)getSystemService(AUDIO_SERVICE);
                    configureVoiceAudioMode();
                    livePlayer=new AudioTrack(AudioManager.STREAM_VOICE_CALL,LIVE_SAMPLE_RATE,
                            AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
                            Math.max(minimum,LIVE_SAMPLE_RATE),AudioTrack.MODE_STREAM);
                    livePlayer.play();
                }
                livePlayer.write(pcm,0,pcm.length);
            }catch(RuntimeException error){runOnUiThread(()->toast("Live audio playback stopped: "+error.getLocalizedMessage()));}
        }
    }
    private void stopLiveVoice(){
        liveVoiceActive=false;
        if(liveThread!=null){liveThread.interrupt();liveThread=null;}
        releaseLiveAudio();
        if(liveVoiceButton!=null){liveVoiceButton.setText("START LIVE VOICE  /  CONNECTED CREW ONLY");liveVoiceButton.setTextColor(color(R.color.panoti_text));}
        if(voiceButton!=null)voiceButton.setEnabled(true);
        addLine("SYSTEM","Live voice stopped.");
    }
    private void configureVoiceAudioMode(){
        if(audioManager==null)return;
        if(!audioModeConfigured){
            previousAudioMode=audioManager.getMode();
            previousSpeakerphone=audioManager.isSpeakerphoneOn();
            audioModeConfigured=true;
        }
        audioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
        audioManager.setSpeakerphoneOn(true);
    }
    private void releaseLiveAudio(){
        if(liveRecorder!=null){try{liveRecorder.stop();}catch(RuntimeException ignored){}try{liveRecorder.release();}catch(RuntimeException ignored){}liveRecorder=null;}
        synchronized(audioLock){if(livePlayer!=null){try{livePlayer.stop();}catch(RuntimeException ignored){}try{livePlayer.release();}catch(RuntimeException ignored){}livePlayer=null;}}
        if(echoCanceler!=null){try{echoCanceler.release();}catch(RuntimeException ignored){}echoCanceler=null;}
        if(noiseSuppressor!=null){try{noiseSuppressor.release();}catch(RuntimeException ignored){}noiseSuppressor=null;}
        if(audioManager!=null&&audioModeConfigured){try{audioManager.setSpeakerphoneOn(previousSpeakerphone);audioManager.setMode(previousAudioMode);}catch(RuntimeException ignored){}audioModeConfigured=false;}
    }

    private void requestAudioPermission(){
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){startVoiceRecording();return;}
        ActivityCompat.requestPermissions(this,new String[]{Manifest.permission.RECORD_AUDIO},AUDIO_PERMISSION_REQUEST);
    }
    private void startVoiceRecording(){
        if(liveVoiceActive){toast("Stop live voice before recording a separate voice note.");return;}
        if(connected.isEmpty()){toast("Connect to a nearby player before recording.");return;}
        try{
            voiceFile=new File(getCacheDir(),"panoti-voice-"+System.currentTimeMillis()+".m4a");
            recorder=new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setAudioSamplingRate(22050);
            recorder.setMaxDuration(15000);
            recorder.setOutputFile(voiceFile.getAbsolutePath());
            recorder.setOnInfoListener((media,what,extra)->{if(what==MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED&&recording)stopVoiceRecordingAndSend();});
            recorder.prepare();recorder.start();recording=true;
            voiceButton.setText("STOP & SEND VOICE NOTE");
            voiceButton.setTextColor(0xFFFF786F);
            liveVoiceButton.setEnabled(false);
            addLine("SYSTEM","Recording started. Stop within 15 seconds to send.");
        }catch(IOException|RuntimeException error){
            recording=false;
            releaseRecorder();
            liveVoiceButton.setEnabled(true);
            toast("Could not start recording: "+error.getLocalizedMessage());
        }
    }
    private void stopVoiceRecordingAndSend(){
        if(!recording||recorder==null)return;
        try{recorder.stop();}catch(RuntimeException ignored){}
        releaseRecorder();recording=false;
        voiceButton.setText("RECORD VOICE NOTE  /  UP TO 15 SECONDS");
        voiceButton.setTextColor(color(R.color.panoti_text));
        liveVoiceButton.setEnabled(true);
        if(voiceFile==null||!voiceFile.exists()||voiceFile.length()==0){toast("No audio was captured.");return;}
        for(String endpoint:new HashSet<>(connected)){
            try{
                client.sendPayload(endpoint,Payload.fromFile(voiceFile))
                        .addOnFailureListener(error->runOnUiThread(()->toast("Voice note failed: "+error.getLocalizedMessage())));
            }catch(IOException error){
                toast("Could not open the recorded voice note: "+error.getLocalizedMessage());
                return;
            }
        }
        addLine("YOU","Voice note sent to "+connected.size()+" nearby device(s).");
    }
    private void releaseRecorder(){
        if(recorder!=null){try{recorder.reset();}catch(RuntimeException ignored){}try{recorder.release();}catch(RuntimeException ignored){}recorder=null;}
    }
    private void playVoiceNote(Payload payload){
        try{
            Uri uri=payload.asFile().asUri();
            MediaPlayer player=MediaPlayer.create(this,uri);
            if(player==null){toast("Received a voice note but could not play it.");return;}
            player.setOnCompletionListener(done->{done.release();addLine("SYSTEM","Voice note playback finished.");});
            player.start();
            addLine("NEARBY CREW","Playing received voice note...");
        }catch(RuntimeException error){toast("Could not play voice note: "+error.getLocalizedMessage());}
    }
    private void startAdvertising(){
        client.stopAdvertising();
        client.startAdvertising(localName,SERVICE_ID,connectionCallback,new com.google.android.gms.nearby.connection.AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
                .addOnSuccessListener(v->{status.setText("ON AIR  /  YOUR CREW CAN FIND YOU");addLine("SYSTEM","You're broadcasting. Others must tap CONNECT NEARBY too.");})
                .addOnFailureListener(e->{status.setText("RADIO ERROR");toast(e.getLocalizedMessage());});
    }
    private void startDiscovery(){
        client.stopDiscovery();discovered.keySet().retainAll(connected);
        client.startDiscovery(SERVICE_ID,discoveryCallback,new com.google.android.gms.nearby.connection.DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
                .addOnSuccessListener(v->{status.setText("SCANNING  /  LISTENING FOR PLAYERS");})
                .addOnFailureListener(e->{status.setText("SCAN ERROR");toast(e.getLocalizedMessage());});
    }
    private boolean locationReady(){
        android.location.LocationManager lm=(android.location.LocationManager)getSystemService(LOCATION_SERVICE);
        if(androidx.core.location.LocationManagerCompat.isLocationEnabled(lm))return true;
        toast("Turn on Location (and Bluetooth + Wi-Fi) on both phones, then try again.");
        startActivity(new android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        return false;
    }
    private void goLive(){
        if(!hasPermissions()){requestPermissionsIfNeeded();return;}
        if(!locationReady())return;
        startAdvertising();startDiscovery();
    }
    private boolean hasPermissions(){
        if(Build.VERSION.SDK_INT<=32&&ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return false;
        if(Build.VERSION.SDK_INT>=31&&(ContextCompat.checkSelfPermission(this,Manifest.permission.BLUETOOTH_ADVERTISE)!=PackageManager.PERMISSION_GRANTED||ContextCompat.checkSelfPermission(this,Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED||ContextCompat.checkSelfPermission(this,Manifest.permission.BLUETOOTH_SCAN)!=PackageManager.PERMISSION_GRANTED))return false;
        return Build.VERSION.SDK_INT<33||ContextCompat.checkSelfPermission(this,Manifest.permission.NEARBY_WIFI_DEVICES)==PackageManager.PERMISSION_GRANTED;
    }
    private final EndpointDiscoveryCallback discoveryCallback=new EndpointDiscoveryCallback(){
        @Override public void onEndpointFound(String id,DiscoveredEndpointInfo info){runOnUiThread(()->{discovered.put(id,info.getEndpointName());renderPeers();});}
        @Override public void onEndpointLost(String id){runOnUiThread(()->{if(!connected.contains(id))discovered.remove(id);renderPeers();});}
    };
    private final ConnectionLifecycleCallback connectionCallback=new ConnectionLifecycleCallback(){
        @Override public void onConnectionInitiated(String id,ConnectionInfo info){runOnUiThread(()->{discovered.put(id,info.getEndpointName());renderPeers();new android.app.AlertDialog.Builder(OfflineRadioActivity.this).setCancelable(false).setTitle("Connect to "+info.getEndpointName()+"?").setMessage("Compare this safety code on both devices: "+info.getAuthenticationDigits()).setPositiveButton("MATCH / CONNECT",(d,w)->client.acceptConnection(id,payloadCallback)).setNegativeButton("REJECT",(d,w)->client.rejectConnection(id)).show();});}
        @Override public void onConnectionResult(String id,ConnectionResolution result){runOnUiThread(()->{if(result.getStatus().getStatusCode()==ConnectionsStatusCodes.STATUS_OK){connected.add(id);status.setText("CONNECTED  /  "+connected.size()+" DEVICE(S). YOU CAN SEND NOW.");addLine("SYSTEM","Connected to "+discovered.getOrDefault(id,"PANOTI PLAYER"));renderPeers();}else toast("Not connected (code "+result.getStatus().getStatusCode()+"). Press MATCH / CONNECT on BOTH phones.");});}
        @Override public void onDisconnected(String id){runOnUiThread(()->{connected.remove(id);if((liveVoiceActive||livePlayer!=null)&&connected.isEmpty())stopLiveVoice();status.setText("DEVICE DISCONNECTED");renderPeers();});}
    };
    private final PayloadCallback payloadCallback=new PayloadCallback(){
        @Override public void onPayloadReceived(String id,Payload payload){
            runOnUiThread(()->{if(connected.add(id))renderPeers();});
            if(payload.getType()==Payload.Type.BYTES&&payload.asBytes()!=null){
                byte[] bytes=payload.asBytes();
                if(bytes.length>=8&&ByteBuffer.wrap(bytes).getInt()==LIVE_AUDIO_MAGIC){receiveLiveAudio(bytes);}
                else {String message=new String(bytes,StandardCharsets.UTF_8);runOnUiThread(()->addLine(discovered.getOrDefault(id,"CREW"),message));}
            }else if(payload.getType()==Payload.Type.FILE){
                incomingVoice.put(payload.getId(),payload);
                runOnUiThread(()->addLine(discovered.getOrDefault(id,"CREW"),"Incoming voice note..."));
            }
        }
        @Override public void onPayloadTransferUpdate(String id,PayloadTransferUpdate update){
            if(update.getStatus()==PayloadTransferUpdate.Status.SUCCESS){
                Payload payload=incomingVoice.remove(update.getPayloadId());
                if(payload!=null)runOnUiThread(()->playVoiceNote(payload));
            }else if(update.getStatus()==PayloadTransferUpdate.Status.FAILURE){
                incomingVoice.remove(update.getPayloadId());
                runOnUiThread(()->toast("Voice note transfer failed."));
            }
        }
    };
    private void renderPeers(){
        peerList.removeAllViews();if(discovered.isEmpty()){TextView none=text("No devices in range yet. Tap CONNECT NEARBY on both phones and keep them within a few metres.",12,color(R.color.panoti_muted),false);peerList.addView(none);return;}
        for(Map.Entry<String,String> e:discovered.entrySet()){String id=e.getKey();TextView row=text((connected.contains(id)?"CONNECTED  /  ":"CONNECT  /  ")+e.getValue(),12,color(R.color.panoti_text),true);row.setPadding(dp(13),dp(14),dp(13),dp(14));row.setBackground(shape(color(R.color.panoti_surface),13));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(6);peerList.addView(row,p);row.setOnClickListener(v->{if(connected.contains(id))return;connectTo(id,true);});}
    }
    private void connectTo(String id,boolean retry){
        client.requestConnection(localName,id,connectionCallback).addOnFailureListener(err->{
            if(retry&&err instanceof com.google.android.gms.common.api.ApiException
                    &&((com.google.android.gms.common.api.ApiException)err).getStatusCode()==ConnectionsStatusCodes.STATUS_ALREADY_CONNECTED_TO_ENDPOINT){
                client.disconnectFromEndpoint(id);
                status.setText("RESETTING THE LINK...");
                status.postDelayed(()->connectTo(id,false),1500);
            }else toast(err.getLocalizedMessage());
        });
    }
    private void sendMessage(){
        String message=composer.getText().toString().trim();
        if(message.isEmpty())return;
        if(connected.isEmpty()){toast("Connect to at least one nearby player first.");return;}
        Set<String> recipients=new HashSet<>(connected);
        byte[] bytes=(localName+": "+message).getBytes(StandardCharsets.UTF_8);
        for(String endpoint:recipients){
            client.sendPayload(endpoint,Payload.fromBytes(bytes))
                    .addOnFailureListener(e->runOnUiThread(()->toast(e.getLocalizedMessage())));
        }
        addLine("YOU",message);
        String lower=message.toLowerCase(java.util.Locale.ROOT);
        int aiIndex=lower.indexOf("@ai");
        if(aiIndex>=0){
            String prompt=message.substring(aiIndex+3).trim();
            if(prompt.isEmpty())prompt="hello";
            final String aiPrompt = prompt;
            if (OfflineAiModelManager.isModelInstalled(this)) {
                addLine("OFFLINE AI HOST", "Thinking on this phone…");
                OfflineAiModelManager.generate(this, aiPrompt, new OfflineAiModelManager.ReplyCallback() {
                    @Override public void onStatus(String message) { runOnUiThread(() -> status.setText("OFFLINE AI  /  "+message)); }
                    @Override public void onReply(String answer) { broadcastGameMasterReply(recipients, answer); }
                    @Override public void onError(String error) {
                        runOnUiThread(() -> {
                            addLine("AI FALLBACK", error);
                            broadcastGameMasterReply(recipients, OfflineGameMasterActivity.replyTo(aiPrompt));
                        });
                    }
                });
            } else {
                broadcastGameMasterReply(recipients, OfflineGameMasterActivity.replyTo(prompt));
            }
        }
        composer.setText("");
    }
    private void broadcastGameMasterReply(Set<String> recipients, String answer) {
        runOnUiThread(() -> {
            addLine("OFFLINE GAME MASTER", answer);
            String payloadText = localName + " / GAME MASTER: " + answer;
            byte[] reply = payloadText.getBytes(StandardCharsets.UTF_8);
            for (String endpoint : new HashSet<>(recipients)) {
                client.sendPayload(endpoint, Payload.fromBytes(reply))
                        .addOnFailureListener(e -> runOnUiThread(() -> toast("Game Master reply could not reach every nearby player.")));
            }
        });
    }
    private void addLine(String who,String message){if(feed==null)return;TextView line=text(who+"  /  "+message,11,color(R.color.panoti_text),false);line.setPadding(0,dp(4),0,dp(4));feed.addView(line);if(feed.getChildCount()>35)feed.removeViewAt(0);}
    private void stopRadio(){if(liveVoiceActive)stopLiveVoice();else releaseLiveAudio();client.stopAdvertising();client.stopDiscovery();client.stopAllEndpoints();connected.clear();discovered.clear();renderPeers();status.setText("RADIO OFF  /  STANDBY");}
    private void toast(String s){Toast.makeText(this,s==null?"Nearby radio update":s,Toast.LENGTH_LONG).show();}
    @Override protected void onStop(){
        if(liveVoiceActive)stopLiveVoice();
        else releaseLiveAudio();
        super.onStop();
    }

    @Override protected void onDestroy(){if(liveVoiceActive||livePlayer!=null||liveRecorder!=null)stopLiveVoice();if(recording){try{recorder.stop();}catch(RuntimeException ignored){}releaseRecorder();recording=false;}stopRadio();OfflineAiModelManager.release();super.onDestroy();}
}
