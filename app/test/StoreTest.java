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

    s.breakDone(t, "a cat video\nand a recipe", 95_000, 5);
    check(!s.breakDue(t) && s.runMs(t) == 0, "break done: fresh run");
    check(s.hourMs(t) == 10 * Store.MIN, "hour total kept after the break");

    // hourly cap: 45 min in an hour, breaks in between
    for (int i = 0; i < 3; i++) { t = watch(s, t, 10 * Store.MIN); s.breakDone(t, "x", 1, 5); }
    t = watch(s, t, 5 * Store.MIN);
    check(s.hourMs(t) == 45 * Store.MIN && s.hourFull(t) && s.blocked(t), "45 min this hour: blocked");
    long w = s.hourWaitMs(t);
    check(w > 0 && !s.hourFull(at(t, w)) && s.hourFull(at(t, Math.max(0, w - 15 * Store.SEC))), "wait time is when it frees up");

    // restart keeps everything, including history with newlines
    Store s2 = new Store(f, key);
    check(s2.hourMs(t) >= 44 * Store.MIN, "hour total survives restart (save every 30 s)");
    check(s2.history().size() == 4 && s2.history().get(0).summary.equals("a cat video\nand a recipe"), "history survives restart");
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
    System.out.println("ALL PASSED");
  }
}
