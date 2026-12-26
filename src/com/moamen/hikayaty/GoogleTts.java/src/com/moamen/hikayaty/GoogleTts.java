package com.moamen.hikayaty;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * The free Google read-aloud endpoint: no key, no account, and an Arabic voice
 * that is good enough to keep reading when the Gemini day is used up.
 * The endpoint stops at about 200 characters, so long text is cut at word
 * boundaries, each piece is fetched, and the pieces are joined into one file.
 */
public class GoogleTts extends Tts {
  private static final String BASE =
      "https://translate.google.com/translate_tts?ie=UTF-8&tl=ar&client=tw-ob&ttsspeed=1&q=";

  @Override public String name() { return "google"; }

  @Override public File speak(Context ctx, String text, String voice, File cacheDir) throws Exception {
    File out = Http.cacheFile(cacheDir, "gt-" + Integer.toHexString((voice + text).hashCode()) + ".mp3");
    if (Http.has(out)) return out;
    List<String> pieces = chunks(text, 180);
    if (pieces.isEmpty()) throw new Exception("empty text");
    ByteArrayOutputStream all = new ByteArrayOutputStream();
    for (int i = 0; i < pieces.size(); i++) {
      byte[] part = Http.get(BASE + URLEncoder.encode(pieces.get(i), "UTF-8"), 20000);
      if (part == null || part.length < 1024) throw new Exception("no audio");
      all.write(part);
      if (i < pieces.size() - 1) Thread.sleep(150);
    }
    Http.write(out, all.toByteArray());
    return out;
  }

  /** Cut at spaces so no word is ever split between two requests. */
  static List<String> chunks(String text, int max) {
    List<String> out = new ArrayList<String>();
    String cur = "";
    for (String w : text.trim().split("\\s+")) {
      if (w.length() == 0) continue;
      if (cur.length() + w.length() + 1 > max) {
        if (cur.length() > 0) out.add(cur);
        cur = w;
      } else {
        cur = cur.length() == 0 ? w : cur + " " + w;
      }
    }
    if (cur.length() > 0) out.add(cur);
    return out;
  }
}
