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
public final class BackgroundActivity extends Activity {
    private static final int PICK = 101;
    private MediaController controller;
    private ListenableFuture<MediaController> future;
    private TextView status;
    private Button toggle, stop, choose, alpha, tone, white;
    private final java.util.ArrayList<Button> tracks=new java.util.ArrayList<>();
    private android.widget.SeekBar seek;
    private TextView elapsed;
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean dragging;
    private final Runnable progress=new Runnable(){public void run(){if(released)return;updateProgress();handler.postDelayed(this,500);}};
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
        content.setPadding(pad,pad,pad,pad);sc.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();}); content.setBackgroundColor(Color.rgb(16,23,19)); sc.addView(content);
        TextView title=new TextView(this); title.setText("Background player"); title.setTextSize(32); title.setTextColor(0xffd5edac); content.addView(title);
        status=new TextView(this); status.setTextColor(0xfff3f5ed); status.setTextSize(17); status.setText("Connecting to audio service…"); content.addView(status);
        TextView intro=label(content,"Screen-off listening · Native audio",14,0xffb0beb1);
        button(content,"‹  Return to NeuroSound",v->exitToApp(),false);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(pad/2,pad/2,pad/2,pad/2);panel.setBackground(shape(0xff24382a));content.addView(panel);
        elapsed=label(panel,"0:00 / 0:00",14,0xffb0beb1);
        seek=new android.widget.SeekBar(this);seek.setMax(1000);panel.addView(seek);
        seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(android.widget.SeekBar bar,int value,boolean user){}public void onStartTrackingTouch(android.widget.SeekBar bar){dragging=true;}public void onStopTrackingTouch(android.widget.SeekBar bar){dragging=false;if(controller!=null&&controller.getDuration()>0)controller.seekTo(controller.getDuration()*bar.getProgress()/1000);}});
        toggle=button(panel,"Play / pause",v->{if(controller!=null){if(controller.isPlaying())controller.pause();else if(controller.getMediaItemCount()>0)resumeWithConsent();}},true);
        stop=button(panel,"Stop",v->{if(controller!=null){controller.stop();controller.clearMediaItems();}},false);
        label(panel,"Digital volume · start low",13,0xffb0beb1);
        android.widget.SeekBar volume=new android.widget.SeekBar(this);volume.setMax(100);volume.setProgress(10);panel.addView(volume);volume.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(android.widget.SeekBar bar,int value,boolean user){if(user&&controller!=null)controller.setVolume(value/100f);}public void onStartTrackingTouch(android.widget.SeekBar bar){}public void onStopTrackingTouch(android.widget.SeekBar bar){}});
        label(content,"Offline recordings",21,0xfff3f5ed);
        try(java.io.InputStream in=getAssets().open("www/audio/manifest.json")){java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);org.json.JSONArray list=new org.json.JSONArray(out.toString("UTF-8"));for(int i=0;i<list.length();i++){org.json.JSONObject r=list.getJSONObject(i);String name=r.getString("name"),path=r.getString("url");tracks.add(button(content,name,v->consent(Uri.parse("asset:///www"+path),name),false));label(content,r.getString("credit")+" · "+r.getString("license"),11,0xffb0beb1);}}
        catch(Exception e){label(content,"Bundled recording catalogue unavailable",13,0xffb0beb1);}
        label(content,"Generated sessions · 5 min",21,0xfff3f5ed);
        alpha=button(content,"Alpha · 10 Hz binaural",v->consent(Uri.parse("neuro://alpha"),"Alpha · 200 / 210 Hz"),false);
        tone=button(content,"432 Hz pure tone",v->consent(Uri.parse("neuro://tone"),"432 Hz pure tone"),false);
        white=button(content,"White noise",v->consent(Uri.parse("neuro://white"),"White noise"),false);
        choose=button(content,"Choose local audio",v->pick(),false);
        label(content,"Start at a comfortable low volume. Stop if uncomfortable. Background mode uses a separate native player; returning to the main app stops this session. Physical screen-off performance still requires device testing. Recording source links are in the main Library.",13,0xffb0beb1);
        setContentView(sc); enabled(false);handler.post(progress);
        future=new MediaController.Builder(this,new SessionToken(this,new ComponentName(this,PlaybackService.class))).buildAsync();
        future.addListener(()->{if(released)return;try{controller=future.get();controller.addListener(listener);enabled(true);update();}catch(Exception e){status.setText("Audio service connection failed.");}},this::runOnUiThread);
    }
    private android.graphics.drawable.GradientDrawable shape(int color){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(18*getResources().getDisplayMetrics().density);return d;}
    private TextView label(LinearLayout parent,String text,int size,int color){TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,8,0,8);parent.addView(t);return t;}
    private Button button(LinearLayout parent,String title,View.OnClickListener listener,boolean primary){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(primary?0xff19271e:0xfff3f5ed);b.setBackground(shape(primary?0xffd5edac:0xff304638));b.setOnClickListener(listener);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,(int)(52*getResources().getDisplayMetrics().density));p.setMargins(0,6,0,6);parent.addView(b,p);return b;}
    private void enabled(boolean yes){choose.setEnabled(yes);for(Button b:tracks)b.setEnabled(yes);toggle.setEnabled(yes);stop.setEnabled(yes);alpha.setEnabled(yes);tone.setEnabled(yes);white.setEnabled(yes);}
    private void update(){if(controller==null)return;boolean has=controller.getMediaItemCount()>0;CharSequence name=controller.getMediaMetadata().title;status.setText(has?(name==null?"Local audio":name)+" · "+(controller.isPlaying()?"Playing":controller.getPlaybackState()==Player.STATE_BUFFERING?"Loading":"Paused"):"Choose a recording.");toggle.setText(controller.isPlaying()?"Pause":"Play");toggle.setEnabled(has);stop.setEnabled(has);seek.setEnabled(has);updateProgress();}
    private String clock(long ms){long sec=Math.max(0,ms)/1000;return (sec/60)+":"+String.format(java.util.Locale.US,"%02d",sec%60);}
    private void updateProgress(){if(controller==null||seek==null)return;long d=controller.getDuration(),p=controller.getCurrentPosition();elapsed.setText(clock(p)+" / "+clock(d));if(!dragging)seek.setProgress(d>0?(int)Math.min(1000,p*1000/d):0);}
    private void exitToApp(){if(controller!=null){controller.stop();controller.clearMediaItems();}finish();}
    @Override public void onBackPressed(){exitToApp();}
    private void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==PICK&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();try{getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException e){status.setText("Could not keep access to this file.");return;}consent(u,"Local recording");}}
    private void consent(Uri uri,String title){new AlertDialog.Builder(this).setTitle("Start gently").setMessage("Set your device volume low. For binaural beats, use stereo headphones only if comfortable. Stop if you feel discomfort, ringing or dizziness. No medical benefit is guaranteed.").setNegativeButton("Not now",null).setPositiveButton("Play",(d,w)->{if(controller==null)return;controller.setVolume(0.1f);controller.setMediaItem(new MediaItem.Builder().setUri(uri).setMimeType("neuro".equals(uri.getScheme())?"audio/wav":null).setMediaMetadata(new MediaMetadata.Builder().setTitle(title).setArtist("NeuroSound").build()).build());controller.prepare();controller.play();}).show();}
    private void resumeWithConsent(){new AlertDialog.Builder(this).setTitle("Resume gently").setMessage("Keep the device volume low.").setNegativeButton("Cancel",null).setPositiveButton("Resume",(d,w)->{if(controller!=null){if(controller.getPlaybackState()==Player.STATE_ENDED)controller.seekToDefaultPosition();controller.play();}}).show();}
    private void open(String u){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}
    @Override protected void onDestroy(){released=true;handler.removeCallbacks(progress);if(controller!=null)controller.removeListener(listener);if(future!=null)MediaController.releaseFuture(future);super.onDestroy();}
}
