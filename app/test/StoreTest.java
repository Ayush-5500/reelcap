import app.reelcap.Store;
import app.reelcap.Store.Now;
import java.io.File;
import java.nio.file.Files;

/** Laptop self-check of the timing rules, history and unlock codes. */
public class StoreTest {
  static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); System.out.println("ok  " + what); }
  static Now at(Now t, long ms) { return new Now(t.wall + ms, t.elapsed + ms, t.boot); }
  /** Watch for `ms`, ticking every 5 s, starting at t. Returns the end moment. */
  static Now watch(Store s, Now t, long ms) {
    for (long x = 5000; x <= ms; x += 5000) s.watch(at(t, x), 5000);
    return at(t, ms);
  }

  public static void main(String[] a) throws Exception {
    File dir = Files.createTempDirectory("reelcap").toFile();
    File f = new File(dir, "state.txt");
    byte[] key = new byte[32]; key[0] = 7;
    Now t0 = new Now(System.currentTimeMillis(), 1_000_000, 5);
    Store s = new Store(f, key);

    Now t = watch(s, t0, 9 * Store.MIN + 55 * Store.SEC);
    check(!s.breakDue(t) && s.runMs(t) == 9 * Store.MIN + 55 * Store.SEC, "under 10 min: no break yet");
    t = watch(s, t, 5 * Store.SEC);
    check(s.breakDue(t) && s.blocked(t), "10 min continuous: break due");

    // short step away doesn't clear it; 5 min away does
    check(s.breakDue(at(t, 2 * Store.MIN)), "2 min away: still due");
    check(!s.breakDue(at(t, 5 * Store.MIN)) && s.runMs(at(t, 5 * Store.MIN)) == 0, "5 min away: fresh start");

    s.breakDone(t, 95_000, 5);
    check(!s.breakDue(t) && s.runMs(t) == 0, "break done: fresh run");
    check(s.hourMs(t) == 10 * Store.MIN, "hour total kept after the break");

    // hourly cap: 45 min in an hour, breaks in between
    for (int i = 0; i < 3; i++) { t = watch(s, t, 10 * Store.MIN); s.breakDone(t, 1, 5); }
    t = watch(s, t, 5 * Store.MIN);
    check(s.hourMs(t) == 45 * Store.MIN && s.hourFull(t) && s.blocked(t), "45 min this hour: blocked");
    long w = s.hourWaitMs(t);
    check(w > 0 && !s.hourFull(at(t, w)) && s.hourFull(at(t, Math.max(0, w - 15 * Store.SEC))), "wait time is when it frees up");

    // restart keeps everything
    Store s2 = new Store(f, key);
    check(s2.hourMs(t) >= 44 * Store.MIN, "hour total survives restart (save every 30 s)");
    check(s2.history().size() == 4, "history survives restart");
    check(s2.daily().get(Store.day(t0.wall)) != null, "daily total recorded");

    // settings: cap never above 45; loosening needs a code, tightening doesn't
    check(s2.isLoosen(15, 5, 45) && s2.isLoosen(10, 2, 45) && !s2.isLoosen(8, 10, 30), "loosen vs tighten detected");
    s2.setSettings(t, 10, 5, 99);
    check(s2.capMin() == 45, "cap clamped to 45");

    // clock moved forward in the same boot does not free the hour
    Now fake = new Now(t.wall + 2 * Store.HOUR, t.elapsed + Store.MIN, t.boot);
    check(s2.hourMs(fake) > 40 * Store.MIN, "clock change doesn't reset the hour");

    // codes
    String c = s2.newChallenge(t, Store.RAISE);
    check(Store.answer(key, c).equals(Unlock.answer(key, c)), "phone and laptop agree on the code");
    check(s2.checkCode(t, Store.RAISE, Store.answer(key, c)), "correct code works");
    check(!s2.checkCode(t, Store.RAISE, Store.answer(key, c)), "code works only once");
    for (File x : dir.listFiles()) x.delete();
    dir.delete();
    // puzzle words: every word once before any repeat, also when the app restarts halfway
    java.util.List<String> all = java.util.Arrays.asList("apple", "bread", "chair", "dream", "eagle");
    File wf = new File(Files.createTempDirectory("reelcap").toFile(), "state.txt");
    Store ws = new Store(wf, key);
    String last = "";
    for (int round = 0; round < 50; round++) {
      java.util.Set<String> got = new java.util.HashSet<>();
      for (int i = 0; i < all.size(); i++) {
        String w1 = ws.nextWord(t0, all);
        if (w1.equals(last) || !got.add(w1)) throw new AssertionError("word repeated: " + w1);
        last = w1;
        if (i == 2) ws = new Store(wf, key);
      }
    }
    check(true, "words: crossed off when shown, no repeat until all are used, kept across a restart");
    // real list size, across the refill: nothing comes back within 100 words
    java.util.List<String> big = new java.util.ArrayList<>(), got = new java.util.ArrayList<>();
    for (int i = 0; i < 300; i++) big.add("w" + i);
    for (int i = 0; i < 1000; i++) {
      if (i % 50 == 0) ws = new Store(wf, key);
      String w1 = ws.nextWord(t0, big);
      if (got.subList(Math.max(0, i - 100), i).contains(w1)) throw new AssertionError("word came back too soon: " + w1);
      got.add(w1);
    }
    check(true, "words: none comes back within 100 words, also when the list starts over");
    check(ws.nextWord(t0, java.util.Arrays.asList("zebra")).equals("zebra"), "words: ones no longer in the list are dropped");
    System.out.println("ALL PASSED");
  }
}
