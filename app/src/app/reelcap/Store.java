package app.reelcap;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** All rules and saved state. Plain Java (no Android) so it can be tested on the laptop.
 *  Time model: after `breakMin` minutes of continuous watching a break (summary + maths) is due.
 *  Being away for `resetMin` minutes starts a fresh run. Never more than `capMin` (max 45) minutes in any 60. */
public final class Store {
  public static final int HARD_CAP_MIN = 45;
  public static final long SEC = 1000, MIN = 60_000L, HOUR = 3_600_000L, DAY = 24 * HOUR;
  static final long CHALLENGE_LIFE = 15 * MIN, MAX_TICK = 15 * SEC;
  public static final char RAISE = '2';

  /** A moment. Within one boot, ages use elapsed time (changing the clock can't fake it). Across reboots, the wall
   *  clock if it is set automatically; if not, only the time since this boot (never shorter than the real age). */
  public static final class Now {
    public final long wall, elapsed; public final int boot; final boolean autoTime;
    public Now(long wall, long elapsed, int boot) { this(wall, elapsed, boot, true); }
    public Now(long wall, long elapsed, int boot, boolean autoTime) { this.wall = wall; this.elapsed = elapsed; this.boot = boot; this.autoTime = autoTime; }
    long age(Now t) { return t.boot == boot ? elapsed - t.elapsed : autoTime ? wall - t.wall : elapsed; }
  }
  /** One finished break, for the History screen. */
  public static final class Entry {
    public final long wall, watchedMs, taskMs; public final int questions; public final String summary;
    Entry(long wall, long watchedMs, long taskMs, int questions, String summary) {
      this.wall = wall; this.watchedMs = watchedMs; this.taskMs = taskMs; this.questions = questions; this.summary = summary;
    }
  }

  private final File file, histFile;
  private final byte[] key;
  int breakMin = 10, resetMin = 5, capMin = HARD_CAP_MIN;
  long runMs;                    // continuous watching since the last break or reset
  boolean due;                   // a break is due
  Now lastWatch;                 // last moment seen watching
  final ArrayList<Now> chunkAt = new ArrayList<>();       // start of each stretch of watching (for the rolling hour)
  final ArrayList<Long> chunkMs = new ArrayList<>();      // its length
  final TreeMap<String, Long> daily = new TreeMap<>();    // yyyy-MM-dd -> ms watched
  final ArrayList<Entry> history = new ArrayList<>();
  String challenge; Now challengeAt; int wrongTries;
  final ArrayList<String> words = new ArrayList<>();      // puzzle words still to come, shuffled; refilled when all are used
  final ArrayList<String> recent = new ArrayList<>();     // the last words shown, newest last
  long lastSave;

  public Store(File file, byte[] key) {
    this.file = file; this.key = key;
    this.histFile = new File(file.getParentFile(), "history.txt");
    load();
  }

  // ---------- watching ----------
  /** Called every few seconds while Instagram or YouTube is on screen. dt = time since the last call. */
  public synchronized void watch(Now n, long dt) {
    dt = Math.max(0, Math.min(dt, MAX_TICK));
    if (lastWatch != null && n.age(lastWatch) >= resetMin * MIN) { runMs = 0; due = false; }   // came back after a real break
    boolean joins = lastWatch != null && !chunkAt.isEmpty() && n.age(lastWatch) <= MAX_TICK + SEC;
    if (joins) chunkMs.set(chunkMs.size() - 1, chunkMs.get(chunkMs.size() - 1) + dt);
    else { chunkAt.add(new Now(n.wall - dt, n.elapsed - dt, n.boot, n.autoTime)); chunkMs.add(dt); }   // the dt just watched ended now
    runMs += dt;
    daily.merge(day(n.wall), dt, Long::sum);
    lastWatch = n;
    if (runMs >= breakMin * MIN) due = true;
    prune(n);
    // shortcut: saves at most every 30 s while watching, so a crash can lose up to 30 s of watch time; fine for this
    if (due || n.wall - lastSave > 30 * SEC || n.wall < lastSave) save(n);
  }
  /** Continuous watching right now (0 if away long enough to reset). */
  public synchronized long runMs(Now n) { return lastWatch == null || n.age(lastWatch) >= resetMin * MIN ? 0 : runMs; }
  public synchronized boolean breakDue(Now n) { return due && runMs(n) > 0; }
  /** Watched in the last 60 minutes. */
  public synchronized long hourMs(Now n) { return usedWithin(n, HOUR); }
  public synchronized boolean hourFull(Now n) { return hourMs(n) >= capMin * MIN; }
  public synchronized boolean blocked(Now n) { return breakDue(n) || hourFull(n); }

  /** ms watched whose age is under `window`. A stretch's start has age a; it covers ages [a - len, a]. */
  private long usedWithin(Now n, long window) {
    long sum = 0;
    for (int i = 0; i < chunkAt.size(); i++) {
      long a = n.age(chunkAt.get(i)), len = chunkMs.get(i);
      long lo = Math.max(0, a - len), hi = Math.min(window, a);
      if (hi > lo) sum += hi - lo;
    }
    return sum;
  }
  /** Time until the hourly cap frees up (0 = not full). */
  public synchronized long hourWaitMs(Now n) {
    long cap = capMin * MIN;
    for (long w = 0; w <= HOUR; w += 15 * SEC) if (usedWithin(n, HOUR - w) < cap) return w;
    return HOUR;
  }
  private void prune(Now n) {
    for (int i = chunkAt.size() - 1; i >= 0; i--)
      if (n.age(chunkAt.get(i)) - chunkMs.get(i) >= HOUR) { chunkAt.remove(i); chunkMs.remove(i); }
  }

  // ---------- breaks ----------
  /** The break was done: record it in history and start a fresh run. */
  public synchronized void breakDone(Now n, long taskMs, int questions) {
    Entry e = new Entry(n.wall, runMs, taskMs, questions, "");
    history.add(e);
    try (Writer w = new OutputStreamWriter(new FileOutputStream(histFile, true), StandardCharsets.UTF_8)) {
      w.write(e.wall + "\t" + e.watchedMs + "\t" + e.taskMs + "\t" + e.questions + "\t" + esc(e.summary) + "\n");
    } catch (IOException ignored) { }
    runMs = 0; due = false;
    save(n);
  }
  /** The next puzzle word. It is crossed off as soon as it is shown, so it can't come back until every word in `all` has. */
  public synchronized String nextWord(Now n, Collection<String> all) {
    words.retainAll(all);
    if (words.isEmpty()) {
      words.addAll(all);
      Collections.shuffle(words, new SecureRandom());
      recent.retainAll(all);
      words.removeAll(recent); words.addAll(recent);   // the ones just seen go last
    }
    String word = words.remove(0);
    recent.add(word);
    while (recent.size() > Math.min(100, all.size() / 2)) recent.remove(0);
    save(n);
    return word;
  }
  public synchronized List<Entry> history() { return new ArrayList<>(history); }
  public synchronized Map<String, Long> daily() { return new TreeMap<>(daily); }
  public static String day(long wall) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(wall);
    return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
  }

  // ---------- settings ----------
  public synchronized int breakMin() { return breakMin; }
  public synchronized int resetMin() { return resetMin; }
  public synchronized int capMin() { return capMin; }
  static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
  public static int[] clampSettings(int b, int r, int c) { return new int[]{clamp(b, 1, 60), clamp(r, 1, 60), clamp(c, 5, HARD_CAP_MIN)}; }
  /** Looser than now (longer before a break, easier reset, more per hour)? Then it needs a laptop code. */
  public synchronized boolean isLoosen(int b, int r, int c) {
    int[] s = clampSettings(b, r, c);
    return s[0] > breakMin || s[1] < resetMin || s[2] > capMin;
  }
  /** Caller checks isLoosen and the laptop code first. */
  public synchronized void setSettings(Now n, int b, int r, int c) {
    int[] s = clampSettings(b, r, c);
    breakMin = s[0]; resetMin = s[1]; capMin = s[2];
    if (runMs >= breakMin * MIN) due = true;
    save(n);
  }

  // ---------- laptop codes ----------
  public synchronized String newChallenge(Now n, char purpose) {
    challenge = purpose + String.format(Locale.US, "%05d", new SecureRandom().nextInt(100000));
    challengeAt = n; wrongTries = 0; save(n);
    return challenge;
  }
  /** 8-digit answer the laptop tool gives for a challenge. Same formula as Unlock.java. */
  public static String answer(byte[] key, String challenge) {
    try {
      Mac m = Mac.getInstance("HmacSHA256");
      m.init(new SecretKeySpec(key, "HmacSHA256"));
      byte[] h = m.doFinal(("reelcap:" + challenge).getBytes(StandardCharsets.UTF_8));
      long v = 0;
      for (int i = 0; i < 6; i++) v = (v << 8) | (h[i] & 0xff);
      return String.format(Locale.US, "%08d", v % 100_000_000L);
    } catch (Exception e) { throw new RuntimeException(e); }
  }
  /** Checks a code for the pending challenge. One use only; 5 wrong tries cancels it. */
  public synchronized boolean checkCode(Now n, char purpose, String code) {
    if (challenge == null || challenge.charAt(0) != purpose || n.age(challengeAt) >= CHALLENGE_LIFE || n.age(challengeAt) < 0) return false;
    boolean ok = answer(key, challenge).equals(code.trim());
    if (ok || ++wrongTries >= 5) { challenge = null; challengeAt = null; }
    save(n);
    return ok;
  }
  public synchronized String pendingChallenge(Now n, char purpose) {
    return challenge != null && challenge.charAt(0) == purpose && n.age(challengeAt) < CHALLENGE_LIFE ? challenge : null;
  }

  // ---------- saving ----------
  static String esc(String s) { return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t"); }
  static String unesc(String s) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '\\' && i + 1 < s.length()) { char d = s.charAt(++i); b.append(d == 'n' ? '\n' : d == 't' ? '\t' : d); }
      else b.append(c);
    }
    return b.toString();
  }
  private static String enc(Now t) { return t == null ? "-" : t.wall + "," + t.elapsed + "," + t.boot; }
  private static Now dec(String s) {
    if (s == null || s.equals("-") || s.isEmpty()) return null;
    String[] p = s.split(",");
    return new Now(Long.parseLong(p[0]), Long.parseLong(p[1]), Integer.parseInt(p[2]));
  }
  public synchronized void save(Now n) {
    lastSave = n.wall;
    StringBuilder b = new StringBuilder();
    b.append("break=").append(breakMin).append("\nreset=").append(resetMin).append("\ncap=").append(capMin)
     .append("\nrun=").append(runMs).append("\ndue=").append(due).append("\nlast=").append(enc(lastWatch))
     .append("\nchallenge=").append(challenge == null ? "-" : challenge).append("\nchallengeAt=").append(enc(challengeAt))
     .append("\nwrong=").append(wrongTries).append("\ndeck=").append(String.join(",", words))
     .append("\nrecent=").append(String.join(",", recent)).append('\n');
    for (int i = 0; i < chunkAt.size(); i++) b.append("chunk=").append(enc(chunkAt.get(i))).append(';').append(chunkMs.get(i)).append('\n');
    for (Map.Entry<String, Long> d : daily.entrySet()) b.append("day=").append(d.getKey()).append(';').append(d.getValue()).append('\n');
    File tmp = new File(file.getPath() + ".tmp");
    try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) { w.write(b.toString()); }
    catch (IOException e) { return; }
    if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file); }
  }
  private void load() {
    if (file.exists()) try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
      for (String l; (l = r.readLine()) != null; ) {
        int i = l.indexOf('=');
        if (i < 0) continue;
        String k = l.substring(0, i), v = l.substring(i + 1);
        switch (k) {
          case "break": breakMin = clamp(Integer.parseInt(v), 1, 60); break;
          case "reset": resetMin = clamp(Integer.parseInt(v), 1, 60); break;
          case "cap": capMin = clamp(Integer.parseInt(v), 5, HARD_CAP_MIN); break;
          case "run": runMs = Long.parseLong(v); break;
          case "due": due = Boolean.parseBoolean(v); break;
          case "last": lastWatch = dec(v); break;
          case "challenge": challenge = v.equals("-") ? null : v; break;
          case "challengeAt": challengeAt = dec(v); break;
          case "wrong": wrongTries = Integer.parseInt(v); break;
          case "deck": if (!v.isEmpty()) words.addAll(Arrays.asList(v.split(","))); break;
          case "recent": if (!v.isEmpty()) recent.addAll(Arrays.asList(v.split(","))); break;
          case "chunk": { String[] p = v.split(";"); chunkAt.add(dec(p[0])); chunkMs.add(Long.parseLong(p[1])); break; }
          case "day": { String[] p = v.split(";"); daily.put(p[0], Long.parseLong(p[1])); break; }
        }
      }
    } catch (Exception e) { /* corrupt file: keep what loaded so far */ }
    if (histFile.exists()) try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(histFile), StandardCharsets.UTF_8))) {
      for (String l; (l = r.readLine()) != null; ) {
        String[] p = l.split("\t", 5);
        if (p.length == 5) history.add(new Entry(Long.parseLong(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2]), Integer.parseInt(p[3]), unesc(p[4])));
      }
    } catch (Exception e) { /* keep what loaded */ }
  }
}
