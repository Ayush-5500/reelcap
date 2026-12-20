package app.reelcap;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

/** Home: minutes this hour (gauge), the continuous-watching run, what still needs a permission, History, Settings. */
public class MainActivity extends Activity {
  final Handler h = new Handler(Looper.getMainLooper());
  LinearLayout root;
  Dial dial;
  TextView chip, next, run;
  View runBar, warnUsage, warnOverlay, warnBattery;
  boolean first = true;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    root = Screens.page(this);

    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    top.addView(Ui.text(this, "reelcap", 20, Ui.NUM, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
    chip = Ui.text(this, "", 12, Ui.MED, Ui.GREEN);
    chip.setPadding(dp(12), dp(6), dp(12), dp(6));
    top.addView(chip);
    add(top, 0);

    dial = new Dial(this);
    add(dial, dp(6));
    next = Ui.text(this, "", 15, Ui.BODY, Ui.MUTED);
    next.setGravity(Gravity.CENTER);
    add(next, -dp(6));

    // continuous run card
    LinearLayout card = Ui.panel(this);
    card.addView(Ui.label(this, "Continuous watching"));
    run = Ui.text(this, "", 34, Ui.NUM, Ui.TEXT);
    card.addView(run, Ui.lp(-1, -2, dp(4)));
    FrameLayout track = new FrameLayout(this);
    track.setBackground(Ui.shape(Ui.LINE, 0, dp(2), 0));
    runBar = new View(this);
    runBar.setBackground(Ui.shape(Ui.GREEN, 0, dp(2), 0));
    runBar.setPivotX(0);
    runBar.setScaleX(0);
    track.addView(runBar, new FrameLayout.LayoutParams(-1, -1));
    card.addView(track, Ui.lp(-1, dp(4), dp(10)));
    add(card, dp(22));

    warnUsage = card("Usage access is off", "Needed to see when Instagram or YouTube is open.", "Allow", Ui.RED,
        v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
    warnOverlay = card("Display over other apps is off", "Needed to show the break screen.", "Allow", Ui.RED,
        v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
    warnBattery = card("Background running", "Keeps the timer going when the screen locks.", "Allow", Ui.AMBER,
        v -> startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))));

    LinearLayout row = new LinearLayout(this);
    TextView hist = Ui.pill(this, "History", Ui.TEXT, false), set = Ui.pill(this, "Settings", Ui.TEXT, false);
    hist.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
    set.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -2, 1), l2 = new LinearLayout.LayoutParams(0, -2, 1);
    l2.leftMargin = dp(12);
    row.addView(hist, l1);
    row.addView(set, l2);
    add(row, dp(24));

    for (int i = 0; i < root.getChildCount(); i++) Ui.enter(root.getChildAt(i), 25L * i);
  }

  @Override protected void onResume() {
    super.onResume();
    WatchService.start(this);
    if (!first) dial.intro();
    tick.run();
  }
  @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); }
  final Runnable tick = new Runnable() { public void run() { refresh(); h.postDelayed(this, 1000); } };

  void refresh() {
    Store s = Core.store(this);
    Store.Now n = Core.now(this);
    int used = (int) (s.hourMs(n) / Store.MIN), cap = s.capMin();
    long wait = s.hourFull(n) ? s.hourWaitMs(n) : 0;
    if (first) { dial.intro(); first = false; }
    dial.set(used, cap, Store.HARD_CAP_MIN, wait);
    next.setText(wait > 0 ? "Hourly limit reached · back at " + Core.clock(System.currentTimeMillis() + wait) : (cap - used) + " min left this hour");
    next.setTextColor(wait > 0 ? Ui.RED : Ui.MUTED);

    long r = s.runMs(n), lim = s.breakMin() * Store.MIN;
    run.setText(s.breakDue(n) ? "Break due" : Core.mmss(r) + "  /  " + s.breakMin() + ":00");
    run.setTextColor(s.breakDue(n) ? Ui.AMBER : Ui.TEXT);
    runBar.animate().scaleX(Math.min(1f, r / (float) lim)).setDuration(400).start();

    boolean u = Core.usageOn(this), o = Core.overlayOn(this);
    chip.setText(u && o ? "●  Active" : "●  Needs setup");
    chip.setTextColor(u && o ? Ui.GREEN : Ui.RED);
    chip.setBackground(Ui.shape(((u && o ? Ui.GREEN : Ui.RED) & 0x00FFFFFF) | 0x1F000000, 0, dp(100), 0));
    Screens.show(warnUsage, !u);
    Screens.show(warnOverlay, !o);
    Screens.show(warnBattery, !Core.batteryOn(this));
  }

  View card(String title, String body, String action, int color, View.OnClickListener l) {
    View v = Ui.card(this, title, body, action, color, l);
    add(v, dp(14));
    v.setVisibility(View.GONE);
    return v;
  }
  void add(View v, int top) { root.addView(v, Ui.lp(-1, -2, top)); }
  int dp(float v) { return Ui.dp(this, v); }
}
