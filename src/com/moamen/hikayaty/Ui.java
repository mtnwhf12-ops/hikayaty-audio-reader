package com.moamen.hikayaty;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.TextView;

/**
 * The look in one place: Amiri for anything that reads like a title, Cairo for
 * everything that reads like an interface. Every screen is dressed once, after
 * its layout is filled, so a new view cannot come out in the old style.
 */
public class Ui {
  private static Typeface display, body, reading;

  public static Typeface display(Context c) {
    if (display == null) display = Typeface.createFromAsset(c.getAssets(), "fonts/Amiri-Bold.ttf");
    return display;
  }

  public static Typeface reading(Context c) {
    if (reading == null) reading = Typeface.createFromAsset(c.getAssets(), "fonts/Amiri-Regular.ttf");
    return reading;
  }

  public static Typeface body(Context c) {
    if (body == null) body = Typeface.createFromAsset(c.getAssets(), "fonts/Cairo.ttf");
    return body;
  }

  /** Titles and book names take the display face; controls and small text take Cairo. */
  public static void dress(View root) {
    if (root == null) return;
    if (root instanceof TextView) {
      TextView t = (TextView) root;
      float sp = t.getTextSize() / t.getResources().getDisplayMetrics().scaledDensity;
      t.setTypeface(sp >= 15f ? display(t.getContext()) : body(t.getContext()));
      return;
    }
    if (root instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) root;
      for (int i = 0; i < g.getChildCount(); i++) dress(g.getChildAt(i));
    }
  }

  /**
   * Keeps a bottom bar above the system navigation, three buttons or gesture,
   * so no label is ever cut off by the edge of the screen.
   */
  public static void insetBottom(final View v, final int extraDp) {
    if (v == null) return;
    final int extra = (int) (extraDp * v.getResources().getDisplayMetrics().density);
    v.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
      public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
        view.setPadding(view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(),
            insets.getSystemWindowInsetBottom() + extra);
        return insets;
      }
    });
    v.requestApplyInsets();
  }
}
