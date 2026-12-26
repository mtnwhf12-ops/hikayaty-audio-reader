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
 * dropped rather than shown.
 */
public class PdfImport {
  public static class Result {
    public String title = "";
    public List<String> sections = new ArrayList<>();
    public int droppedPages = 0;
  }

  public static Result read(Context ctx, InputStream in, String fallbackTitle) {
    Result r = new Result();
    r.title = fallbackTitle;
    try {
      PDFBoxResourceLoader.init(ctx.getApplicationContext());
      PDDocument doc = PDDocument.load(in);
      PDFTextStripper stripper = new PDFTextStripper();
      StringBuilder all = new StringBuilder();
      int pages = doc.getNumberOfPages();
      for (int p = 1; p <= pages; p++) {
        stripper.setStartPage(p);
        stripper.setEndPage(p);
        String raw = stripper.getText(doc);
        String cleaned = TextClean.clean(raw);
        if (cleaned.isEmpty() || TextClean.looksBroken(cleaned)) { r.droppedPages++; continue; }
        all.append(cleaned).append('\n');
      }
      doc.close();
      r.sections = TextClean.sections(all.toString(), 900);
      if (r.sections.isEmpty()) r.sections.add("الكتاب فاضي أو النص مش مقروء");
    } catch (Exception e) {
      r.sections.add("مش قادر أقرا الملف ده");
    }
    return r;
  }
}
