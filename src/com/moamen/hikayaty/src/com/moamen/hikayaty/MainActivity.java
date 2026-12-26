package com.moamen.hikayaty;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
  private final ExecutorService pool = Executors.newFixedThreadPool(3);
  private final Handler ui = new Handler(Looper.getMainLooper());
  private List<Catalogue.Book> books;
  private LinearLayout list;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    setContentView(R.layout.activity_home);
    list = findViewById(R.id.books);
    books = Catalogue.load(this);
    if (books.isEmpty()) {
      TextView t = new TextView(this);
      t.setText("مش قادر أقرا الكتب دلوقتي");
      list.addView(t);
      return;
    }
    for (final Catalogue.Book book : books) {
      View row = LayoutInflater.from(this).inflate(R.layout.item_book, list, false);
      ((TextView) row.findViewById(R.id.title)).setText(book.title);
      ((TextView) row.findViewById(R.id.sub)).setText(book.author + "  " + arabicNumber(book.sections.size()) + " أجزاء");
      row.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { open(book, 0); }
      });
      list.addView(row);
      final ImageView cover = (ImageView) row.findViewById(R.id.cover);
      cover.setImageBitmap(placeholder(book.title, list.getChildCount()));
      loadCover(book, cover);
    }
    View cont = findViewById(R.id.continueCard);
    int lastBook = getPreferences(MODE_PRIVATE).getInt("lastBook", -1);
    if (lastBook >= 0 && lastBook < books.size()) {
      cont.setVisibility(View.VISIBLE);
      final Catalogue.Book book = books.get(lastBook);
      ((TextView) findViewById(R.id.continueTitle)).setText(book.title);
      ((TextView) findViewById(R.id.continueSub)).setText("الجزء " + (getPreferences(MODE_PRIVATE).getInt("lastSection", 0) + 1));
      cont.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { open(book, getPreferences(MODE_PRIVATE).getInt("lastSection", 0)); }
      });
    }
  }

  private void open(Catalogue.Book book, int section) {
    int idx = books.indexOf(book);
    getPreferences(MODE_PRIVATE).edit().putInt("lastBook", idx).putInt("lastSection", section).apply();
    Intent i = new Intent(this, PlayerActivity.class);
    i.putExtra("book", idx);
    i.putExtra("section", section);
    startActivity(i);
  }

  /** Arabic-Indic digits: the emulator font has no glyphs for the Latin ones. */
  private String arabicNumber(int n) {
    String digits = "٠١٢٣٤٥٦٧٨٩";
    StringBuilder b = new StringBuilder();
    for (char c : String.valueOf(n).toCharArray()) b.append(digits.charAt(c - '0'));
    return b.toString();
  }

  /** Never a white box: a coloured card with the book's first letter shows at once. */
  private Bitmap placeholder(String title, int seed) {
    int[] colors = {0xFF0F5F4F, 0xFF7A4B2A, 0xFF2A4B7A, 0xFF6B2A4B, 0xFF4B6B2A};
    int color = colors[Math.abs(seed) % colors.length];
    Bitmap bm = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(bm);
    c.drawColor(color);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(Color.WHITE);
    p.setTextSize(150);
    p.setTextAlign(Paint.Align.CENTER);
    String letter = title.trim().isEmpty() ? "ح" : title.trim().substring(0, 1);
    c.drawText(letter, 150, 200, p);
    return bm;
  }

  /** A picture for every cover, from Commons, cached; the row stays honest while it loads. */
  private void loadCover(final Catalogue.Book book, final ImageView view) {
    pool.execute(new Runnable() {
      public void run() {
        File cache = new File(getFilesDir(), "images");
        File f = Http.cacheFile(cache, "cover-" + book.id + ".jpg");
        try {
          if (!Http.has(f)) {
            byte[] data = Commons.photoFor(book.sections.get(0).imageQuery, 1200);
            if (data != null) Http.write(f, data);
          }
          if (Http.has(f)) {
            final Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bm != null) ui.post(new Runnable() { public void run() { view.setImageBitmap(bm); } });
          }
        } catch (Exception ignored) { }
      }
    });
  }

  @Override protected void onDestroy() { super.onDestroy(); pool.shutdown(); }
}
