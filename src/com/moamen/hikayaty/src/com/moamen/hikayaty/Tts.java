package com.moamen.hikayaty;

import android.content.Context;
import java.io.File;

/**
 * One interface for every voice. The reader never knows which engine speaks.
 * Order: Gemini (Charon male / Kore female) first, Egyptian Edge voice as the
 * offline and out-of-quota fallback.
 */
public abstract class Tts {
  public static final String VOICE_MALE = "Charon";
  public static final String VOICE_FEMALE = "Kore";

  public abstract String name();
  /** Returns a local audio file for this text, generating it once and caching it. */
  public abstract File speak(Context ctx, String text, String voice, File cacheDir) throws Exception;

  public static Tts primary(Context ctx) { return new GeminiTts(ctx); }
  public static Tts fallback() { return new EdgeTts(); }
}
