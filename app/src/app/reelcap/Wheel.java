package app.reelcap;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;
import java.util.function.Consumer;

/** Letters in a ring: slide a finger through them in order to spell a word; lifting the finger submits it. */
final class Wheel extends View {
  private final Consumer<String> drag, done;   // word so far while sliding; finished word on release
  private final List<Integer> path = new ArrayList<>();
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private String letters = "";
  private float fx, fy;

  Wheel(Context c, Consumer<String> drag, Consumer<String> done) {
    super(c);
    this.drag = drag; this.done = done;
    paint.setTypeface(Ui.NUM); paint.setTextAlign(Paint.Align.CENTER); paint.setStrokeCap(Paint.Cap.ROUND);
    Ui.glass(this, 500, 0);
  }
  void setLetters(String s) {
    letters = s; path.clear();
    setContentDescription("Letters: " + String.join(" ", s.split("")));
    invalidate();
  }

  /** Touching letter `hit`: a new letter joins the end, sliding back to the one before removes the last. True if changed. */
  static boolean step(List<Integer> path, int hit) {
    int n = path.size();
    if (hit < 0) return false;
    if (n > 1 && path.get(n - 2) == hit) { path.remove(n - 1); return true; }
    if (path.contains(hit)) return false;
    return path.add(hit);
  }
  private String word() {
    StringBuilder b = new StringBuilder();
    for (int i : path) b.append(letters.charAt(i));
    return b.toString();
  }

  private float ring() { return getWidth() * 0.35f; }
  private float x(int i) { return getWidth() / 2f + ring() * (float) Math.sin(2 * Math.PI * i / letters.length()); }
  private float y(int i) { return getHeight() / 2f - ring() * (float) Math.cos(2 * Math.PI * i / letters.length()); }
  /** Under half the ring radius, so a straight line between two letters never catches the one it passes. */
  private int hit(float px, float py) {
    for (int i = 0; i < letters.length(); i++) if (Math.hypot(px - x(i), py - y(i)) < ring() * 0.42f) return i;
    return -1;
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    fx = e.getX(); fy = e.getY();
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        path.clear();
        if (!step(path, hit(fx, fy))) return false;   // missed every letter: let the page scroll
        getParent().requestDisallowInterceptTouchEvent(true);
        drag.accept(word());
        break;
      case MotionEvent.ACTION_MOVE:
        boolean changed = false;
        for (int i = 0; i < e.getHistorySize(); i++) changed |= step(path, hit(e.getHistoricalX(i), e.getHistoricalY(i)));
        changed |= step(path, hit(fx, fy));
        if (changed) { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); drag.accept(word()); }
        break;
      case MotionEvent.ACTION_UP:
        String w = word();
        path.clear();
        done.accept(w);
        break;
      case MotionEvent.ACTION_CANCEL:
        path.clear();
        drag.accept("");
    }
    invalidate();
    return true;
  }

  @Override protected void onDraw(Canvas c) {
    float r = ring() * 0.36f;
    paint.setColor(Ui.GREEN); paint.setStrokeWidth(r * 0.28f);
    for (int i = 0; i < path.size(); i++) {
      boolean last = i == path.size() - 1;
      int a = path.get(i);
      c.drawLine(x(a), y(a), last ? fx : x(path.get(i + 1)), last ? fy : y(path.get(i + 1)), paint);
    }
    paint.setTextSize(r * 1.25f);
    for (int i = 0; i < letters.length(); i++) {
      boolean on = path.contains(i);
      paint.setColor(on ? Ui.GREEN : 0xFF2B2C28);
      c.drawCircle(x(i), y(i), r, paint);
      paint.setColor(on ? Ui.BG : Ui.TEXT);
      c.drawText(letters.substring(i, i + 1), x(i), y(i) - (paint.ascent() + paint.descent()) / 2, paint);
    }
  }
}
