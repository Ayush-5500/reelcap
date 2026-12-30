package app.reelcap;

import android.app.*;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.*;

/** Break timing and permissions. Stricter changes save at once; looser ones need the laptop code. */
public class SettingsActivity extends Activity {
  LinearLayout root, box;   // box = the glass panel being filled
  final int[] brk = new int[1], reset = new int[1], cap = new int[1];
  View save;
  TextView usage, overlay, battery, live, media;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    root = Screens.page(this, "Settings");
    Store s = Core.store(this);
    brk[0] = s.breakMin(); reset[0] = s.resetMin(); cap[0] = s.capMin();

    panel("Breaks", 28);
    Runnable changed = () -> Screens.show(save, brk[0] != s.breakMin() || reset[0] != s.resetMin() || cap[0] != s.capMin());
    add(Ui.stepper(this, "Break after", "Minutes of continuous watching", brk, 1, 60, changed), dp(18));
    add(Ui.stepper(this, "Fresh start after", "Minutes away that reset the timer", reset, 1, 60, changed), dp(22));
    add(Ui.stepper(this, "Hourly limit", "Minutes per hour · max " + Store.HARD_CAP_MIN, cap, 5, Store.HARD_CAP_MIN, changed), dp(22));
    TextView sv = Ui.pill(this, "Save", Ui.TEXT, true);
    sv.setOnClickListener(v -> save());
    save = sv;
    add(save, dp(20));
    save.setVisibility(View.GONE);
    add(Ui.text(this, "Stricter changes save straight away. Looser ones (a longer run, a shorter reset, more per hour) need the code from your laptop.",
        13, Ui.BODY, Ui.MUTED), dp(14));

    panel("Permissions", 16);
    usage = perm("Usage access", "Sees which app is open", v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
    overlay = perm("Display over other apps", "Shows the break screen",
        v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
    perm("Notifications", "The timer", v -> startActivity(
        new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
    perm("Hide “ReelCap is on”", "Switch that notice off; the timer still works", v -> startActivity(WatchService.hideNotice(this)));
    if (Build.VERSION.SDK_INT >= 36) live = perm("Live updates", "Lets the timer sit in the top pill", v -> startActivity(
        new Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
    battery = perm("Background running", "Keeps counting with the screen locked",
        v -> startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))));
    media = perm("Skip long videos", "Normal YouTube videos, Instagram over 3:20", v -> startActivity(
        new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    TextView ver = Ui.text(this, "ReelCap version " + version(), 14, Ui.BODY, Ui.MUTED);
    ver.setGravity(android.view.Gravity.CENTER);
    root.addView(ver, Ui.lp(-1, -2, dp(24)));
    for (int i = 0; i < root.getChildCount(); i++) Ui.enter(root.getChildAt(i), 25L * i);
  }

  @Override protected void onResume() {
    super.onResume();
    status(usage, Core.usageOn(this));
    status(overlay, Core.overlayOn(this));
    status(battery, Core.batteryOn(this));
    if (live != null) status(live, getSystemService(android.app.NotificationManager.class).canPostPromotedNotifications());
    status(media, Core.mediaOn(this));
  }
  void status(TextView t, boolean on) { t.setText(on ? "On" : "Turn on"); t.setTextColor(on ? Ui.GREEN : Ui.RED); }

  /** A permission row; returns its status label. */
  TextView perm(String title, String sub, View.OnClickListener l) {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(android.view.Gravity.CENTER_VERTICAL);
    r.setPadding(0, dp(10), 0, dp(10));
    LinearLayout txt = new LinearLayout(this);
    txt.setOrientation(LinearLayout.VERTICAL);
    txt.addView(Ui.text(this, title, 16, Ui.MED, Ui.TEXT));
    txt.addView(Ui.text(this, sub, 13, Ui.BODY, Ui.MUTED));
    r.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
    TextView st = Ui.text(this, "Open", 14, Ui.MED, Ui.MUTED);
    r.addView(st);
    r.setOnClickListener(l);
    Ui.press(r);
    add(r, dp(4));
    return st;
  }

  void save() {
    Store s = Core.store(this);
    Runnable apply = () -> {
      s.setSettings(Core.now(this), brk[0], reset[0], cap[0]);
      Screens.show(save, false);
      Toast.makeText(this, "Saved.", Toast.LENGTH_SHORT).show();
    };
    if (s.isLoosen(brk[0], reset[0], cap[0])) askCode(apply); else apply.run();
  }

  /** Shows the phone's code, takes the laptop's answer. */
  void askCode(Runnable onOk) {
    Store s = Core.store(this);
    Store.Now n = Core.now(this);
    String ch = s.pendingChallenge(n, Store.RAISE);
    if (ch == null) ch = s.newChallenge(n, Store.RAISE);
    LinearLayout ask = new LinearLayout(this);
    ask.setOrientation(LinearLayout.VERTICAL);
    ask.setPadding(dp(24), dp(8), dp(24), 0);
    ask.addView(Ui.text(this, "On your laptop, open ReelCap Unlock and type", 14, Ui.BODY, Ui.MUTED));
    TextView code = Ui.text(this, ch.substring(0, 3) + " " + ch.substring(3), 40, Ui.NUM, Ui.TEXT);
    code.setLetterSpacing(0.08f);
    ask.addView(code);
    EditText in = new EditText(this);
    in.setInputType(InputType.TYPE_CLASS_NUMBER);
    in.setHint("8-digit answer");
    in.setTextColor(Ui.TEXT); in.setHintTextColor(Ui.MUTED);
    ask.addView(in);
    ask.addView(Ui.text(this, "Works once, for 15 minutes.", 12, Ui.BODY, Ui.MUTED));
    AlertDialog dlg = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
        .setTitle("Loosen limits").setView(ask)
        .setPositiveButton("Unlock", (d, w) -> {
          if (s.checkCode(Core.now(this), Store.RAISE, in.getText().toString())) onOk.run();
          else Toast.makeText(this, "Wrong or expired code.", Toast.LENGTH_LONG).show();
        })
        .setNegativeButton("Cancel", null).create();
    View deco = dlg.getWindow().getDecorView();
    dlg.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(Glass.on(deco, dp(28), 0), dp(16)));
    dlg.show();
  }

  String version() {
    try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
    catch (android.content.pm.PackageManager.NameNotFoundException e) { return "?"; }
  }

  void panel(String name, int top) {
    box = Ui.panel(this);
    root.addView(box, Ui.lp(-1, -2, dp(top)));
    box.addView(Ui.label(this, name));
  }
  void add(View v, int top) { box.addView(v, Ui.lp(-1, -2, top)); }
  int dp(float v) { return Ui.dp(this, v); }
}
