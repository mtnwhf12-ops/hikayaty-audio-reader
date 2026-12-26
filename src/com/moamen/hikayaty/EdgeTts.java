package com.moamen.hikayaty;

import android.content.Context;
import java.io.File;

/**
 * Egyptian Edge voices, used offline or once the day's Gemini requests are spent.
 * Kept behind the same interface so the reader cannot tell them apart.
 */
public class EdgeTts extends Tts {
  public static final String EG_MALE = "ar-EG-ShakirNeural";
  public static final String EG_FEMALE = "ar-EG-SalmaNeural";

  @Override public String name() { return "edge"; }

  @Override public File speak(Context ctx, String text, String voice, File cacheDir) throws Exception {
    String v = VOICE_MALE.equals(voice) ? EG_MALE : EG_FEMALE;
    File out = Http.cacheFile(cacheDir, "edge-" + v + "-" + Integer.toHexString(text.hashCode()) + ".mp3");
    if (Http.has(out)) return out;
    byte[] mp3 = EdgeClient.synthesize(text, v);
    Http.write(out, mp3);
    return out;
  }
}
