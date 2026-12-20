package app.reelcap;

import android.content.Context;
import android.animation.ValueAnimator;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;

/** ReelCap's look: liquid glass panels (see Glass) over soft glows on near-black, with green / amber / red for state. */
final class Ui {
  static final int BG = 0xFF0F0F0D, LINE = 0x24FFFFFF, TEXT = 0xFFEDEAE2, MUTED = 0xFFA9A69B,
      GREEN = 0xFF3DDC97, AMBER = 0xFFFFC145, RED = 0xFFFF5A5F;
  static final Typeface NUM = Typeface.create("sans-serif-condensed", Typeface.BOLD),
      MED = Typeface.create("sans-serif-medium", Typeface.NORMAL), BODY = Typeface.create("sans-serif", Typeface.NORMAL);

  static int accent(int used, int limit) {
    float r = limit == 0 ? 1 : used / (float) limit;
    return r >= 1 ? RED : r >= 0.7f ? AMBER : GREEN;
  }
  static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density); }

  static TextView text(Context c, String s, float sp, Typeface tf, int color) {
    TextView t = new TextView(c);
    t.setText(s); t.setTextSize(sp); t.setTypeface(tf); t.setTextColor(color);
    return t;
  }
  /** Small spaced capitals for section names. */
  static TextView label(Context c, String s) {
    TextView t = text(c, s.toUpperCase(), 11, MED, MUTED);
    t.setLetterSpacing(0.14f);
    return t;
  }
  static GradientDrawable shape(int fill, int strokeColor, float radius, int strokePx) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill); g.setCornerRadius(radius);
    if (strokePx > 0) g.setStroke(strokePx, strokeColor);
    return g;
  }
  /** Puts liquid glass behind a view. */
  static <T extends View> T glass(T v, float radiusDp, int tint) { v.setBackground(Glass.on(v, dp(v.getContext(), radiusDp), tint)); return v; }
  /** Vertical glass panel to put things in. */
  static LinearLayout panel(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(dp(c, 20), dp(c, 18), dp(c, 20), dp(c, 20));
    return glass(l, 26, 0);
  }
  /** Glass pill button: tinted solid with the colour, or clear. */
  static TextView pill(Context c, String s, int color, boolean filled) {
    TextView b = text(c, s, 15, MED, filled ? BG : color);
    b.setGravity(Gravity.CENTER);
    b.setPadding(dp(c, 22), dp(c, 15), dp(c, 22), dp(c, 15));
    glass(b, 100, filled ? (color & 0x00FFFFFF) | 0xE0000000 : 0);
    press(b);
    return b;
  }
  /** Light up under the finger and squash slightly while held, spring back on release. */
  static void press(View v) {
    v.setOnTouchListener((x, e) -> {
      boolean end = e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL;
      if (x.getBackground() instanceof Glass) {
        Glass g = (Glass) x.getBackground();
        if (!end) g.touch(e.getX(), e.getY(), 1);
        else {
          ValueAnimator a = ValueAnimator.ofFloat(g.touch(), 0).setDuration(350);
          a.addUpdateListener(u -> g.touch(g.tx(), g.ty(), (Float) u.getAnimatedValue()));
          a.start();
        }
      }
      if (e.getAction() == MotionEvent.ACTION_DOWN) x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
      else if (end)
        x.animate().scaleX(1).scaleY(1).setDuration(320).setInterpolator(new OvershootInterpolator(3)).start();
      return false;
    });
  }
  /** Rise and fade in, after a delay (for staggered entrances). */
  static void enter(View v, long delay) {
    v.setAlpha(0); v.setTranslationY(dp(v.getContext(), 12));
    v.animate().alpha(1).translationY(0).setStartDelay(delay).setDuration(260).setInterpolator(new DecelerateInterpolator(2.2f)).start();
  }
  /** Swap a number with a short slide in the direction it moved. */
  static void roll(TextView t, String to, boolean up) {
    if (to.contentEquals(t.getText())) return;
    float d = dp(t.getContext(), 10) * (up ? 1 : -1);
    t.animate().cancel();
    t.animate().alpha(0).translationY(-d).setDuration(110).withEndAction(() -> {
      t.setText(to); t.setTranslationY(d);
      t.animate().alpha(1).translationY(0).setDuration(260).setInterpolator(new OvershootInterpolator(2)).start();
    }).start();
  }
  static LinearLayout.LayoutParams lp(int w, int h, int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
    p.topMargin = top;
    return p;
  }
  /** Rounded card with a title, a note, and an action button on the right. */
  static LinearLayout card(Context c, String title, String body, String action, int color, View.OnClickListener l) {
    LinearLayout box = new LinearLayout(c);
    box.setGravity(Gravity.CENTER_VERTICAL);
    box.setPadding(dp(c, 18), dp(c, 16), dp(c, 14), dp(c, 16));
    glass(box, 24, 0);
    LinearLayout txt = new LinearLayout(c);
    txt.setOrientation(LinearLayout.VERTICAL);
    txt.addView(text(c, title, 15, MED, TEXT));
    txt.addView(text(c, body, 13, BODY, MUTED));
    box.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
    TextView b = pill(c, action, color, false);
    b.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
    b.setOnClickListener(l);
    box.addView(b);
    return box;
  }
  /** "Title / note   (−)  10  (+)". val[0] holds the value; onChange runs after each step. Shakes at the ends. */
  static LinearLayout stepper(Context c, String title, String sub, int[] val, int min, int max, Runnable onChange) {
    LinearLayout r = new LinearLayout(c);
    r.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout txt = new LinearLayout(c);
    txt.setOrientation(LinearLayout.VERTICAL);
    txt.addView(text(c, title, 16, MED, TEXT));
    txt.addView(text(c, sub, 13, BODY, MUTED));
    r.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
    TextView v = text(c, String.valueOf(val[0]), 26, NUM, TEXT);
    v.setGravity(Gravity.CENTER);
    for (int d : new int[]{-1, 1}) {
      TextView b = text(c, d < 0 ? "−" : "+", 20, MED, TEXT);
      b.setGravity(Gravity.CENTER);
      glass(b, 100, 0x14FFFFFF);
      press(b);
      b.setOnClickListener(x -> {
        int n = Math.max(min, Math.min(max, val[0] + d));
        if (n == val[0]) { shake(v); return; }
        val[0] = n; roll(v, String.valueOf(n), d > 0); onChange.run();
      });
      if (d > 0) r.addView(v, new LinearLayout.LayoutParams(dp(c, 54), -2));
      r.addView(b, new LinearLayout.LayoutParams(dp(c, 42), dp(c, 42)));
    }
    return r;
  }
  static void shake(View v) {
    v.animate().translationX(dp(v.getContext(), 6)).setDuration(50).withEndAction(() -> v.animate().translationX(-dp(v.getContext(), 6))
        .setDuration(70).withEndAction(() -> v.animate().translationX(0).setDuration(90).start()).start()).start();
  }
  static View line(Context c) {
    View v = new View(c);
    v.setBackgroundColor(LINE);
    v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)), dp(c, 28)));
    return v;
  }
}
