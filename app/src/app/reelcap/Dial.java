package app.reelcap;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.*;

/** The gauge: 45 ticks on a 300° arc, one per minute allowed in an hour.
 *  Lit = minutes watched in the last 60, bright = still free, dark = above your hourly limit.
 *  Ticks sweep in on open, fill one by one as the count changes, and breathe red at the limit.
 *  When waiting, an inner arc shows the time left until you can watch again. */
final class Dial extends View {
  static final int N = Store.HARD_CAP_MIN;
  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG);
  float intro, shown, breathe;   // animated
  int used, limit, cap;
  long waitMs;
  final Glass glass;             // the lens in the middle
  ValueAnimator aIntro, aShown, aBreathe;

  Dial(Context c) {
    super(c);
    p.setStrokeCap(Paint.Cap.ROUND);
    t.setTextAlign(Paint.Align.CENTER);
    glass = Glass.on(this, 10_000, 0);
  }

  void set(int u, int l, int c, long wait) {
    boolean first = aShown == null;
    used = u; limit = l; cap = c; waitMs = wait;
    if (first || Math.round(shown) != u) {
      if (aShown != null) aShown.cancel();
      aShown = ValueAnimator.ofFloat(shown, u);
      aShown.setDuration(first ? 500 : 400);
      aShown.setStartDelay(first ? 60 : 0);
      aShown.setInterpolator(new DecelerateInterpolator(1.6f));
      aShown.addUpdateListener(a -> { shown = (Float) a.getAnimatedValue(); invalidate(); });
      aShown.start();
    }
    boolean full = u >= l;
    if (full && aBreathe == null) {
      aBreathe = ValueAnimator.ofFloat(0, 1);
      aBreathe.setDuration(1600); aBreathe.setRepeatMode(ValueAnimator.REVERSE); aBreathe.setRepeatCount(ValueAnimator.INFINITE);
      aBreathe.setInterpolator(new AccelerateDecelerateInterpolator());
      aBreathe.addUpdateListener(a -> { breathe = (Float) a.getAnimatedValue(); invalidate(); });
      aBreathe.start();
    } else if (!full && aBreathe != null) { aBreathe.cancel(); aBreathe = null; breathe = 0; }
    invalidate();
  }

  /** Sweep the ticks in. */
  void intro() {
    if (aIntro != null) aIntro.cancel();
    intro = 0;
    aIntro = ValueAnimator.ofFloat(0, 1);
    aIntro.setDuration(450);
    aIntro.setInterpolator(new DecelerateInterpolator(1.5f));
    aIntro.addUpdateListener(a -> { intro = (Float) a.getAnimatedValue(); invalidate(); });
    aIntro.start();
  }

  @Override protected void onMeasure(int w, int h) {
    int s = MeasureSpec.getSize(w);
    setMeasuredDimension(s, (int) (s * 0.92f));
  }

  @Override protected void onDraw(Canvas c) {
    float w = getWidth(), cx = w / 2, cy = getHeight() * 0.54f, R = w * 0.40f, len = w * 0.055f;
    int accent = Ui.accent(used, limit), gr = (int) (w * 0.295f);
    glass.setBounds((int) cx - gr, (int) cy - gr, (int) cx + gr, (int) cy + gr);
    glass.draw(c);
    p.setStrokeWidth(w * 0.016f);
    for (int i = 0; i < N; i++) {
      float appear = clamp(intro * 1.6f - i / (float) N * 0.6f);   // staggered sweep, left to right
      if (appear <= 0) continue;
      double ang = Math.toRadians(120 + 300.0 * i / (N - 1));
      float lit = clamp(shown - i);                                // fills one tick at a time
      int col;
      if (lit > 0) col = blend(0x33FFFFFF & Ui.TEXT, accent, lit);
      else if (i < limit) col = (Ui.TEXT & 0x00FFFFFF) | 0x8C000000;
      else if (i < cap) col = (Ui.TEXT & 0x00FFFFFF) | 0x2E000000;
      else col = (Ui.TEXT & 0x00FFFFFF) | 0x12000000;
      if (lit > 0 && used >= limit) col = blend(col, 0xFFFFFFFF, breathe * 0.25f);
      p.setColor(col);
      p.setAlpha((int) (Color.alpha(col) * appear));
      float r0 = R - len * (lit > 0 ? 1.25f : 1f) * appear, r1 = R;
      float co = (float) Math.cos(ang), si = (float) Math.sin(ang);
      c.drawLine(cx + co * r0, cy + si * r0, cx + co * r1, cy + si * r1, p);
    }

    // inner arc: time until the next reel
    if (waitMs > 0) {
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(w * 0.008f);
      float ri = R - len * 1.9f;
      RectF o = new RectF(cx - ri, cy - ri, cx + ri, cy + ri);
      p.setColor(Ui.LINE);
      c.drawArc(o, 120, 300, false, p);
      p.setColor(accent);
      p.setAlpha((int) (255 * clamp(intro)));
      c.drawArc(o, 120, 300f * Math.min(1, waitMs / (float) Store.HOUR), false, p);
      p.setStyle(Paint.Style.FILL);
    }

    // centre: count
    float a = clamp(intro * 1.5f - 0.3f);
    t.setTypeface(Ui.NUM);
    t.setTextSize(w * 0.25f);
    t.setColor(used >= limit ? accent : Ui.TEXT);
    t.setAlpha((int) (255 * a));
    c.drawText(String.valueOf(Math.round(shown)), cx, cy + w * 0.06f, t);
    t.setTypeface(Ui.MED);
    t.setTextSize(w * 0.037f);
    t.setColor(Ui.MUTED);
    t.setAlpha((int) (255 * a));
    t.setLetterSpacing(0.12f);
    c.drawText("OF " + limit + " MIN THIS HOUR", cx, cy + w * 0.15f, t);
    t.setLetterSpacing(0);
  }

  static float clamp(float x) { return Math.max(0, Math.min(1, x)); }
  static int blend(int a, int b, float f) {
    return Color.argb((int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * f), (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f),
        (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f), (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f));
  }
}
