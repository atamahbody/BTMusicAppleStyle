package com.ata.btmusic;

import android.app.Activity;
import android.app.Notification;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private MediaSessionManager manager;
    private MediaController controller;
    private TextView title, artist, elapsed, duration, connection;
    private ImageView artwork;
    private Button play;
    private SeekBar seek;
    private boolean seeking = false;
    private final MediaController.Callback callback = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata metadata) { runOnUiThread(() -> showMetadata(metadata)); }
        @Override public void onPlaybackStateChanged(PlaybackState state) { runOnUiThread(() -> showPlayback(state)); }
    };

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildUi();
        manager = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        connection.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private void buildUi() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(34, 20, 34, 20);
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(24,27,43), Color.rgb(9,11,18), Color.rgb(18,19,32)});
        root.setBackground(gradient);

        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setOrientation(LinearLayout.HORIZONTAL);
        connection = text("●  BT MUSIC  ·  برای اتصال لمس کن", 13, Color.LTGRAY, false);
        top.addView(connection, new LinearLayout.LayoutParams(0, 48, 1));
        TextView brand = text("NOW PLAYING", 11, 0xFF9CA3B8, true); top.addView(brand);
        root.addView(top);

        LinearLayout center = new LinearLayout(this); center.setGravity(Gravity.CENTER); center.setOrientation(LinearLayout.HORIZONTAL);
        artwork = new ImageView(this); artwork.setScaleType(ImageView.ScaleType.CENTER_CROP); artwork.setImageDrawable(noteArt());
        artwork.setBackground(bg(0xFF343754, 28)); artwork.setClipToOutline(true);
        LinearLayout.LayoutParams artP = new LinearLayout.LayoutParams(250, 250); artP.setMargins(10, 12, 42, 12); center.addView(artwork, artP);

        LinearLayout info = new LinearLayout(this); info.setGravity(Gravity.CENTER_VERTICAL); info.setOrientation(LinearLayout.VERTICAL);
        title = text("منتظر پخش موسیقی", 25, Color.WHITE, true); title.setGravity(Gravity.CENTER_VERTICAL);
        artist = text("گوشی را از طریق بلوتوث متصل و موسیقی را پخش کنید", 14, 0xFFB4B6C5, false); artist.setGravity(Gravity.CENTER_VERTICAL);
        info.addView(title); LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2); ap.topMargin = 12; info.addView(artist, ap);
        center.addView(info, new LinearLayout.LayoutParams(0, -2, 1)); root.addView(center, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout times = new LinearLayout(this); times.setGravity(Gravity.CENTER_VERTICAL);
        elapsed = text("0:00", 12, 0xFFB7B8C6, false); duration = text("0:00", 12, 0xFFB7B8C6, false);
        times.addView(elapsed); seek = new SeekBar(this); seek.setMax(1000); seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFD8D8FF));
        seek.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        times.addView(seek, new LinearLayout.LayoutParams(0, 38, 1)); times.addView(duration); root.addView(times);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { if (u && controller != null) elapsed.setText(format((long)(p/1000.0*currentDuration()))); }
            public void onStartTrackingTouch(SeekBar s) { seeking = true; }
            public void onStopTrackingTouch(SeekBar s) { seeking = false; if (controller != null) controller.getTransportControls().seekTo((long)(s.getProgress()/1000.0*currentDuration())); }
        });

        LinearLayout controls = new LinearLayout(this); controls.setGravity(Gravity.CENTER); controls.setPadding(0, 8, 0, 0);
        Button prev = control("|◀", false), next = control("▶|", false); play = control("▶", true);
        controls.addView(prev); controls.addView(play); controls.addView(next); root.addView(controls);
        prev.setOnClickListener(v -> { if (controller != null) controller.getTransportControls().skipToPrevious(); else noSession(); });
        next.setOnClickListener(v -> { if (controller != null) controller.getTransportControls().skipToNext(); else noSession(); });
        play.setOnClickListener(v -> { if (controller != null) { PlaybackState s=controller.getPlaybackState(); if(s!=null && s.getState()==PlaybackState.STATE_PLAYING) controller.getTransportControls().pause(); else controller.getTransportControls().play(); } else noSession(); });
        setContentView(root);
    }
    private Button control(String label, boolean primary) {
        Button b = new Button(this); b.setText(label); b.setTextSize(primary?25:20); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setBackground(bg(primary?0xFF555A82:0xFF292D40, 100));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(primary?82:68, primary?68:58); p.setMargins(18, 0, 18, 0); b.setLayoutParams(p); return b;
    }
    private android.graphics.drawable.Drawable noteArt() {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF6975A9,0xFF34395D,0xFF8A78B9}); d.setCornerRadius(28); return d;
    }
    private void noSession() { Toast.makeText(this, "ابتدا دسترسی اعلان‌ها را فعال کنید و موسیقی را از گوشی پخش کنید.", Toast.LENGTH_LONG).show(); }
    private long currentDuration() { if (controller==null || controller.getMetadata()==null) return 0; return controller.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION); }
    private String format(long ms) { long sec=Math.max(0,ms/1000); return String.format(Locale.getDefault(), "%d:%02d", sec/60, sec%60); }
    private void showMetadata(MediaMetadata m) {
        if (m==null) return;
        String t=m.getString(MediaMetadata.METADATA_KEY_TITLE); String a=m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        title.setText(t==null?"Unknown track":t); artist.setText(a==null?"Bluetooth audio":a);
        Bitmap art=m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART); if(art==null) art=m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if(art!=null) artwork.setImageBitmap(art); else artwork.setImageDrawable(noteArt());
        long d=m.getLong(MediaMetadata.METADATA_KEY_DURATION); duration.setText(format(d));
    }
    private void showPlayback(PlaybackState s) {
        if(s==null) return; play.setText(s.getState()==PlaybackState.STATE_PLAYING?"Ⅱ":"▶");
        long d=currentDuration(); if(d>0 && !seeking) { seek.setProgress((int)Math.min(1000, s.getPosition()*1000/d)); elapsed.setText(format(s.getPosition())); duration.setText(format(d)); }
    }
    private void connectSession() {
        try {
            List<MediaController> sessions=manager.getActiveSessions(new ComponentName(this, MusicNotificationListener.class));
            MediaController chosen=null;
            for(MediaController c:sessions) { PlaybackState s=c.getPlaybackState(); if(s!=null && s.getState()==PlaybackState.STATE_PLAYING) { chosen=c; break; } }
            if(chosen==null && !sessions.isEmpty()) chosen=sessions.get(0);
            if(controller!=null) controller.unregisterCallback(callback);
            controller=chosen;
            if(controller!=null) { controller.registerCallback(callback); showMetadata(controller.getMetadata()); showPlayback(controller.getPlaybackState()); connection.setText("●  متصل به نشست پخش رسانه"); }
            else { connection.setText("●  منتظر اتصال بلوتوث"); }
        } catch(SecurityException e) { connection.setText("برای فعال‌سازی لمس کنید: دسترسی اعلان‌ها"); }
        catch(Exception e) { connection.setText("در انتظار پخش موسیقی"); }
    }
    @Override protected void onResume() { super.onResume(); connectSession(); }
    @Override protected void onDestroy() { if(controller!=null) controller.unregisterCallback(callback); super.onDestroy(); }
}
