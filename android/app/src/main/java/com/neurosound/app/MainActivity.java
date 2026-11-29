package com.neurosound.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;
import android.graphics.Color;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;

@UnstableApi
public final class MainActivity extends Activity {
    private static final int PICK = 101;
    private MediaController controller;
    private ListenableFuture<MediaController> future;
    private TextView status;
    private Button toggle, stop, choose, mozart, beethoven, alpha, tone, white;
    private boolean released;
    private final Player.Listener listener = new Player.Listener() {
        @Override public void onEvents(Player player, Player.Events events) { update(); }
        @Override public void onPlayerError(PlaybackException error) { status.setText("Playback unavailable. Choose another file or retry."); }
    };
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        int pad=(int)(22*getResources().getDisplayMetrics().density);
        ScrollView sc = new ScrollView(this); sc.setFillViewport(true);
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad,pad,pad,pad); content.setBackgroundColor(Color.rgb(16,23,19)); sc.addView(content);
        TextView title=new TextView(this); title.setText("neurosound."); title.setTextSize(32); title.setTextColor(0xffd5edac); content.addView(title);
        status=new TextView(this); status.setTextColor(0xfff3f5ed); status.setTextSize(17); status.setText("Connecting to audio service…"); content.addView(status);
        choose=button(content,"Choose local audio",v->pick()); 
        mozart=button(content,"Mozart · K.448 (OGG)",v->consent(Uri.parse("https://upload.wikimedia.org/wikipedia/commons/e/ec/Mozart_K448.ogg"),"Mozart · K.448"));
        beethoven=button(content,"Beethoven · Moonlight (WAV)",v->consent(Uri.parse("https://upload.wikimedia.org/wikipedia/commons/9/97/Beethoven_Sonate_n14_1er_mvt.wav"),"Beethoven · Moonlight Sonata"));
        alpha=button(content,"10 Hz binaural · 5 min",v->consent(Uri.parse("neuro://alpha"),"Alpha · 200 / 210 Hz"));
        tone=button(content,"432 Hz pure tone · 5 min",v->consent(Uri.parse("neuro://tone"),"432 Hz pure tone"));
        white=button(content,"White noise · 5 min",v->consent(Uri.parse("neuro://white"),"White noise"));
        toggle=button(content,"Play / pause",v->{if(controller!=null){if(controller.isPlaying())controller.pause();else if(controller.getMediaItemCount()>0)resumeWithConsent();}});
        stop=button(content,"Stop",v->{if(controller!=null){controller.stop();controller.clearMediaItems();}});
        TextView note=new TextView(this);note.setTextColor(0xffb0beb1);note.setText("Development prototype. Start with low device volume. Stop if uncomfortable. Mozart recording: Alton and friend, CC BY-SA 3.0, 2005, OGG lossy. Beethoven recording: Dorian Pâquet, CC BY-SA 4.0, 2016, original WAV. Source links below. Background behavior needs physical-device testing.");content.addView(note);
        button(content,"Mozart recording licence · CC BY-SA 3.0",v->open("https://commons.wikimedia.org/wiki/File:Mozart_K448.ogg"));
        button(content,"Beethoven recording licence · CC BY-SA 4.0",v->open("https://commons.wikimedia.org/wiki/File:Beethoven_Sonate_n14_1er_mvt.wav"));
        setContentView(sc); enabled(false);
        future=new MediaController.Builder(this,new SessionToken(this,new ComponentName(this,PlaybackService.class))).buildAsync();
        future.addListener(()->{if(released)return;try{controller=future.get();controller.addListener(listener);enabled(true);update();}catch(Exception e){status.setText("Audio service connection failed.");}},this::runOnUiThread);
    }
    private Button button(LinearLayout parent,String title,View.OnClickListener handler){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setOnClickListener(handler);parent.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;}
    private void enabled(boolean yes){choose.setEnabled(yes);mozart.setEnabled(yes);beethoven.setEnabled(yes);toggle.setEnabled(yes);stop.setEnabled(yes);alpha.setEnabled(yes);tone.setEnabled(yes);white.setEnabled(yes);}
    private void update(){if(controller==null)return;boolean has=controller.getMediaItemCount()>0;CharSequence name=controller.getMediaMetadata().title;status.setText(has?(name==null?"Local audio":name)+" · "+(controller.isPlaying()?"Playing":controller.getPlaybackState()==Player.STATE_BUFFERING?"Loading":"Paused"):"Choose a recording.");toggle.setText(controller.isPlaying()?"Pause":"Play");toggle.setEnabled(has);stop.setEnabled(has);}
    private void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==PICK&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException e){status.setText("Could not keep access to this file.");return;}consent(u,"Local recording");}}
    private void consent(Uri uri,String title){new AlertDialog.Builder(this).setTitle("Start gently").setMessage("Set your device volume low. For binaural beats, use stereo headphones only if comfortable. Stop if you feel discomfort, ringing or dizziness. No medical benefit is guaranteed.").setNegativeButton("Not now",null).setPositiveButton("Play",(d,w)->{if(controller==null)return;controller.setVolume(0.1f);controller.setMediaItem(new MediaItem.Builder().setUri(uri).setMimeType("neuro".equals(uri.getScheme())?"audio/wav":null).setMediaMetadata(new MediaMetadata.Builder().setTitle(title).setArtist("NeuroSound").build()).build());controller.prepare();controller.play();}).show();}
    private void resumeWithConsent(){new AlertDialog.Builder(this).setTitle("Resume gently").setMessage("Keep the device volume low.").setNegativeButton("Cancel",null).setPositiveButton("Resume",(d,w)->{if(controller!=null){if(controller.getPlaybackState()==Player.STATE_ENDED)controller.seekToDefaultPosition();controller.play();}}).show();}
    private void open(String u){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}
    @Override protected void onDestroy(){released=true;if(controller!=null)controller.removeListener(listener);if(future!=null)MediaController.releaseFuture(future);super.onDestroy();}
}
