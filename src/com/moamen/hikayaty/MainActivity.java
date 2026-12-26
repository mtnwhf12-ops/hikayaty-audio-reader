package com.moamen.hikayaty;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Button;
import android.widget.Toast;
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
import android.widget.FrameLayout;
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

  private static final int PICK_PDF = 41;

  @Override protected void onCreate(Bundle b) {
    getWindow().getDecorView().setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    super.onCreate(b);
    setContentView(R.layout.activity_home);
    list = findViewById(R.id.books);
    Button add = findViewById(R.id.addBook);
    if (add != null) add.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { pickPdf(); }
    });
    Button byName = findViewById(R.id.addByName);
    if (byName != null) byName.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { askName(); }
    });
    View search = findViewById(R.id.searchBtn);
    if (search != null) search.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { askName(); }
    });
    View navAdd = findViewById(R.id.navAdd);
    if (navAdd != null) navAdd.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { pickPdf(); }
    });
    View navLibrary = findViewById(R.id.navLibrary);
    if (navLibrary != null) navLibrary.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        android.widget.ScrollView sc = findViewById(R.id.scroller);
        if (sc != null) sc.smoothScrollTo(0, 0);
      }
    });
    View allBooks = findViewById(R.id.allBooks);
    if (allBooks != null) allBooks.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        android.widget.ScrollView sc = findViewById(R.id.scroller);
        View grid = findViewById(R.id.books);
        if (sc != null && grid != null) sc.smoothScrollTo(0, Math.max(0, grid.getTop() - 60));
      }
    });
    View navAbout = findViewById(R.id.navAbout);
    if (navAbout != null) navAbout.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { about(); }
    });
    View navListen = findViewById(R.id.navListen);
    if (navListen != null) navListen.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { openResume(); }
    });

    books = Catalogue.load(this);
    if (books.isEmpty()) {
      TextView t = new TextView(this);
      t.setText("مش قادر أقرا الكتب دلوقتي");
      list.addView(t);
      Ui.dress(getWindow().getDecorView());
      return;
    }
    hero();
    grid();
    Ui.dress(getWindow().getDecorView());
    Ui.insetBottom(findViewById(R.id.bottomBar), 6);
  }

  private void pickPdf() {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("application/pdf");
    startActivityForResult(i, PICK_PDF);
  }

  /** The one book he is in the middle of, big enough to start again from here. */
  private void hero() {
    final int last = getPreferences(MODE_PRIVATE).getInt("lastBook", -1);
    final boolean resuming = last >= 0 && last < books.size();
    final Catalogue.Book book = books.get(resuming ? last : 0);
    FrameLayout card = findViewById(R.id.continueCard);
    if (card == null) return;
    ((TextView) findViewById(R.id.continueTitle)).setText(book.title);
    TextView author = findViewById(R.id.continueAuthor);
    if (author != null) author.setText(book.author == null ? "" : book.author);
    TextView sub = findViewById(R.id.continueSub);
    if (sub != null) {
      sub.setText(resuming
          ? "كمل من الجزء " + arabicNumber(getPreferences(MODE_PRIVATE).getInt("lastSection", 0) + 1)
          : "ابدأ من هنا");
    }
    final ImageView cover = findViewById(R.id.continueCover);
    if (cover != null) {
      cover.setImageBitmap(Covers.forBook(this, book.id, book.title, 1080));
      loadCover(book, cover);
    }
    card.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        open(book, resuming ? getPreferences(MODE_PRIVATE).getInt("lastSection", 0) : 0);
      }
    });
  }

  private void grid() {
    final int gap = (int) (12 * getResources().getDisplayMetrics().density);
    android.widget.LinearLayout rowView = null;
    int perRow = 2;
    for (int bi2 = 0; bi2 < books.size(); bi2++) {
      final Catalogue.Book book = books.get(bi2);
      if (bi2 % perRow == 0) {
        rowView = new android.widget.LinearLayout(this);
        rowView.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        rowView.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT));
        list.addView(rowView);
      }
      View row = LayoutInflater.from(this).inflate(R.layout.item_book_grid, rowView, false);
      android.widget.LinearLayout.LayoutParams lp = (android.widget.LinearLayout.LayoutParams) row.getLayoutParams();
      lp.setMarginEnd(bi2 % perRow == 0 ? gap : 0);
      lp.setMarginStart(bi2 % perRow == 0 ? 0 : gap);
      row.setLayoutParams(lp);
      ((TextView) row.findViewById(R.id.title)).setText(book.title);
      ((TextView) row.findViewById(R.id.sub)).setText(book.author + "  ·  " + arabicNumber(book.sections.size()) + " أجزاء");
      row.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) { open(book, 0); }
      });
      if (book.id != null && book.id.startsWith("imp")) {
        row.setOnLongClickListener(new View.OnLongClickListener() {
          public boolean onLongClick(View v) {
            new android.app.AlertDialog.Builder(MainActivity.this)
                .setMessage("تحذف «" + book.title + "» من المكتبة؟")
                .setNegativeButton("لا", null)
                .setPositiveButton("احذف", new android.content.DialogInterface.OnClickListener() {
                  public void onClick(android.content.DialogInterface d, int w) {
                    Catalogue.removeImported(MainActivity.this, book.id);
                    recreate();
                  }
                }).show();
            return true;
          }
        });
      }
      rowView.addView(row);
      final ImageView cover = (ImageView) row.findViewById(R.id.cover);
      cover.setImageBitmap(Covers.forBook(this, book.id, book.title, 720));
      loadCover(book, cover);
    }
  }

  /** «استمع» in the bar always lands where he stopped, never at the beginning. */
  private void openResume() {
    int last = getPreferences(MODE_PRIVATE).getInt("lastBook", -1);
    if (last < 0 || last >= books.size()) last = 0;
    open(books.get(last), getPreferences(MODE_PRIVATE).getInt("lastSection", 0));
  }

  private void about() {
    android.app.AlertDialog d = new android.app.AlertDialog.Builder(this)
        .setTitle("حكاياتي")
        .setMessage("حكايات عربية مسموعة.\n\nالكتب من ويكي مصدر، والصور من ويكيميديا كومنز.\nالإصدار ٩.")
        .setPositiveButton("تمام", null)
        .create();
    d.show();
    Ui.dress(d.getWindow() == null ? getWindow().getDecorView() : d.getWindow().getDecorView());
  }

  /** Import a public-domain Arabic book from Wikisource by its name. */
  private void askName() {
    final android.widget.EditText input = new android.widget.EditText(this);
    input.setHint("اسم الكتاب");
    new android.app.AlertDialog.Builder(this)
        .setTitle("ضيف كتاب بالاسم")
        .setView(input)
        .setNegativeButton("إلغاء", null)
        .setPositiveButton("دوّر", new android.content.DialogInterface.OnClickListener() {
          public void onClick(android.content.DialogInterface d, int w) {
            String q = input.getText().toString().trim();
            if (q.length() > 0) searchName(q);
          }
        }).show();
  }

  private void searchName(final String q) {
    Toast.makeText(this, "بدوّر…", Toast.LENGTH_SHORT).show();
    pool.execute(new Runnable() {
      public void run() {
        final java.util.List<String> titles = new java.util.ArrayList<>();
        try {
          String u = "https://ar.wikisource.org/w/api.php?action=query&list=search&srsearch="
              + java.net.URLEncoder.encode(q, "UTF-8") + "&srlimit=8&format=json";
          org.json.JSONObject o = new org.json.JSONObject(new String(Http.get(u, 20000), "UTF-8"));
          org.json.JSONArray arr = o.getJSONObject("query").getJSONArray("search");
          for (int i = 0; i < arr.length(); i++) titles.add(arr.getJSONObject(i).getString("title"));
        } catch (Exception ignored) { }
        ui.post(new Runnable() {
          public void run() {
            if (titles.isEmpty()) {
              Toast.makeText(MainActivity.this, Http.online(MainActivity.this)
                  ? "مش لاقي كتاب بالاسم ده" : "مفيش نت — وصّل النت وجرّب تاني", Toast.LENGTH_LONG).show();
              return;
            }
            new android.app.AlertDialog.Builder(MainActivity.this)
                .setTitle("اختار الكتاب")
                .setItems(titles.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                  public void onClick(android.content.DialogInterface d, int which) { importByName(titles.get(which)); }
                }).show();
          }
        });
      }
    });
  }

  private void importByName(final String title) {
    Toast.makeText(this, "بستخرج النص…", Toast.LENGTH_SHORT).show();
    pool.execute(new Runnable() {
      public void run() {
        String text = null;
        try {
          StringBuilder all = new StringBuilder(extract(title));
          String u = "https://ar.wikisource.org/w/api.php?action=query&list=allpages&apprefix="
              + java.net.URLEncoder.encode(title + "/", "UTF-8") + "&aplimit=40&format=json";
          org.json.JSONObject o = new org.json.JSONObject(new String(Http.get(u, 20000), "UTF-8"));
          org.json.JSONArray pages = o.getJSONObject("query").getJSONArray("allpages");
          for (int i = 0; i < pages.length(); i++) {
            all.append('\n').append(extract(pages.getJSONObject(i).getString("title")));
          }
          String cleaned = TextClean.clean(all.toString());
          if (cleaned.length() > 400 && !TextClean.looksBroken(cleaned)) text = cleaned;
        } catch (Exception ignored) { }
        final String body = text;
        ui.post(new Runnable() {
          public void run() {
            if (body == null) {
              Toast.makeText(MainActivity.this, Http.online(MainActivity.this)
                  ? "مش قادر أجيب الكتاب ده" : "مفيش نت — وصّل النت وجرّب تاني", Toast.LENGTH_LONG).show();
              return;
            }
            Catalogue.Book book = new Catalogue.Book();
            book.id = "imp" + System.currentTimeMillis();
            book.title = title;
            book.author = "ويكي مصدر";
            book.intro = "";
            java.util.List<String> parts = TextClean.sections(body, 1200);
            for (int i = 0; i < parts.size(); i++) {
              Catalogue.Section sec = new Catalogue.Section();
              sec.index = i;
              sec.text = parts.get(i);
              sec.imageQuery = TextClean.photoQuery(sec.text);
              sec.imageCredit = "ويكيميديا كومنز";
              book.sections.add(sec);
            }
            java.util.List<Catalogue.Book> imported = Catalogue.loadImported(MainActivity.this);
            imported.add(0, book);
            Catalogue.saveImported(MainActivity.this, imported);
            prefetch(book);
            Toast.makeText(MainActivity.this, "جاهز: " + title, Toast.LENGTH_SHORT).show();
            recreate();
          }
        });
      }
    });
  }

  private static String extract(String title) throws Exception {
    String u = "https://ar.wikisource.org/w/api.php?action=query&prop=extracts&explaintext=1&format=json&redirects=1&titles="
        + java.net.URLEncoder.encode(title, "UTF-8");
    org.json.JSONObject o = new org.json.JSONObject(new String(Http.get(u, 20000), "UTF-8"));
    org.json.JSONObject pages = o.getJSONObject("query").getJSONObject("pages");
    java.util.Iterator<String> it = pages.keys();
    if (!it.hasNext()) return "";
    return pages.getJSONObject(it.next()).optString("extract", "");
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req != PICK_PDF || res != RESULT_OK || data == null || data.getData() == null) return;
    final Uri uri = data.getData();
    android.widget.LinearLayout box = new android.widget.LinearLayout(this);
    box.setOrientation(android.widget.LinearLayout.VERTICAL);
    int pad = (int) (24 * getResources().getDisplayMetrics().density);
    box.setPadding(pad, pad, pad, pad);
    final TextView stepView = new TextView(this);
    stepView.setText("بفتح الملف…");
    stepView.setTextSize(15);
    final android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    bar.setProgress(0);
    android.widget.LinearLayout.LayoutParams blp = new android.widget.LinearLayout.LayoutParams(
        android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
    blp.topMargin = pad / 2;
    box.addView(stepView);
    box.addView(bar, blp);
    final TextView[] stages = new TextView[3];
    String[] names = {"النص", "الصور", "الصوت"};
    for (int i = 0; i < 3; i++) {
      stages[i] = new TextView(this);
      stages[i].setText("○  " + names[i]);
      stages[i].setTextSize(14);
      android.widget.LinearLayout.LayoutParams slp = new android.widget.LinearLayout.LayoutParams(
          android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
      slp.topMargin = pad / 3;
      box.addView(stages[i], slp);
    }
    Ui.dress(box);
    final java.util.concurrent.atomic.AtomicBoolean finished = new java.util.concurrent.atomic.AtomicBoolean(false);
    final java.util.concurrent.atomic.AtomicBoolean cancelled = new java.util.concurrent.atomic.AtomicBoolean(false);
    final android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
        .setTitle("بستورد الكتاب").setView(box).setCancelable(false)
        .setNegativeButton("إلغاء", new android.content.DialogInterface.OnClickListener() {
          public void onClick(android.content.DialogInterface d, int w) {
            cancelled.set(true);
            finished.set(true);
          }
        }).create();
    dlg.show();
    // A dialog with no way out is worse than an error: after eight minutes it
    // closes itself and says plainly that the file stopped.
    ui.postDelayed(new Runnable() { public void run() {
      if (finished.compareAndSet(false, true)) {
        dlg.dismiss();
        Toast.makeText(MainActivity.this, "الملف واقف — جرّب ملف تاني أو أصغر", Toast.LENGTH_LONG).show();
      }
    } }, 8 * 60 * 1000);
    final PdfImport.Progress progress = new PdfImport.Progress() {
      public void stage(final String label, final int percent) {
        ui.post(new Runnable() { public void run() {
          stepView.setText(label);
          bar.setProgress(Math.max(0, Math.min(100, percent)));
          // the three stages say what the bar is counting: text, then pictures, then voice
          if (percent >= 80) stages[0].setText("✓  النص"); else if (percent > 5) stages[0].setText("…  النص");
          if (percent >= 92) stages[1].setText("✓  الصور"); else if (percent >= 80) stages[1].setText("…  الصور");
          if (percent >= 100) stages[2].setText("✓  الصوت"); else if (percent >= 92) stages[2].setText("…  الصوت");
        } });
      }
    };
    pool.execute(new Runnable() {
      public void run() {
        String name = "كتاب جديد";
        try {
          android.database.Cursor c = getContentResolver().query(uri, null, null, null, null);
          if (c != null) {
            int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
            if (idx >= 0 && c.moveToFirst()) name = c.getString(idx);
            c.close();
          }
        } catch (Exception ignored) { }
        PdfImport.Result r;
        try {
          java.io.InputStream in = getContentResolver().openInputStream(uri);
          r = PdfImport.read(MainActivity.this, in, name.replace(".pdf", "").replace(".PDF", ""), progress);
          if (in != null) in.close();
        } catch (Exception e) { r = null; }
        if (r == null || r.sections.isEmpty()) {
          final String why = (r != null && r.error != null) ? r.error : "مش قادر أقرا الملف ده";
          ui.post(new Runnable() { public void run() {
            if (!finished.compareAndSet(false, true)) return;
            dlg.dismiss();
            Toast.makeText(MainActivity.this, why, Toast.LENGTH_LONG).show();
          } });
          return;
        }
        if (cancelled.get()) return;
        if (r.truncated) {
          ui.post(new Runnable() { public void run() {
            Toast.makeText(MainActivity.this, "الكتاب طويل، قريت أول ٣٠٠ صفحة", Toast.LENGTH_LONG).show();
          } });
        }
        final String bookTitle = r.title;
        Catalogue.Book book = new Catalogue.Book();
        book.id = "imp" + System.currentTimeMillis();
        book.title = bookTitle;
        book.author = "";
        book.intro = "";
        for (int i = 0; i < r.sections.size(); i++) {
          Catalogue.Section sec = new Catalogue.Section();
          sec.index = i;
          sec.text = r.sections.get(i);
          sec.imageQuery = TextClean.photoQuery(sec.text);
          sec.imageCredit = "ويكيميديا كومنز";
          book.sections.add(sec);
        }
        java.util.List<Catalogue.Book> imported = Catalogue.loadImported(MainActivity.this);
        imported.add(0, book);
        if (!Catalogue.saveImported(MainActivity.this, imported)) {
          ui.post(new Runnable() { public void run() {
            if (!finished.compareAndSet(false, true)) return;
            dlg.dismiss();
            Toast.makeText(MainActivity.this, "مفيش مساحة كفاية على الموبايل — فضّي شوية وجرّب تاني", Toast.LENGTH_LONG).show();
          } });
          return;
        }
        if (cancelled.get()) return;
        // pictures first, then the first voice, each one a real step on the bar
        int pics = Math.min(2, book.sections.size());
        for (int i = 0; i < pics; i++) {
          progress.stage("بجيب صور الجزء " + (i + 1), 82 + i * 4);
          final Catalogue.Section s = book.sections.get(i);
          File cache = new File(getFilesDir(), "images");
          File f = Http.cacheFile(cache, "sec-" + s.imageQuery.hashCode() + ".jpg");
          try {
            if (!Http.has(f)) {
              byte[] d = Commons.photoFor(s.imageQuery, 1200);
              if (d != null) Http.write(f, d);
            }
          } catch (Exception ignored) { }
        }
        progress.stage("بجهّز أول جزء صوت", 92);
        if (!book.sections.isEmpty()) {
          File audio = new File(getFilesDir(), "audio");
          try { Tts.speakAny(MainActivity.this, book.sections.get(0).text, Tts.VOICE_MALE, audio); } catch (Exception ignored) { }
        }
        progress.stage("جاهز", 100);
        ui.post(new Runnable() { public void run() {
          if (!finished.compareAndSet(false, true)) return;
          dlg.dismiss();
          Toast.makeText(MainActivity.this, "جاهز: " + bookTitle, Toast.LENGTH_SHORT).show();
          recreate();
        } });
      }
    });
  }

  /** First sections get their picture and their voice before playback starts. */
  private void prefetch(final Catalogue.Book book) {
    for (int i = 0; i < Math.min(3, book.sections.size()); i++) {
      final Catalogue.Section s = book.sections.get(i);
      pool.execute(new Runnable() {
        public void run() {
          File cache = new File(getFilesDir(), "images");
          File f = Http.cacheFile(cache, "sec-" + s.imageQuery.hashCode() + ".jpg");
          try {
            if (!Http.has(f)) {
              byte[] data = Commons.photoFor(s.imageQuery, 1200);
              if (data != null) Http.write(f, data);
            }
          } catch (Exception ignored) { }
        }
      });
    }
    if (!book.sections.isEmpty()) {
      final Catalogue.Section first = book.sections.get(0);
      pool.execute(new Runnable() {
        public void run() {
          File cache = new File(getFilesDir(), "audio");
          try {
            Tts.primary(MainActivity.this).speak(MainActivity.this, first.text, Tts.VOICE_MALE, cache);
          } catch (Exception e) {
            try { Tts.fallback().speak(MainActivity.this, first.text, Tts.VOICE_MALE, cache); } catch (Exception ignored) { }
          }
        }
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

  /** A picture for every cover, from Commons, cached; the row stays honest while it loads. */
  private void loadCover(final Catalogue.Book book, final ImageView view) {
    if (Covers.hasAsset(this, book.id)) return;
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
