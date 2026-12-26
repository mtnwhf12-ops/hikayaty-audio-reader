package com.moamen.hikayaty;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import java.io.File;

/**
 * One player for the whole app. The notification and the screen are the same
 * state: both read this service, there is no second MediaPlayer anywhere.
 */
public class PlaybackService extends Service implements MediaPlayer.OnCompletionListener {
  public interface Listener { void onState(int section, int positionMs, int durationMs, boolean playing); }

  public static final String ACTION_PLAY = "com.moamen.hikayaty.PLAY";
  public static final String ACTION_TOGGLE = "com.moamen.hikayaty.TOGGLE";
  public static final String ACTION_STOP = "com.moamen.hikayaty.STOP";
  public static final String EXTRA_PATH = "path";
  public static final String EXTRA_TITLE = "title";
  public static final String EXTRA_SECTION = "section";

  private static final String CHANNEL = "playback";
  private static PlaybackService instance;
  private MediaPlayer player;
  private MediaSession session;
  private Listener listener;
  private String title = "";
  private int section = 0;
  private boolean prepared = false;
  private float speed = 1f;

  public static PlaybackService get() { return instance; }

  @Override public void onCreate() {
    super.onCreate();
    instance = this;
    createChannel();
    session = new MediaSession(this, "hikayaty");
    session.setActive(true);
  }

  public void setListener(Listener l) { this.listener = l; }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent == null) return START_STICKY;
    String action = intent.getAction();
    if (ACTION_PLAY.equals(action)) {
      String path = intent.getStringExtra(EXTRA_PATH);
      title = intent.getStringExtra(EXTRA_TITLE);
      section = intent.getIntExtra(EXTRA_SECTION, 0);
      if (path != null) start(path);
    } else if (ACTION_TOGGLE.equals(action)) {
      toggle();
    } else if (ACTION_STOP.equals(action)) {
      stopSelf();
    }
    return START_STICKY;
  }

  private void start(String path) {
    try {
      if (player != null) { player.release(); player = null; }
      player = new MediaPlayer();
      player.setDataSource(path);
      player.setOnCompletionListener(this);
      player.prepare();
      player.start();
      prepared = true;
      applySpeed();
      startForeground(1, buildNotification(true));
      push();
    } catch (Exception e) {
      prepared = false;
    }
  }

  public void toggle() {
    if (player == null) return;
    if (player.isPlaying()) { player.pause(); }
    else if (prepared) {
      // At the very end the button starts the part again instead of doing nothing.
      try {
        int d = player.getDuration();
        if (d > 0 && player.getCurrentPosition() >= d - 700) player.seekTo(0);
      } catch (Exception ignored) { }
      player.start();
    }
    getSystemService(NotificationManager.class).notify(1, buildNotification(player.isPlaying()));
    push();
  }

  public void seekTo(int ms) { if (player != null) { player.seekTo(ms); push(); } }

  /** Playback speed, kept across tracks so the choice survives a section change. */
  public void setSpeed(float s) {
    speed = s;
    applySpeed();
    push();
  }

  public float speed() { return speed; }

  private void applySpeed() {
    if (player == null || !prepared) return;
    try {
      android.media.PlaybackParams p = new android.media.PlaybackParams();
      p.setSpeed(speed);
      player.setPlaybackParams(p);
    } catch (Exception ignored) { }
  }

  public int position() { return player != null && prepared ? player.getCurrentPosition() : 0; }
  public int duration() { return player != null && prepared ? player.getDuration() : 0; }
  public boolean isPlaying() { return player != null && prepared && player.isPlaying(); }
  public int section() { return section; }

  private void push() {
    if (listener != null) listener.onState(section, position(), duration(), isPlaying());
    if (session != null) {
      PlaybackState st = new PlaybackState.Builder()
          .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_SEEK_TO)
          .setState(isPlaying() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, position(), 1f)
          .build();
      session.setPlaybackState(st);
    }
  }

  private Notification buildNotification(boolean playing) {
    Intent open = new Intent(this, PlayerActivity.class);
    PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE);
    Intent toggle = new Intent(this, PlaybackService.class).setAction(ACTION_TOGGLE);
    PendingIntent pt = PendingIntent.getService(this, 1, toggle, PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Builder(this, CHANNEL)
        .setContentTitle(title)
        .setContentText("الجزء " + (section + 1))
        .setSmallIcon(R.drawable.ic_notif)
        .setContentIntent(pi)
        .addAction(new Notification.Action.Builder(null, playing ? "إيقاف مؤقت" : "شغّل", pt).build())
        .setOngoing(playing)
        .build();
  }

  private void createChannel() {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel ch = new NotificationChannel(CHANNEL, "التشغيل", NotificationManager.IMPORTANCE_LOW);
      getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }
  }

  @Override public void onCompletion(MediaPlayer mp) { push(); }

  @Override public void onDestroy() {
    if (player != null) { player.release(); player = null; }
    if (session != null) { session.release(); session = null; }
    instance = null;
    super.onDestroy();
  }

  @Override public IBinder onBind(Intent intent) { return null; }
}
