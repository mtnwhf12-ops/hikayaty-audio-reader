package com.moamen.hikayaty;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlayerActivity extends Activity implements PlaybackService.Listener {
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final ExecutorService pool = Executors.newSingleThreadExecutor();
  private Catalogue.Book book;
  private int section;
  private int bookIndex;
  private boolean advanced;
  private boolean userSeeking;
  private boolean preparing;
  private final List<File> pics = new ArrayList<File>();
  private int picIndex = 0;
  private long lastPicAt = 0;
  private SeekBar seek;
  private TextView meta, credit;
  private ImageButton play;
  private TextView speedBtn, voiceMale, voiceFemale;
  private TextView elapsed, remaining, author;
  private ImageView art;
  private String voice = Tts.VOICE_MALE;
  private static final float[] SPEEDS = {1f, 1.25f, 1.5f, 0.75f};
  private int speedIndex = 0;

  @Override protected void onCreate(Bundle b) {
    getWindow().getDecorView().setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    super.onCreate(b);
    setContentView(R.layout.activity_player);
    List<Catalogue.Book> books = Catalogue.load(this);
    int bi = getIntent().getIntExtra("book", 0);
    section = getIntent().getIntExtra("section", 0);
    if (books.isEmpty() || bi >= books.size()) { finish(); return; }
    book = books.get(bi);
    bookIndex = bi;
    if (section < 0 || section >= book.sections.size()) section = 0;
    if (b != null) {
      section = b.getInt("section", section);
      voice = b.getString("voice", voice);
      speedIndex = b.getInt("speedIndex", speedIndex);
    }
    art = findViewById(R.id.art);
    author = findViewById(R.id.author);
    elapsed = findViewById(R.id.elapsed);
    remaining = findViewById(R.id.remaining);
    meta = findViewById(R.id.meta);
    credit = findViewById(R.id.credit);
    play = findViewById(R.id.play);
    seek = findViewById(R.id.seek);
    ((TextView) findViewById(R.id.title)).setText(book.title);
    if (author != null) author.setText(book.author == null || book.author.length() == 0 ? "حكاياتي" : book.author);
    art.setImageBitmap(Covers.forBook(this, book.id, book.title, 1080));
    play.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        PlaybackService svc = PlaybackService.get();
        if (svc != null) svc.toggle(); else if (!preparing) prepareAndPlay();
      }
    });
    findViewById(R.id.back15).setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { PlaybackService s = PlaybackService.get(); if (s != null) s.seekTo(Math.max(0, s.position() - 15000)); }
    });
    findViewById(R.id.fwd15).setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { PlaybackService s = PlaybackService.get(); if (s != null) s.seekTo(s.position() + 15000); }
    });
    speedBtn = findViewById(R.id.speed);
    voiceMale = findViewById(R.id.voiceMale);
    voiceFemale = findViewById(R.id.voiceFemale);
    speedBtn.setText(speedLabel(SPEEDS[speedIndex]));
    speedBtn.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        speedIndex = (speedIndex + 1) % SPEEDS.length;
        float s = SPEEDS[speedIndex];
        speedBtn.setText(speedLabel(s));
        PlaybackService svc = PlaybackService.get();
        if (svc != null) svc.setSpeed(s);
      }
    });
    if (voiceMale != null) voiceMale.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { pickVoice(Tts.VOICE_MALE); }
    });
    if (voiceFemale != null) voiceFemale.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { pickVoice(Tts.VOICE_FEMALE); }
    });
    showVoice();
    View back = findViewById(R.id.back);
    if (back != null) back.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { finish(); }
    });
    findViewById(R.id.turn).setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { nextPic(true); }
    });
    findViewById(R.id.next_sec).setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { goSection(section + 1); }
    });
    findViewById(R.id.prev_sec).setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { goSection(section - 1); }
    });
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar sb, int p, boolean fromUser) { if (fromUser) userSeeking = true; }
      public void onStartTrackingTouch(SeekBar sb) { userSeeking = true; }
      public void onStopTrackingTouch(SeekBar sb) {
        userSeeking = false;
        PlaybackService s = PlaybackService.get();
        if (s != null && s.duration() > 0) s.seekTo(sb.getProgress());
      }
    });
    PlaybackService svc = PlaybackService.get();
    if (svc != null) svc.setListener(this);
    showSection();
    // A part that is already playing keeps playing: turning the phone must never
    // send the reader back to the beginning of the part.
    PlaybackService running = PlaybackService.get();
    if (running == null || running.section() != section || (!running.isPlaying() && running.position() == 0)) {
      prepareAndPlay();
    }
    ticker.run();
    Ui.dress(getWindow().getDecorView());
    Ui.insetBottom(findViewById(R.id.playerRoot), 0);
  }

  @Override protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putInt("section", section);
    out.putString("voice", voice);
    out.putInt("speedIndex", speedIndex);
  }

  private void goSection(int n) {
    if (n < 0 || n >= book.sections.size()) return;
    section = n;
    showSection();
    prepareAndPlay();
  }

  private static String speedLabel(float s) {
    if (s == 1f) return "١×";
    if (s == 0.75f) return "٠٫٧٥×";
    if (s == 1.25f) return "١٫٢٥×";
    return "١٫٥×";
  }

  /** The part's own photographs, one after another while the voice runs. */
  private void loadPictures(final String query, final int secIndex) {
    pool.execute(new Runnable() {
      public void run() {
        final List<File> found = new ArrayList<File>();
        File dir = new File(getFilesDir(), "pics");
        // The pictures of the five books travel inside the app, so a part always
        // has pictures to turn even with no network at all.
        for (int i = 1; i <= 4; i++) {
          File out = Http.cacheFile(dir, "b-" + book.id + "-p" + (secIndex + 1) + "-" + i + ".jpg");
          if (!Http.has(out)) {
            try {
              java.io.InputStream in = getAssets().open("pics/" + book.id + "-p" + (secIndex + 1) + "-" + i + ".jpg");
              java.io.FileOutputStream fo = new java.io.FileOutputStream(out);
              byte[] buf = new byte[16384];
              int n;
              while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
              fo.close();
              in.close();
            } catch (Exception e) { break; }
          }
          if (Http.has(out)) found.add(out);
        }
        String key = Integer.toHexString(query.hashCode());
        for (int i = 0; i < 4; i++) {
          File f = Http.cacheFile(dir, "p-" + key + "-" + i + ".jpg");
          if (Http.has(f) && !found.contains(f)) found.add(f);
        }
        if (found.size() < 2) {
          try {
            List<byte[]> data = Commons.photosFor(query, 700, 4);
            int i = 0;
            for (byte[] d : data) {
              File f = Http.cacheFile(dir, "p-" + key + "-" + i + ".jpg");
              Http.write(f, d);
              if (!found.contains(f)) found.add(f);
              i++;
            }
          } catch (Exception ignored) { }
        }
        ui.post(new Runnable() {
          public void run() {
            pics.clear();
            pics.addAll(found);
            picIndex = 0;
            showPic();
          }
        });
      }
    });
  }

  private void showPic() {
    PlaybackService svc = PlaybackService.get();
    android.util.Log.i("hikayaty", "picture " + (picIndex % Math.max(1, pics.size()) + 1) + "/" + pics.size()
        + " part=" + (section + 1) + " pos=" + (svc == null ? 0 : svc.position()));
    if (pics.isEmpty()) {
      art.setImageBitmap(Covers.forBook(this, book.id, book.title, 1080));
      return;
    }
    Bitmap bm = BitmapFactory.decodeFile(pics.get(picIndex % pics.size()).getAbsolutePath());
    if (bm != null) art.setImageBitmap(bm);
    credit.setText("صورة " + (picIndex % pics.size() + 1) + " من " + pics.size() + " · ويكيميديا كومنز");
  }

  private void nextPic(boolean byHand) {
    if (pics.size() < 2) {
      // a control that does nothing reads as a broken app: say why instead
      if (byHand) android.widget.Toast.makeText(this, "مفيش صورة تانية للجزء ده", android.widget.Toast.LENGTH_SHORT).show();
      return;
    }
    picIndex = (picIndex + 1) % pics.size();
    lastPicAt = System.currentTimeMillis();
    showPic();
  }

  private void setPlayIcon(boolean playing) {
    play.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
    play.setContentDescription(playing ? "إيقاف مؤقت" : "تشغيل");
  }

  private static String clock(int ms) {
    if (ms < 0) ms = 0;
    int total = ms / 1000;
    String s = (total / 60) + ":" + (total % 60 < 10 ? "0" : "") + (total % 60);
    StringBuilder b = new StringBuilder();
    for (char ch : s.toCharArray()) {
      if (ch >= '0' && ch <= '9') b.append((char) ('\u0660' + (ch - '0')));
      else b.append(ch);
    }
    return b.toString();
  }

  /** Two voices, one switch: the chosen one is filled, the other is plain. */
  private void pickVoice(String which) {
    if (which.equals(voice)) return;
    voice = which;
    showVoice();
    prepareAndPlay();
  }

  private void showVoice() {
    boolean male = Tts.VOICE_MALE.equals(voice);
    int on = 0xFFFFFFFF, off = getColor(R.color.muted);
    if (voiceMale != null) {
      voiceMale.setBackgroundResource(male ? R.drawable.pill_green : 0);
      voiceMale.setTextColor(male ? on : off);
    }
    if (voiceFemale != null) {
      voiceFemale.setBackgroundResource(male ? 0 : R.drawable.pill_green);
      voiceFemale.setTextColor(male ? off : on);
    }
  }

  private void showSection() {
    getPreferences(MODE_PRIVATE).edit().putInt("lastBook", bookIndex).putInt("lastSection", section).apply();
    Catalogue.Section s = book.sections.get(section);
    meta.setText("الجزء " + (section + 1) + " من " + book.sections.size());
    credit.setText("الصور: ويكيميديا كومنز");
  }

  /** The picture is fetched before the voice, so a section never opens blank. */
  private void loadArt(final String query) {
    pool.execute(new Runnable() {
      public void run() {
        File cache = new File(getFilesDir(), "images");
        File f = Http.cacheFile(cache, "sec-" + query.hashCode() + ".jpg");
        try {
          if (!Http.has(f)) {
            byte[] data = Commons.photoFor(query, 1200);
            if (data != null) Http.write(f, data);
          }
          if (Http.has(f)) {
            final Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bm != null) { ui.post(new Runnable() { public void run() { art.setImageBitmap(bm); } }); return; }
          }
          final Bitmap fallback = placeholder(book.title, section);
          ui.post(new Runnable() { public void run() { art.setImageBitmap(fallback); } });
        } catch (Exception e) {
          final Bitmap fallback = placeholder(book.title, section);
          ui.post(new Runnable() { public void run() { art.setImageBitmap(fallback); } });
        }
      }
    });
  }

  /** A section never opens blank: when no photograph arrives, the title's letter stands in. */
  private Bitmap placeholder(String title, int seed) {
    int[] colors = {0xFF0F5F4F, 0xFF7A4B2A, 0xFF2A4B7A, 0xFF6B2A4B, 0xFF4B6B2A};
    int color = colors[Math.abs(seed) % colors.length];
    Bitmap bm = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888);
    android.graphics.Canvas c = new android.graphics.Canvas(bm);
    c.drawColor(color);
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    p.setColor(android.graphics.Color.WHITE);
    p.setTextSize(300);
    p.setTextAlign(android.graphics.Paint.Align.CENTER);
    String t = title == null ? "" : title.trim();
    c.drawText(t.isEmpty() ? "ح" : t.substring(0, 1), 300, 400, p);
    return bm;
  }

  private void prepareAndPlay() {
    preparing = true;
    meta.setText("بجهّز الصوت…");
    play.setAlpha(0.45f);
    setPlayIcon(false);
    // Whatever happens in the background, the screen never stays on "preparing":
    // after a minute and a half the reader gets the retry line back.
    ui.postDelayed(new Runnable() {
      public void run() {
        if (preparing) {
          preparing = false;
          meta.setText(Http.online(PlayerActivity.this) ? "مش قادر أجيب الصوت دلوقتي — دوس شغّل تاني" : "مفيش نت — وصّل النت وجرّب تاني");
          play.setAlpha(1f);
          setPlayIcon(false);
        }
      }
    }, 90000);
    pool.execute(new Runnable() {
      public void run() {
            loadPictures(book.sections.get(section).imageQuery, section);
        Catalogue.Section s = book.sections.get(section);
        File cache = new File(getFilesDir(), "audio");
        File f = null;
        try {
          f = Tts.speakAny(PlayerActivity.this, s.text, voice, cache);
        } catch (Throwable e) { f = null; }
        if (f == null) {
          ui.post(new Runnable() { public void run() {
            preparing = false;
            meta.setText(Http.online(PlayerActivity.this) ? "مش قادر أجيب الصوت دلوقتي — دوس شغّل تاني" : "مفيش نت — وصّل النت وجرّب تاني");
            play.setAlpha(1f);
            setPlayIcon(false);
          } });
          return;
        }
        android.util.Log.i("hikayaty", "speak section=" + (section + 1) + " voice=" + voice
            + " file=" + f.getName() + " bytes=" + f.length());
        ui.post(new Runnable() { public void run() {
          preparing = false;
          meta.setText("الجزء " + (section + 1) + " من " + book.sections.size());
          play.setAlpha(1f);
          setPlayIcon(false);
        } });
        Intent i = new Intent(PlayerActivity.this, PlaybackService.class)
            .setAction(PlaybackService.ACTION_PLAY)
            .putExtra(PlaybackService.EXTRA_PATH, f.getAbsolutePath())
            .putExtra(PlaybackService.EXTRA_TITLE, book.title)
            .putExtra(PlaybackService.EXTRA_SECTION, section);
        startService(i);
      }
    });
  }

  private final Runnable ticker = new Runnable() {
    public void run() {
      PlaybackService s = PlaybackService.get();
      if (s != null && !userSeeking) {
        int d = s.duration();
        int pos = s.position();
        if (d > 0) { seek.setMax(d); seek.setProgress(pos); }
        setPlayIcon(s.isPlaying());
        // the picture turns with the voice: one new picture every nine seconds of
        // playback, counted from the audio position so it can never stall
        if (s.isPlaying() && pics.size() > 1) {
          int want = (Math.max(0, pos) / 9000) % pics.size();
          if (want != picIndex) { picIndex = want; showPic(); }
        }
        if (d > 0) {
          if (elapsed != null) elapsed.setText("مضى " + clock(pos));
          if (remaining != null) remaining.setText("الباقي " + clock(Math.max(0, d - pos)));
        }
        // the end of a part carries on into the next one, the way an audiobook should
        if (s.isPlaying()) advanced = false;
        if (!advanced && d > 0 && !s.isPlaying() && pos >= d - 800 && section + 1 < book.sections.size()) {
          advanced = true;
          goSection(section + 1);
        }
      }
      ui.postDelayed(this, 500);
    }
  };

  @Override public void onState(int section, int positionMs, int durationMs, boolean playing) {
    if (durationMs > 0 && !userSeeking) { seek.setMax(durationMs); seek.setProgress(positionMs); }
    setPlayIcon(playing);
  }

  @Override protected void onDestroy() { super.onDestroy(); pool.shutdown(); }
}
