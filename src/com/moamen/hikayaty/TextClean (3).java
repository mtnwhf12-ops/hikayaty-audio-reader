package com.moamen.hikayaty;

/**
 * The text that reaches the reader and the voice must be the book's text.
 * PDF and EPUB extraction leaves escape sequences and page furniture behind:
 * literal backslash-n, carriage returns, repeated blank lines, page numbers,
 * and the reversed runs that some extractors produce for Arabic. Everything is
 * normalised here, once, before anything is stored or spoken.
 */
public class TextClean {

  public static String clean(String raw) {
    if (raw == null) return "";
    String s = raw;
    // literal escape sequences, not real characters
    s = s.replace("\\r\\n", "\n").replace("\\n", "\n").replace("\\r", "\n").replace("\\t", " ");
    s = s.replace("\\\"", "\"").replace("\\'", "'");
    // real line endings
    s = s.replace("\r\n", "\n").replace('\r', '\n');
    // unicode direction marks that make a line render backwards
    s = s.replace("\u202A", "").replace("\u202B", "").replace("\u202C", "")
         .replace("\u202D", "").replace("\u202E", "").replace("\u200E", "").replace("\u200F", "");
    // tatweel and repeated spaces
    s = s.replace("\u0640", "");
    s = s.replaceAll("[ \\t]{2,}", " ");
    // collapse runs of blank lines into one
    s = s.replaceAll("\\n{2,}", "\n");
    // trim each line
    StringBuilder out = new StringBuilder();
    for (String line : s.split("\n")) {
      String t = line.trim();
      if (t.isEmpty()) continue;
      out.append(t).append('\n');
    }
    return out.toString().trim();
  }

  /** A page of running text, with the line breaks kept but the noise gone. */
  public static String paragraph(String raw) {
    return clean(raw).replace('\n', ' ');
  }

  /** True when a line looks like the extractor's leftovers rather than the book. */
  public static boolean looksBroken(String s) {
    if (s == null) return true;
    if (s.contains("\\n") || s.contains("\\r")) return true;
    int arabic = 0, latin = 0;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c >= 0x0600 && c <= 0x06FF) arabic++;
      else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) latin++;
    }
    return arabic == 0 && latin > 0 && s.length() > 40;
  }

  /** A short photo search built from the section's own words, in Arabic. */
  public static String photoQuery(String text) {
    String t = clean(text);
    String[] words = t.split("\\s+");
    StringBuilder q = new StringBuilder();
    for (String w : words) {
      w = w.replaceAll("[^\\p{L} ]", "");
      if (w.length() < 3) continue;
      if (q.length() > 0) q.append(' ');
      q.append(w);
      if (q.length() > 34) break;
    }
    return q.length() == 0 ? "arabic manuscript" : q.toString();
  }

  /** Split a cleaned text into readable sections of at most maxChars, on sentence ends. */
  public static java.util.List<String> sections(String cleaned, int maxChars) {
    java.util.List<String> out = new java.util.ArrayList<>();
    String[] sentences = cleaned.split("(?<=[.!؟:؛])\\s+");
    StringBuilder cur = new StringBuilder();
    for (String s : sentences) {
      if (cur.length() > 0 && cur.length() + s.length() > maxChars) {
        out.add(cur.toString().trim());
        cur.setLength(0);
      }
      if (cur.length() > 0) cur.append(' ');
      cur.append(s);
    }
    if (cur.length() > 0) out.add(cur.toString().trim());
    return out;
  }
}
