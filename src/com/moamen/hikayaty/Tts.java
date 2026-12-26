package com.moamen.hikayaty;

import android.content.Context;
import java.io.File;

/**
 * One interface for every voice. The reader never knows which engine speaks.
 * The order is deliberate: the best voice first, then the free Google voice
 * that needs no key and no quota, then the Edge voice as a last try.
 */
public abstract class Tts {
  public static final String VOICE_MALE = "Charon";
  public static final String VOICE_FEMALE = "Kore";

  public abstract String name();
  /** Returns a local audio file for this text, generating it once and caching it. */
  public abstract File speak(Context ctx, String text, String voice, File cacheDir) throws Exception;

  public static Tts primary(Context ctx) { return new GeminiTts(ctx); }
  public static Tts fallback() { return new GoogleTts(); }

  /** First engine that answers wins; the app never goes silent while one still can. */
  public static File speakAny(Context ctx, String text, String voice, File cacheDir) throws Exception {
    Exception last = null;
    Tts[] engines = {new GeminiTts(ctx), new GoogleTts(), new EdgeTts()};
    for (Tts engine : engines) {
      try {
        File f = engine.speak(ctx, text, voice, cacheDir);
        // One line per clip that names the engine that actually produced the audio,
        // so a run's log answers "which voice spoke" without guessing.
        android.util.Log.i("hikayaty", "tts engine=" + engine.name() + " voice=" + voice
            + " chars=" + text.length() + " bytes=" + f.length() + " file=" + f.getName());
        return f;
      } catch (Exception e) {
        android.util.Log.w("hikayaty", "tts engine=" + engine.name() + " failed chars=" + text.length()
            + " reason=" + e.getMessage());
        last = e;
      }
    }
    throw last == null ? new Exception("no voice") : last;
  }
}
