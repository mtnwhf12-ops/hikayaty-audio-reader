package com.moamen.hikayaty;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.URI;
import java.util.UUID;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Minimal client for the free Edge read-aloud endpoint: one websocket, one
 * SSML message, one audio stream back. No key, no account.
 */
public class EdgeClient {
  private static final String HOST = "speech.platform.bing.com";
  private static final String PATH =
      "/consumer/speech/synthesize/readaloud/edge/v1?TrustedClientToken=6A5AA1D4EAFF4E9FB37E23D68491D6F4";

  public static byte[] synthesize(String text, String voice) throws Exception {
    SSLSocketFactory f = (SSLSocketFactory) SSLSocketFactory.getDefault();
    SSLSocket s = (SSLSocket) f.createSocket(HOST, 443);
    s.setSoTimeout(15000);
    s.startHandshake();
    String key = java.util.Base64.getEncoder().encodeToString(UUID.randomUUID().toString().getBytes("UTF-8"));
    String req = "GET " + PATH + " HTTP/1.1\r\n"
        + "Host: " + HOST + "\r\n"
        + "Upgrade: websocket\r\n"
        + "Connection: Upgrade\r\n"
        + "Sec-WebSocket-Key: " + key + "\r\n"
        + "Sec-WebSocket-Version: 13\r\n"
        + "Sec-MS-GEC: " + secMsGec() + "\r\n"
        + "Sec-MS-GEC-Version: 1-130.0.2849.68\r\n"
        + "User-Agent: " + Http.UA + "\r\n\r\n";
    OutputStream out = s.getOutputStream();
    out.write(req.getBytes("UTF-8")); out.flush();
    InputStream in = s.getInputStream();
    String status = readHeaders(in);
    if (status != null && status.contains(" 403")) { s.close(); throw new Exception("edge 403"); }

    String ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='ar-EG'>"
        + "<voice name='" + voice + "'><prosody rate='-5%'>" + escape(text) + "</prosody></voice></speak>";
    String cfg = "Content-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n"
        + "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"},\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}";
    writeTextFrame(out, cfg);
    writeTextFrame(out, "X-RequestId:" + UUID.randomUUID().toString().replace("-", "")
        + "\r\nContent-Type:application/ssml+xml\r\nX-Timestamp:" + System.currentTimeMillis() + "Z\r\nPath:ssml\r\n\r\n" + ssml);

    ByteArrayOutputStream audio = new ByteArrayOutputStream();
    byte[] header = new byte[2];
    while (true) {
      if (!readFully(in, header)) break;
      int b0 = header[0] & 0xff, b1 = header[1] & 0xff;
      boolean fin = (b0 & 0x80) != 0;
      int opcode = b0 & 0x0f;
      long len = b1 & 0x7f;
      if (len == 126) { byte[] e = new byte[2]; readFully(in, e); len = ((e[0] & 0xff) << 8) | (e[1] & 0xff); }
      else if (len == 127) { byte[] e = new byte[8]; readFully(in, e); len = 0; for (byte x : e) len = (len << 8) | (x & 0xff); }
      byte[] payload = new byte[(int) len];
      if (!readFully(in, payload)) break;
      if (opcode == 0x8) break;                    // close
      if (opcode == 0x2) {                          // binary: 2-byte header length then audio
        int hl = ((payload[0] & 0xff) << 8) | (payload[1] & 0xff);
        if (payload.length > hl + 2) audio.write(payload, hl + 2, payload.length - hl - 2);
      } else if (opcode == 0x1) {
        String msg = new String(payload, "UTF-8");
        if (msg.contains("Path:turn.end")) break;
      }
      if (fin && opcode == 0x1 && audio.size() > 0) { /* keep reading until turn.end */ }
    }
    s.close();
    if (audio.size() < 1024) throw new Exception("no audio");
    return audio.toByteArray();
  }

  /**
   * Microsoft's anti-abuse token: the clock in 100ns ticks since 1601, rounded
   * down to a 5 minute window, hashed together with the trusted client token.
   */
  private static String secMsGec() throws Exception {
    long ticks = (System.currentTimeMillis() / 1000L + 11644473600L) * 10000000L;
    ticks -= ticks % 3000000000L;
    String s = ticks + "6A5AA1D4EAFF4E9FB37E23D68491D6F4";
    byte[] h = java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
    StringBuilder sb = new StringBuilder();
    for (byte b : h) sb.append(String.format("%02X", b));
    return sb.toString();
  }

  private static void writeTextFrame(OutputStream out, String text) throws Exception {
    byte[] data = text.getBytes("UTF-8");
    ByteArrayOutputStream f = new ByteArrayOutputStream();
    f.write(0x81);
    int len = data.length;
    if (len < 126) f.write(0x80 | len);
    else if (len < 65536) { f.write(0x80 | 126); f.write((len >> 8) & 0xff); f.write(len & 0xff); }
    else { f.write(0x80 | 127); for (int i = 7; i >= 0; i--) f.write((int) (((long) len >> (8 * i)) & 0xff)); }
    byte[] mask = new byte[4];
    new java.util.Random().nextBytes(mask);
    f.write(mask, 0, 4);
    byte[] masked = new byte[len];
    for (int i = 0; i < len; i++) masked[i] = (byte) (data[i] ^ mask[i % 4]);
    f.write(masked, 0, len);
    out.write(f.toByteArray()); out.flush();
  }

  private static String readHeaders(InputStream in) throws Exception {
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    int prev = -1, c;
    while ((c = in.read()) >= 0) {
      bos.write(c);
      if (prev == '\n' && c == '\n') break;
      prev = c;
    }
    String all = new String(bos.toByteArray(), "UTF-8");
    int nl = all.indexOf("\r\n");
    return nl > 0 ? all.substring(0, nl) : all;
  }

  private static boolean readFully(InputStream in, byte[] buf) throws Exception {
    int off = 0;
    while (off < buf.length) {
      int n = in.read(buf, off, buf.length - off);
      if (n <= 0) return false;
      off += n;
    }
    return true;
  }

  private static String escape(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
