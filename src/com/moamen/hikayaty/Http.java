package com.moamen.hikayaty;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class Http {
  /** True when the phone has a network that can actually reach the internet. */
  public static boolean online(android.content.Context ctx) {
    try {
      android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
          ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
      android.net.NetworkInfo n = cm.getActiveNetworkInfo();
      return n != null && n.isConnected();
    } catch (Throwable t) { return true; }
  }

  public static final String UA = "HikayatyApp/1.0 (Arabic audiobook reader; +https://github.com/mtnwhf12-ops/hikayaty-audio-reader)";

  public static byte[] get(String url, int timeoutMs) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(timeoutMs);
    c.setReadTimeout(timeoutMs);
    c.setRequestProperty("User-Agent", UA);
    c.setRequestProperty("Accept", "*/*");
    int code = c.getResponseCode();
    if (code != 200) throw new Exception("HTTP " + code);
    InputStream in = c.getInputStream();
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    byte[] buf = new byte[16384]; int n;
    while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
    in.close(); c.disconnect();
    return bos.toByteArray();
  }


  public static byte[] postJson(String url, String json, int timeoutMs) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(timeoutMs);
    c.setReadTimeout(timeoutMs);
    c.setRequestMethod("POST");
    c.setDoOutput(true);
    c.setRequestProperty("User-Agent", UA);
    c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
    java.io.OutputStream o = c.getOutputStream();
    o.write(json.getBytes("UTF-8")); o.flush(); o.close();
    int code = c.getResponseCode();
    InputStream in = code == 200 ? c.getInputStream() : c.getErrorStream();
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    byte[] buf = new byte[16384]; int n;
    while (in != null && (n = in.read(buf)) > 0) bos.write(buf, 0, n);
    if (in != null) in.close(); c.disconnect();
    if (code != 200) throw new Exception("HTTP " + code + ": " + new String(bos.toByteArray(), "UTF-8"));
    return bos.toByteArray();
  }

  public static File cacheFile(File dir, String name) {
    if (!dir.exists()) dir.mkdirs();
    return new File(dir, name);
  }

  public static void write(File f, byte[] data) throws Exception {
    FileOutputStream out = new FileOutputStream(f);
    out.write(data); out.close();
  }

  public static boolean has(File f) { return f != null && f.exists() && f.length() > 1024; }
}
