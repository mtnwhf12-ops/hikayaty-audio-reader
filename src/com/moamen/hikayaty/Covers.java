package com.moamen.hikayaty;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * A book always shows a cover. The five catalogue books carry their own picture
 * inside the app, so the library looks finished before any network is touched;
 * anything else gets a designed card built from its title. A single letter is
 * never used as a cover.
 */
public class Covers {

  public static Bitmap forBook(Context ctx, String id, String title, int width) {
    Bitmap b = fromAssets(ctx, id, width);
    if (b != null) return b;
    File cache = new File(ctx.getFilesDir(), "covers");
    File f = Http.cacheFile(cache, "book-" + safe(id) + ".jpg");
    if (Http.has(f)) {
      Bitmap c = BitmapFactory.decodeFile(f.getAbsolutePath());
      if (c != null) return c;
    }
    return designed(title, width);
  }

  public static boolean hasAsset(Context ctx, String id) {
    if (id == null) return false;
    try { InputStream in = ctx.getAssets().open("covers/" + id + ".jpg"); in.close(); return true; }
    catch (Exception e) { return false; }
  }

  private static Bitmap fromAssets(Context ctx, String id, int width) {
    if (id == null) return null;
    try {
      InputStream in = ctx.getAssets().open("covers/" + id + ".jpg");
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      BitmapFactory.decodeStream(in, null, o);
      in.close();
      int scale = 1;
      while (o.outWidth / (scale * 2) >= width) scale *= 2;
      BitmapFactory.Options o2 = new BitmapFactory.Options();
      o2.inSampleSize = scale;
      in = ctx.getAssets().open("covers/" + id + ".jpg");
      Bitmap bm = BitmapFactory.decodeStream(in, null, o2);
      in.close();
      return bm;
    } catch (Exception e) { return null; }
  }

  private static String safe(String id) { return id == null ? "x" : id.replaceAll("[^a-zA-Z0-9_-]", "_"); }

  /** Two-tone card, soft light bands, the title wrapped and centred, a small wordmark. */
  public static Bitmap designed(String title, int width) {
    int w = Math.max(360, width);
    int h = w * 4 / 3;
    Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(bm);
    int[][] pairs = {
      {0xFF0F5F4F, 0xFF0A3A31}, {0xFF7A4B2A, 0xFF3E2413}, {0xFF2A4B7A, 0xFF152A47},
      {0xFF6B2A4B, 0xFF3A1528}, {0xFF4B6B2A, 0xFF263815}, {0xFF5A3A6B, 0xFF2B1A34}
    };
    int seed = Math.abs((title == null ? "حكايات" : title).hashCode());
    int[] p = pairs[seed % pairs.length];
    Paint bg = new Paint();
    bg.setShader(new LinearGradient(0, 0, w * 0.4f, h, p[0], p[1], Shader.TileMode.CLAMP));
    c.drawRect(0, 0, w, h, bg);

    // soft bands of light, like light falling across a shelf
    Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
    band.setColor(Color.argb(18, 255, 255, 255));
    for (int i = 0; i < 5; i++) {
      c.save();
      c.rotate(-28, w / 2f, h / 2f);
      c.drawRect(-w + i * w / 3f, -h, -w + i * w / 3f + w / 12f, h * 2, band);
      c.restore();
    }

    // a thin gold rule and the title
    Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
    rule.setColor(0xFFE8C87A);
    c.drawRect(w * 0.12f, h * 0.30f, w * 0.12f + w * 0.16f, h * 0.30f + Math.max(2f, w * 0.006f), rule);

    Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    tp.setColor(Color.WHITE);
    tp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
    tp.setTextAlign(Paint.Align.RIGHT);
    float size = w * 0.105f;
    tp.setTextSize(size);
    List<String> lines = wrap(title == null ? "" : title.trim(), tp, w * 0.76f);
    if (lines.isEmpty()) lines.add("حكايات");
    if (lines.size() > 4) lines = new ArrayList<String>(lines.subList(0, 4));
    float y = h * 0.44f;
    for (String line : lines) {
      c.drawText(line, w * 0.88f, y, tp);
      y += size * 1.35f;
    }

    Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG);
    wp.setColor(0xCCFFFFFF);
    wp.setTextSize(w * 0.05f);
    wp.setTextAlign(Paint.Align.RIGHT);
    wp.setTypeface(Typeface.create(Typeface.SERIF, Typeface.NORMAL));
    c.drawText("حكاياتي", w * 0.88f, h * 0.90f, wp);
    return bm;
  }

  private static List<String> wrap(String text, Paint p, float maxWidth) {
    List<String> out = new ArrayList<String>();
    if (text.length() == 0) return out;
    String cur = "";
    for (String word : text.split("\\s+")) {
      String next = cur.length() == 0 ? word : cur + " " + word;
      if (p.measureText(next) > maxWidth && cur.length() > 0) { out.add(cur); cur = word; }
      else cur = next;
    }
    if (cur.length() > 0) out.add(cur);
    return out;
  }
}
