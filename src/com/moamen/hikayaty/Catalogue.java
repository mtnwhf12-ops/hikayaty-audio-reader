package com.moamen.hikayaty;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class Catalogue {
  public static class Section {
    public int index; public String text; public String imageQuery; public String imageCredit;
  }
  public static class Book {
    public String id, title, author, intro; public List<Section> sections = new ArrayList<>();
  }

  /** Imported books live in the app's own storage, next to the bundled catalogue. */
  public static List<Book> load(Context ctx) {
    List<Book> out = loadImported(ctx);
    out.addAll(loadBundled(ctx));
    return out;
  }

  public static List<Book> loadImported(Context ctx) {
    List<Book> out = new ArrayList<>();
    java.io.File f = new java.io.File(ctx.getFilesDir(), "library.json");
    if (!f.exists()) return out;
    try {
      java.io.FileInputStream in = new java.io.FileInputStream(f);
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      byte[] buf = new byte[8192]; int n;
      while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
      in.close();
      JSONArray books = new JSONArray(new String(bos.toByteArray(), "UTF-8"));
      for (int i = 0; i < books.length(); i++) out.add(fromJson(books.getJSONObject(i)));
    } catch (Exception ignored) { }
    return out;
  }

  /** Removes one imported book; bundled books are never touched. */
  public static void removeImported(Context ctx, String id) {
    if (id == null) return;
    List<Book> keep = new ArrayList<>();
    for (Book b : loadImported(ctx)) {
      if (b.id == null || !b.id.equals(id)) keep.add(b);
    }
    saveImported(ctx, keep);
  }

  /** True only when the library really reached the disk, so the screen never says "ready" for a book that vanished. */
  public static boolean saveImported(Context ctx, List<Book> imported) {
    try {
      JSONArray arr = new JSONArray();
      for (Book b : imported) arr.put(toJson(b));
      java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(ctx.getFilesDir(), "library.json"));
      o.write(arr.toString().getBytes("UTF-8")); o.close();
      return true;
    } catch (Exception e) { return false; }
  }

  private static JSONObject toJson(Book b) throws Exception {
    JSONObject o = new JSONObject();
    o.put("id", b.id); o.put("title", b.title); o.put("author", b.author); o.put("intro", b.intro);
    JSONArray secs = new JSONArray();
    for (Section s : b.sections) {
      secs.put(new JSONObject().put("text", s.text).put("imageQuery", s.imageQuery).put("imageCredit", s.imageCredit));
    }
    o.put("sections", secs);
    return o;
  }

  private static Book fromJson(JSONObject o) throws Exception {
    Book b = new Book();
    b.id = o.getString("id"); b.title = o.getString("title");
    b.author = o.optString("author", ""); b.intro = o.optString("intro", "");
    JSONArray secs = o.getJSONArray("sections");
    for (int j = 0; j < secs.length(); j++) {
      JSONObject s = secs.getJSONObject(j);
      Section sec = new Section();
      sec.index = j; sec.text = s.getString("text");
      sec.imageQuery = s.optString("imageQuery", b.title);
      sec.imageCredit = s.optString("imageCredit", "");
      b.sections.add(sec);
    }
    reindex(b);
    return b;
  }

  /** The part size the importer uses today. */
  private static final int PART_CHARS = 900;

  /**
   * A book imported by an older build was split with a different part size, so its
   * stored count is stale. The stored text is the truth: split it again with the
   * current rule at load time, so the library and the player always show the same,
   * current number of parts and nobody has to import the book again.
   */
  private static void reindex(Book b) {
    if (b.sections.size() < 2) return;
    StringBuilder all = new StringBuilder();
    List<int[]> starts = new ArrayList<>();
    for (Section s : b.sections) {
      starts.add(new int[]{all.length(), s.index});
      if (all.length() > 0) all.append(' ');
      all.append(s.text == null ? "" : s.text);
    }
    List<String> parts = TextClean.sections(all.toString(), PART_CHARS);
    if (parts.size() == b.sections.size()) return;
    List<Section> rebuilt = new ArrayList<>();
    int from = 0;
    for (int i = 0; i < parts.size(); i++) {
      String text = parts.get(i);
      int at = all.indexOf(text, from);
      if (at < 0) at = from;
      from = at + text.length();
      Section old = b.sections.get(0);
      for (int k = 0; k < starts.size(); k++) {
        if (starts.get(k)[0] <= at) old = b.sections.get(k);
      }
      Section sec = new Section();
      sec.index = i; sec.text = text;
      sec.imageQuery = old.imageQuery; sec.imageCredit = old.imageCredit;
      rebuilt.add(sec);
    }
    b.sections = rebuilt;
  }

  private static List<Book> loadBundled(Context ctx) {
    List<Book> out = new ArrayList<>();
    try {
      InputStream in = ctx.getAssets().open("catalogue.json");
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      byte[] buf = new byte[8192]; int n;
      while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
      in.close();
      JSONObject root = new JSONObject(new String(bos.toByteArray(), "UTF-8"));
      JSONArray books = root.getJSONArray("books");
      for (int i = 0; i < books.length(); i++) {
        JSONObject b = books.getJSONObject(i);
        Book book = new Book();
        book.id = b.getString("id");
        book.title = b.getString("title");
        book.author = b.optString("author", "");
        book.intro = b.optString("intro", "");
        JSONArray secs = b.getJSONArray("sections");
        for (int j = 0; j < secs.length(); j++) {
          JSONObject s = secs.getJSONObject(j);
          Section sec = new Section();
          sec.index = j;
          sec.text = s.getString("text");
          sec.imageQuery = s.optString("imageQuery", book.title);
          sec.imageCredit = s.optString("imageCredit", "");
          book.sections.add(sec);
        }
        out.add(book);
      }
    } catch (Exception e) {
      // a broken catalogue must not crash the app: the home screen shows an honest message
    }
    return out;
  }
}
