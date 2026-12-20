package app.reelcap;

import android.app.Activity;
import android.view.View;
import android.widget.*;

/** Page scaffolding shared by the three screens. */
final class Screens {
  /** Dark scrolling page; returns the column to add views to. */
  static LinearLayout page(Activity a) {
    a.getWindow().setBackgroundDrawable(Glass.backdrop());
    LinearLayout root = new LinearLayout(a);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(Ui.dp(a, 24), Ui.dp(a, 18), Ui.dp(a, 24), Ui.dp(a, 40));
    ScrollView sv = new ScrollView(a);
    sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
    sv.setVerticalScrollBarEnabled(false);
    sv.addView(root);
    a.setContentView(sv);
    return root;
  }
  /** Page with a back arrow and a title. */
  static LinearLayout page(Activity a, String title) {
    LinearLayout root = page(a);
    LinearLayout top = new LinearLayout(a);
    top.setGravity(android.view.Gravity.CENTER_VERTICAL);
    TextView back = Ui.text(a, "←", 24, Ui.MED, Ui.TEXT);
    back.setGravity(android.view.Gravity.CENTER);
    back.setContentDescription("Back");
    Ui.glass(back, 100, 0);
    Ui.press(back);
    back.setOnClickListener(v -> a.finish());
    LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(Ui.dp(a, 48), Ui.dp(a, 48));
    bl.rightMargin = Ui.dp(a, 16);
    top.addView(back, bl);
    top.addView(Ui.text(a, title, 26, Ui.NUM, Ui.TEXT));
    root.addView(top);
    return root;
  }
  /** Fade a view in, or remove it from the layout. */
  static void show(View v, boolean yes) {
    if (yes && v.getVisibility() != View.VISIBLE) { v.setVisibility(View.VISIBLE); v.setAlpha(0); v.animate().alpha(1).setDuration(300).start(); }
    else if (!yes && v.getVisibility() == View.VISIBLE) v.setVisibility(View.GONE);
  }
}
