package app.reelcap;

import android.app.Activity;
import android.os.Bundle;
import android.transition.*;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** One folded row per day, newest first: minutes watched; tap for each break with its time, the watching before it,
 *  how long the task took, and the summary written. */
public class HistoryActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = Screens.page(this, "History");
    Store s = Core.store(this);
    Map<String, Long> daily = s.daily();
    TreeMap<String, List<Store.Entry>> byDay = new TreeMap<>(Collections.reverseOrder());
    for (String d : daily.keySet()) byDay.put(d, new ArrayList<>());
    for (Store.Entry e : s.history()) byDay.computeIfAbsent(Store.day(e.wall), k -> new ArrayList<>()).add(0, e);   // newest first

    if (byDay.isEmpty()) {
      root.addView(Ui.text(this, "Nothing yet. Each break will show up here, day by day.", 15, Ui.BODY, Ui.MUTED),
          Ui.lp(-1, -2, dp(32)));
      return;
    }
    for (Map.Entry<String, List<Store.Entry>> d : byDay.entrySet()) {
      View day = day(root, name(d.getKey()), daily.getOrDefault(d.getKey(), 0L), d.getValue());
      int i = root.getChildCount();
      root.addView(day, Ui.lp(-1, -2, dp(i == 1 ? 28 : 12)));
      if (i < 12) Ui.enter(day, 25L * i);
    }
  }

  /** One day: a folded glass row. Tap to open its breaks, tap again to fold it. */
  View day(LinearLayout root, String name, long watched, List<Store.Entry> es) {
    long task = 0;
    for (Store.Entry e : es) task += e.taskMs;
    LinearLayout box = Ui.panel(this);
    LinearLayout head = new LinearLayout(this);
    head.setGravity(android.view.Gravity.CENTER_VERTICAL);
    LinearLayout txt = new LinearLayout(this);
    txt.setOrientation(LinearLayout.VERTICAL);
    txt.addView(Ui.text(this, name, 20, Ui.NUM, Ui.TEXT));
    txt.addView(Ui.text(this, watched / Store.MIN + " min watched · " + es.size() + (es.size() == 1 ? " break" : " breaks"), 14, Ui.BODY, Ui.MUTED));
    head.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
    TextView arrow = Ui.text(this, "›", 28, Ui.MED, Ui.MUTED);
    arrow.setPadding(dp(8), 0, dp(8), 0);
    head.addView(arrow);
    box.addView(head);

    LinearLayout more = new LinearLayout(this);
    more.setOrientation(LinearLayout.VERTICAL);
    more.setVisibility(View.GONE);
    box.addView(more);
    long taskMs = task;
    Ui.press(box);
    box.setOnClickListener(v -> {
      boolean open = more.getVisibility() != View.VISIBLE;
      if (more.getChildCount() == 0) fill(more, es, taskMs);   // built on first open, so History itself opens fast
      TransitionManager.beginDelayedTransition(root, new TransitionSet().addTransition(new ChangeBounds()).addTransition(new Fade())
          .setDuration(260).setInterpolator(new DecelerateInterpolator(2)));
      more.setVisibility(open ? View.VISIBLE : View.GONE);
      arrow.animate().rotation(open ? 90 : 0).setDuration(260).start();
    });
    return box;
  }

  void fill(LinearLayout more, List<Store.Entry> es, long task) {
    more.addView(Ui.text(this, es.isEmpty() ? "No breaks this day." : Core.mmss(task) + " spent on tasks", 14, Ui.BODY, Ui.MUTED), Ui.lp(-1, -2, dp(10)));
    for (Store.Entry e : es) {
      more.addView(Ui.line(this), Ui.lp(-1, Math.max(1, dp(0.7f)), dp(16)));
      LinearLayout top = new LinearLayout(this);
      top.setGravity(android.view.Gravity.CENTER_VERTICAL);
      top.addView(Ui.text(this, Core.clock(e.wall), 20, Ui.NUM, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
      top.addView(Ui.text(this, "task " + Core.mmss(e.taskMs), 13, Ui.MED, Ui.GREEN));
      more.addView(top, Ui.lp(-1, -2, dp(16)));
      more.addView(Ui.text(this, "After " + Math.round(e.watchedMs / (double) Store.MIN) + " min of watching · " + e.questions + " questions",
          13, Ui.BODY, Ui.MUTED), Ui.lp(-1, -2, dp(2)));
      if (!e.summary.isEmpty()) {   // older entries (before the summary box was removed) still show what they wrote
        TextView body = Ui.text(this, e.summary, 15, Ui.BODY, Ui.TEXT);
        body.setLineSpacing(0, 1.2f);
        more.addView(body, Ui.lp(-1, -2, dp(8)));
      }
    }
  }

  static String name(String ymd) {
    Calendar c = Calendar.getInstance();   // steps by calendar day, so a clock change can't shift the names
    for (String n : new String[]{"Today", "Yesterday", "Day before yesterday"}) {
      if (ymd.equals(Store.day(c.getTimeInMillis()))) return n;
      c.add(Calendar.DAY_OF_MONTH, -1);
    }
    return pretty(ymd);
  }
  static String pretty(String ymd) {
    try { return new SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd)); }
    catch (Exception e) { return ymd; }
  }
  int dp(float v) { return Ui.dp(this, v); }
}
