package app.reelcap;

import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.provider.Settings;
import java.io.File;
import java.text.DateFormat;
import java.util.Date;

/** Shared bits: the one Store, the current moment, permission checks. */
final class Core {
  private static Store store;

  static synchronized Store store(Context c) {
    if (store == null) {
      String hex = Secret.KEY;
      byte[] key = new byte[hex.length() / 2];
      for (int i = 0; i < key.length; i++) key[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
      store = new Store(new File(c.getApplicationContext().getFilesDir(), "state.txt"), key);
    }
    return store;
  }

  static Store.Now now(Context c) {
    return new Store.Now(System.currentTimeMillis(), SystemClock.elapsedRealtime(),
        Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, 0),
        Settings.Global.getInt(c.getContentResolver(), Settings.Global.AUTO_TIME, 1) == 1);
  }

  /** "Usage access": lets ReelCap see which app is on screen. */
  static boolean usageOn(Context c) {
    AppOpsManager ao = c.getSystemService(AppOpsManager.class);
    return ao.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
  }
  /** "Display over other apps": lets ReelCap put the break screen on top. */
  static boolean overlayOn(Context c) { return Settings.canDrawOverlays(c); }
  static boolean batteryOn(Context c) { return c.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName()); }
  /** "Notification access": lets ReelCap ask how long the current video is, to skip long-form ones. Optional. */
  static boolean mediaOn(Context c) {
    return c.getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(c, MediaListener.class));
  }

  static String clock(long wallMs) { return DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(wallMs)); }
  static String mmss(long ms) { long s = Math.max(0, ms) / 1000; return String.format("%d:%02d", s / 60, s % 60); }
}
