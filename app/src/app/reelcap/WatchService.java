package app.reelcap;

import android.app.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.*;
import android.view.*;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.MediaMetadata;
import android.media.session.PlaybackState;
import java.util.List;

/** Runs all the time. Every 3 s (every 1 s while Instagram or YouTube is open): which app is on screen? If Instagram or YouTube is open, the phone is unlocked
 *  and a video is playing (media sound active), it is watching time. Shows the timer as a notification (asked to be promoted to the system pill on Android 16+) only then,
 *  and covers the app with the break screen when a break is due or the hour is used up.
 *  Uses Usage access + Display over other apps, not Accessibility (blocked by Advanced Protection). */
public class WatchService extends Service {
  static final String IG = "com.instagram.android", YT = "com.google.android.youtube", CH = "timer", CH_ON = "service";
  static final int NID = 7, NID_ON = 8;
  static final long TICK = 3000;
  // Reels/Shorts are always short; anything clearly longer is a long-form video, which the user doesn't want
  // counted. Needs the optional "Notification access" permission (MediaListener) to read the playing length.
  static final long LONG_FORM_MS = 200_000, LONG_FORM_YT_MS = 150_000;
  static final long LONG_HOLD_MS = 2_000;   // a long video stays "long" through a short gap in what the app reports
  final Gate gate = new Gate();
  boolean adPlaying;        // YouTube reports ads as playing but not seekable (seen on the user's phone, 2026-12-27)
  long nextTick = TICK, lastLong;
  String longApp, lastSeen = "";

  final Handler h = new Handler(Looper.getMainLooper());
  String fg;                // package on screen, from usage events
  long lastQuery, lastTick, lastSound, lastActive;
  boolean cleared;          // the user hid or swiped the timer away; stay quiet until they leave the app and come back
  View cover;               // the break / hour-limit screen while shown
  boolean coverIsBreak;
  final int[] solved = new int[2];   // questions answered in the current break and which sums are difficult, kept if its screen closes for a moment
  long coverShownAt;

  /** The system's on/off switch for the "ReelCap is on" notice. */
  static Intent hideNotice(Context c) {
    return new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.getPackageName()).putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, CH_ON);
  }
  static void start(Context c) {
    try { c.startForegroundService(new Intent(c, WatchService.class)); } catch (RuntimeException ignored) { }
  }

  @Override public void onCreate() {
    super.onCreate();
    NotificationChannel ch = new NotificationChannel(CH, "Watching timer", NotificationManager.IMPORTANCE_DEFAULT);
    ch.setSound(null, null);
    ch.enableVibration(false);
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(ch);
    // Android demands a notice for anything that keeps running. It is posted once and never again;
    // tapping it opens its own off switch, which hides it for good while the timer keeps running.
    PendingIntent hide = PendingIntent.getActivity(this, 2, hideNotice(this), PendingIntent.FLAG_IMMUTABLE);
    NotificationChannel on = new NotificationChannel(CH_ON, "ReelCap is on", NotificationManager.IMPORTANCE_MIN);
    on.setShowBadge(false);
    nm.createNotificationChannel(on);
    Notification first = new Notification.Builder(this, CH_ON).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("ReelCap is on").setContentText("Tap, then switch it off to hide this for good.")
        .setShowWhen(false).setContentIntent(hide).setGroup(CH_ON).build();
    if (Build.VERSION.SDK_INT >= 34) startForeground(NID_ON, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
    else startForeground(NID_ON, first);
    h.post(loop);
  }
  @Override public int onStartCommand(Intent i, int f, int id) {
    if (i != null && "cleared".equals(i.getAction())) {
      cleared = true;
      getSystemService(NotificationManager.class).cancel(NID);
    }
    return START_STICKY;
  }
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onDestroy() { h.removeCallbacks(loop); hideCover(); super.onDestroy(); }

  final Runnable loop = new Runnable() { public void run() {
    try { poll(); } catch (RuntimeException e) { android.util.Log.w("ReelCap", "poll", e); }   // never let one bad poll stop the timer
    h.postDelayed(this, nextTick);
  }};

  void poll() {
    Store s = Core.store(this);
    Store.Now n = Core.now(this);
    long now = SystemClock.elapsedRealtime(), dt = lastTick == 0 ? 0 : now - lastTick;
    lastTick = now;
    if (Core.usageOn(this)) readForeground();
    boolean screenOn = getSystemService(PowerManager.class).isInteractive()
        && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    boolean inApp = screenOn && (IG.equals(fg) || YT.equals(fg));
    // A video is "playing" if any media sound played in the last 6 s (bridges the gap while swiping to the next reel).
    // shortcut: can't tell WHICH app makes the sound without Accessibility, so Spotify in the background also counts.
    if (getSystemService(AudioManager.class).isMusicActive()) lastSound = now;
    boolean playing = lastSound != 0 && now - lastSound < 6000;
    adPlaying = false;
    if (inApp && longFormPlaying()) { lastLong = now; longApp = fg; }
    boolean longForm = lastLong != 0 && now - lastLong < LONG_HOLD_MS && fg != null && fg.equals(longApp);
    long count = Math.min(dt, Store.MAX_TICK);
    if (!inApp || !playing || longForm) gate.reset();
    // shortcut: a video ad on YouTube's home page that plays over 30 s still counts; it looks the same as a Short from here.
    else if (YT.equals(fg)) count = gate.pass(adPlaying, count);
    boolean sure = !YT.equals(fg) || gate.open();
    boolean watching = inApp && playing && !longForm && sure && cover == null && !s.blocked(n);
    if (watching) for (long left = count; left > 0; left -= Store.MAX_TICK) s.watch(n, Math.min(left, Store.MAX_TICK));
    long extra = cover == null && !s.blocked(n) ? gate.pending() : 0;   // shown at once, saved when it turns out not to be an ad
    boolean ticking = watching || extra > 0;
    // While watching, wake just after the counter's next whole second, so it never skips or lags.
    nextTick = ticking ? 1020 - (s.runMs(n) + extra) % 1000 : inApp ? 1000 : TICK;

    // Block only actual Reels/Shorts watching, not just being in the app: a long video (see longFormPlaying)
    // or a static story/post/profile page (nothing playing) never trips the limit, so it shouldn't be blocked by it.
    boolean block = block(inApp, s.blocked(n), cover != null, playing && !longForm && sure);
    if (!s.breakDue(n)) solved[0] = 0;   // break done, or away long enough: the next one starts from question 1
    if (block && (cover == null || coverIsBreak != s.breakDue(n))) showCover(s.breakDue(n));
    else if (!block && cover != null) hideCover();

    if (ticking || block && cover == null) lastActive = now;
    if (!inApp) cleared = false;
    NotificationManager nm = getSystemService(NotificationManager.class);
    boolean show = inApp && cover == null && !cleared && lastActive != 0 && now - lastActive < 10_000;
    if (show) nm.notify(NID, note(ticking, s, n, extra));
    else nm.cancel(NID);
  }

  /** Playing decides only when the cover appears. The cover itself pauses the video, so silence must not remove it. */
  static boolean block(boolean inApp, boolean limitReached, boolean covered, boolean watchingShorts) {
    return inApp && limitReached && (covered || watchingShorts);
  }

  /** Follow resume/pause events to know which app is in front. */
  void readForeground() {
    long end = System.currentTimeMillis(), begin = lastQuery == 0 ? end - 30 * Store.MIN : lastQuery - 15_000;   // a busy phone reports app switches several seconds late
    UsageEvents ev = getSystemService(UsageStatsManager.class).queryEvents(begin, end);
    UsageEvents.Event e = new UsageEvents.Event();
    while (ev.hasNextEvent()) {
      ev.getNextEvent(e);
      if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) fg = e.getPackageName();
      else if (e.getEventType() == UsageEvents.Event.ACTIVITY_PAUSED && e.getPackageName().equals(fg)) fg = null;
    }
    lastQuery = end;
  }

  /** For a video the app reports as playing. YouTube reports every normal video, even of 19 s, as playing and seekable;
   *  its Shorts report "nothing playing" and never get here (seen on the user's phone, 2026-12-30). */
  static boolean longVideo(boolean youtube, boolean seekable, long len) {
    return youtube ? seekable || len > LONG_FORM_YT_MS : len > LONG_FORM_MS;
  }

  /** True if a known long video (not a Reel/Short) is the one currently playing. Fails open (assumes a Reel)
   *  when the permission isn't granted or the app doesn't report a length. */
  boolean longFormPlaying() {
    if (!Core.mediaOn(this)) { seen("no notification access"); return false; }
    boolean isLong = false;
    StringBuilder log = new StringBuilder();
    try {
      List<MediaController> ms = getSystemService(MediaSessionManager.class)
          .getActiveSessions(new ComponentName(this, MediaListener.class));
      for (MediaController c : ms) {
        if (!c.getPackageName().equals(fg)) continue;
        PlaybackState st = c.getPlaybackState();
        MediaMetadata md = c.getMetadata();
        long len = md == null ? -1 : md.getLong(MediaMetadata.METADATA_KEY_DURATION);
        int state = st == null ? -1 : st.getState();
        log.append(fg).append(" state=").append(state).append(" len=").append(len / 1000).append("s actions=").append(st == null ? 0 : st.getActions()).append("; ");
        if ((state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) && st != null) {
          boolean yt = YT.equals(fg), seekable = (st.getActions() & PlaybackState.ACTION_SEEK_TO) != 0;
          if (longVideo(yt, seekable, len)) isLong = true;
          else if (!seekable) adPlaying = true;
        }
      }
    } catch (SecurityException e) { log.append("listener not bound"); }
    if (log.length() == 0) log.append(fg).append(" no session; ");
    for (AudioPlaybackConfiguration a : getSystemService(AudioManager.class).getActivePlaybackConfigurations())
      log.append("sound ").append(a.getAudioAttributes().getUsage()).append('/').append(a.getAudioAttributes().getContentType())
          .append(a.getAudioDeviceInfo() == null ? " nowhere; " : " out; ");
    seen(log.toString());
    return isLong;
  }
  /** Logs what the app reports about its video when that changes (lengths and states only, never titles): adb logcat -s ReelCap */
  void seen(String what) {
    if (!what.equals(lastSeen)) android.util.Log.i("ReelCap", what);
    lastSeen = what;
  }

  PendingIntent open() { return PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE); }

  /** The timer notification. While watching, asks Android 16+ to show it as a Live Update (the system pill). */
  Notification note(boolean watching, Store s, Store.Now n, long extra) {
    long run = s.runMs(n) + extra, hour = s.hourMs(n);
    String title = s.hourFull(n) ? "Hourly limit reached"
        : s.breakDue(n) ? "Break due"
        : run > 0 && !watching ? "Paused · " + Core.mmss(run) + " of " + s.breakMin() + ":00"
        : run > 0 ? Core.mmss(run) + " watched · break at " + s.breakMin() + ":00"
        : "Not watching";
    String text = hour / Store.MIN + " of " + s.capMin() + " min this hour" + (Core.usageOn(this) ? "" : " · needs Usage access");
    PendingIntent gone = PendingIntent.getService(this, 1, new Intent(this, WatchService.class).setAction("cleared"), PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b = new Notification.Builder(this, CH)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(title).setContentText(text)
        .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
        .setContentIntent(open()).setDeleteIntent(gone).setGroup(CH)   // own group, or Android bundles it with the other notice
        .addAction(new Notification.Action.Builder(null, "Hide", gone).build())
        .setProgress((int) (s.breakMin() * 60), (int) Math.min(run / 1000, s.breakMin() * 60L), false);
    if (Build.VERSION.SDK_INT >= 36) {
      Bundle x = new Bundle();
      x.putBoolean("android.requestPromotedOngoing", watching);   // Notification.EXTRA_REQUEST_PROMOTED_ONGOING (Live Update)
      b.addExtras(x);
      if (watching) b.setShortCriticalText(Core.mmss(run));
    }
    return b.build();
  }

  // ---------- the cover screen ----------
  void showCover(boolean isBreak) {
    hideCover();
    if (!Core.overlayOn(this)) return;   // can't cover without "Display over other apps"; the notification still says it's due
    Context c = new ContextThemeWrapper(this, android.R.style.Theme_Material_NoActionBar);
    View v = isBreak
        ? BreakScreen.breakView(c, solved, questions -> {
            Core.store(this).breakDone(Core.now(this), SystemClock.elapsedRealtime() - coverShownAt, questions);
            hideCover();
          }, this::goHome)
        : BreakScreen.hourView(c, Core.store(this).hourWaitMs(Core.now(this)), this::goHome);
    WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE);
    lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
    try {
      getSystemService(WindowManager.class).addView(v, lp);
      cover = v; coverIsBreak = isBreak; coverShownAt = SystemClock.elapsedRealtime();
    } catch (RuntimeException e) { cover = null; }
  }
  void hideCover() {
    if (cover == null) return;
    try { getSystemService(WindowManager.class).removeView(cover); } catch (RuntimeException ignored) { }
    cover = null;
  }
  void goHome() {
    hideCover();
    try { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
    catch (RuntimeException ignored) { }
  }

  /** Restarts the timer after a reboot or an app update. */
  public static class Boot extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { start(c); }
  }
}
