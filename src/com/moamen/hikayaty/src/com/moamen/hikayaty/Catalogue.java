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

  public static List<Book> load(Context ctx) {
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
