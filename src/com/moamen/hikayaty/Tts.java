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
      try { return engine.speak(ctx, text, voice, cacheDir); }
      catch (Exception e) { last = e; }
    }
    throw last == null ? new Exception("no voice") : last;
  }
}
