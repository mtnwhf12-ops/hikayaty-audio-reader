package com.moamen.hikayaty;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Real photographs from Wikimedia Commons. Search through the REST endpoint
 * (the action API throttles), then resolve the file title to a 1200px thumbnail.
 * Only photographs: jpeg/png, short side at least 1200.
 */
public class Commons {
  private static final String SEARCH =
      "https://commons.wikimedia.org/w/rest.php/v1/search/page?q=%s&limit=10&namespace=6";
  private static final String INFO =
      "https://commons.wikimedia.org/w/api.php?action=query&format=json&prop=imageinfo"
      + "&iiprop=url|size|mime|extmetadata&iiurlwidth=1600&titles=%s";

  public static byte[] photoFor(String query, int minShortSide) throws Exception {
    String q = java.net.URLEncoder.encode(query, "UTF-8");
    byte[] res = Http.get(String.format(SEARCH, q), 20000);
    JSONArray pages = new JSONObject(new String(res, "UTF-8")).optJSONArray("pages");
    if (pages == null) return null;
    StringBuilder titles = new StringBuilder();
    for (int i = 0; i < pages.length() && i < 6; i++) {
      String t = pages.getJSONObject(i).optString("title", "");
      if (!t.startsWith("File:")) continue;
      if (titles.length() > 0) titles.append("|");
      titles.append(t);
    }
    if (titles.length() == 0) return null;
    String info = String.format(INFO, java.net.URLEncoder.encode(titles.toString(), "UTF-8"));
    byte[] meta = Http.get(info, 20000);
    JSONObject root = new JSONObject(new String(meta, "UTF-8")).optJSONObject("query");
    if (root == null) return null;
    JSONObject p = root.optJSONObject("pages");
    if (p == null) return null;
    java.util.Iterator<String> it = p.keys();
    while (it.hasNext()) {
      JSONObject page = p.getJSONObject(it.next());
      JSONArray ii = page.optJSONArray("imageinfo");
      if (ii == null || ii.length() == 0) continue;
      JSONObject info0 = ii.getJSONObject(0);
      String mime = info0.optString("mime", "");
      int w = info0.optInt("width"), h = info0.optInt("height");
      String thumb = info0.optString("thumburl", "");
      if (!mime.equals("image/jpeg") && !mime.equals("image/png")) continue;
      if (Math.min(w, h) < minShortSide || thumb.isEmpty()) continue;
      return Http.get(thumb, 30000);
    }
    return null;
  }

  /** Up to `max` photographs for a query, in the order Commons ranks them. */
  public static java.util.List<byte[]> photosFor(String query, int minShortSide, int max) {
    java.util.List<byte[]> out = new java.util.ArrayList<byte[]>();
    try {
      String q = java.net.URLEncoder.encode(query, "UTF-8");
      byte[] res = Http.get(String.format(SEARCH, q), 20000);
      JSONArray pages = new JSONObject(new String(res, "UTF-8")).optJSONArray("pages");
      if (pages == null) return out;
      StringBuilder titles = new StringBuilder();
      for (int i = 0; i < pages.length() && i < 8; i++) {
        String t = pages.getJSONObject(i).optString("title", "");
        if (!t.startsWith("File:")) continue;
        if (titles.length() > 0) titles.append("|");
        titles.append(t);
      }
      if (titles.length() == 0) return out;
      String info = String.format(INFO, java.net.URLEncoder.encode(titles.toString(), "UTF-8"));
      byte[] meta = Http.get(info, 20000);
      JSONObject root = new JSONObject(new String(meta, "UTF-8")).optJSONObject("query");
      if (root == null) return out;
      JSONObject p = root.optJSONObject("pages");
      if (p == null) return out;
      java.util.Iterator<String> it = p.keys();
      while (it.hasNext() && out.size() < max) {
        JSONObject page = p.getJSONObject(it.next());
        JSONArray ii = page.optJSONArray("imageinfo");
        if (ii == null || ii.length() == 0) continue;
        JSONObject info0 = ii.getJSONObject(0);
        String mime = info0.optString("mime", "");
        int w = info0.optInt("width"), h = info0.optInt("height");
        String thumb = info0.optString("thumburl", "");
        if (!mime.equals("image/jpeg") && !mime.equals("image/png")) continue;
        if (Math.min(w, h) < minShortSide || thumb.isEmpty()) continue;
        byte[] d = Http.get(thumb, 30000);
        if (d != null && d.length > 2048) out.add(d);
      }
    } catch (Exception ignored) { }
    return out;
  }
}
