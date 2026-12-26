package com.moamen.hikayaty;

import android.content.Context;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Text out of a PDF, cleaned before it is stored or spoken. The extraction is
 * the step that produced the literal «\n» sequences in the old build; here
 * every page goes through TextClean, and a page that still looks broken is
 * dropped rather than shown. A huge file is cut off rather than left spinning.
 */
public class PdfImport {
  /** How many pages are worth reading from a phone before the reader gives up. */
  private static final int MAX_PAGES = 300;

  public static class Result {
    public String title = "";
    public List<String> sections = new ArrayList<>();
    public int droppedPages = 0;
    public boolean truncated = false;
    /** Set when nothing could be read; the caller shows this instead of a fake section. */
    public String error = null;
  }

  /** Told about each real stage, so the screen can show a bar that means something. */
  public interface Progress { void stage(String label, int percent); }

  public static Result read(Context ctx, InputStream in, String fallbackTitle) {
    return read(ctx, in, fallbackTitle, null);
  }

  public static Result read(Context ctx, InputStream in, String fallbackTitle, Progress progress) {
    Result r = new Result();
    r.title = fallbackTitle;
    PDDocument doc = null;
    try {
      PDFBoxResourceLoader.init(ctx.getApplicationContext());
      doc = PDDocument.load(in);
      PDFTextStripper stripper = new PDFTextStripper();
      StringBuilder all = new StringBuilder();
      int pages = doc.getNumberOfPages();
      int last = Math.min(pages, MAX_PAGES);
      r.truncated = pages > MAX_PAGES;
      for (int p = 1; p <= last; p++) {
        stripper.setStartPage(p);
        stripper.setEndPage(p);
        String raw = stripper.getText(doc);
        String cleaned = TextClean.clean(raw);
        if (cleaned.isEmpty() || TextClean.looksBroken(cleaned)) { r.droppedPages++; continue; }
        all.append(cleaned).append('\n');
        if (progress != null && (p % 4 == 0 || p == last)) {
          progress.stage("بقرا الصفحة " + p + " من " + last, 5 + (int) (65.0 * p / Math.max(1, last)));
        }
      }
      if (progress != null) progress.stage("بنضّف النص ونقسمه أجزاء", 74);
      r.sections = TextClean.sections(all.toString(), 900);
      if (progress != null) progress.stage("جهّزت النص", 80);
      if (r.sections.isEmpty()) {
        r.error = "الملف ده صور مش نص، مش قادر أقرا منه";
      }
    } catch (Exception e) {
      r.sections = new ArrayList<>();
      r.error = "مش قادر أقرا الملف ده";
    } finally {
      if (doc != null) { try { doc.close(); } catch (Exception ignored) { } }
    }
    return r;
  }
}
