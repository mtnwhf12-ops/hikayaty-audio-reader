package com.moamen.hikayaty;

import android.content.Context;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;

/**
 * Google AI Studio (Gemini) TTS. Charon is the male voice, Kore the female.
 * Free tier is tight (3 requests a minute, 10 a day), so every clip is written
 * once and reused; the caller falls back to the Edge voice when this throws.
 */
public class GeminiTts extends Tts {
  private static final String ENDPOINT =
      "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash-tts:generateContent?key=";
  private final String key;

  public GeminiTts(Context ctx) {
    String k = "";
    try {
      InputStream in = ctx.getAssets().open("key.txt");
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      byte[] b = new byte[512]; int n;
      while ((n = in.read(b)) > 0) bos.write(b, 0, n);
      in.close();
      k = new String(bos.toByteArray(), "UTF-8").trim();
    } catch (Exception ignored) { }
    this.key = k;
  }

  @Override public String name() { return "gemini"; }

  @Override public File speak(Context ctx, String text, String voice, File cacheDir) throws Exception {
    if (key.length() < 10) throw new Exception("no key");
    File out = Http.cacheFile(cacheDir, "tts-" + voice + "-" + Integer.toHexString(text.hashCode()) + ".wav");
    if (Http.has(out)) return out;

    JSONObject body = new JSONObject();
    JSONArray contents = new JSONArray();
    JSONObject part = new JSONObject().put("text", text);
    JSONObject content = new JSONObject()
        .put("parts", new JSONArray().put(part))
        .put("role", "user");
    contents.put(content);
    body.put("contents", contents);
    JSONObject gen = new JSONObject().put("responseModalities", new JSONArray().put("AUDIO"));
    JSONObject voiceCfg = new JSONObject().put("prebuiltVoiceConfig", new JSONObject().put("voiceName", voice));
    gen.put("speechConfig", new JSONObject().put("voiceConfig", voiceCfg));
    body.put("generationConfig", gen);

    byte[] resp = Http.postJson(ENDPOINT + key, body.toString(), 60000);
    JSONObject json = new JSONObject(new String(resp, "UTF-8"));
    JSONObject inline = json.getJSONArray("candidates").getJSONObject(0)
        .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getJSONObject("inlineData");
    byte[] audio = Base64.decode(inline.getString("data"), Base64.DEFAULT);
    // The API already answers with a complete WAV file; wrapping it again as raw
    // PCM produces a file no player will open, which is why the button did nothing.
    boolean isWav = audio.length > 12 && audio[0] == 'R' && audio[1] == 'I' && audio[2] == 'F' && audio[3] == 'F';
    Wav.save(out, isWav ? audio : Wav.fromPcm(audio, 24000, 1));
    return out;
  }
}
