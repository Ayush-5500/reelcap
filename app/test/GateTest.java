package app.reelcap;

/** Laptop self-check of the ad rules. */
public class GateTest {
  static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); System.out.println("ok  " + what); }
  static long play(Gate g, boolean ad, int sec) { long t = 0; for (int i = 0; i < sec; i++) t += g.pass(ad, 1000); return t; }
  public static void main(String[] a) {
    Gate g = new Gate();
    check(play(g, false, 20) == 0 && play(g, true, 30) == 0 && !g.open(), "home ad then video ad: nothing counted");
    g.reset();
    play(g, false, 5);
    check(g.pending() == 5000, "Shorts: timer shows the seconds straight away");
    play(g, true, 5);
    check(g.pending() == 0, "ad before a video: timer takes them back");
    g.reset();
    check(play(g, false, 90) == 90_000 && g.open(), "Shorts: every second counted, just later");
    check(play(g, true, 45) == 0 && !g.open(), "ad after Shorts: not counted");
    g.reset();
    check(play(g, true, 90) == 90_000, "Shorts that look like ads still count in full");
    g.reset();
    long t = 0; for (int i = 0; i < 20; i++) t += play(g, i % 2 == 0, 15);
    check(t >= 240_000, "switching back and forth can't dodge the count");
    System.out.println("ALL PASSED");
  }
}
