package app.reelcap;

import java.util.*;

/** Laptop self-check of the letter-ring rules (run with android.jar on the classpath). */
public class WheelTest {
  static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); System.out.println("ok  " + what); }
  public static void main(String[] a) {
    List<Integer> p = new ArrayList<>();
    for (int h : new int[]{2, 2, -1, 4, 1}) Wheel.step(p, h);
    check(p.equals(Arrays.asList(2, 4, 1)), "letters join once each, gaps ignored");
    Wheel.step(p, 4);
    check(p.equals(Arrays.asList(2, 4)), "sliding back undoes the last letter");
    Wheel.step(p, 2); Wheel.step(p, 2);
    check(p.equals(Arrays.asList(2)), "first letter stays");
    check(BreakScreen.slots("BOTTLE", 2).equals("B O _ _ _ _"), "hint shows the first letters");
    Set<String> seen = new HashSet<>(), clues = new HashSet<>();
    for (String[] w : BreakScreen.WORDS) {
      check(w[0].matches("[a-z]{5,6}") && !w[1].toLowerCase().contains(w[0]) && clues.add(w[1]), w[0] + " fits the ring, clue doesn't give it away");
      char[] c = w[0].toCharArray(); Arrays.sort(c);
      check(seen.add(new String(c)), w[0] + " can't be mistaken for another word in the list");
    }
    System.out.println(BreakScreen.WORDS.length + " words");
    Random rnd = new Random(1);
    boolean ok = true, plus = false, minus = false;
    for (int i = 0; i < 1_000_000; i++) {
      int[] m = BreakScreen.sum(rnd);
      int b = Math.abs(m[1]);
      ok &= m.length == 2 && m[0] >= 10 && m[0] <= 99 && b >= 10 && b <= 99 && m[0] + m[1] > 0;
      if (m[1] > 0) plus = true; else minus = true;
    }
    check(ok && plus && minus, "sums: two 2-digit numbers, + or −, answer always above 0 so the keypad can type it");
    check(WatchService.block(true, true, true, false), "break screen stays when the video behind it goes quiet");
    check(!WatchService.block(false, true, true, true), "leaving the app closes it");
    check(!WatchService.block(true, false, true, true), "finishing the break closes it");
    check(!WatchService.block(true, true, false, false), "a long video or silence never brings it up");
    System.out.println("ALL PASSED");
  }
}
