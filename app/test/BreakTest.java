package app.reelcap;

import java.util.*;

/** Laptop self-check of the break questions and the long-video rule. */
public class BreakTest {
  static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); System.out.println("ok  " + what); }
  public static void main(String[] a) {
    Random r = new Random();
    check(BreakScreen.QUESTIONS == 9, "9 questions per break");
    for (int i = 0; i < 20_000; i++) {
      int[] e = BreakScreen.sum(r);
      if (e[0] < 10 || e[0] > 99 || Math.abs(e[1]) < 10 || Math.abs(e[1]) > 99 || e[0] + e[1] <= 0) throw new AssertionError("easy sum " + e[0] + " " + e[1]);
      String d = BreakScreen.digits(r);
      if (!d.matches("[0-9]{6}")) throw new AssertionError("digits " + d);
    }
    check(true, "sums: two 2-digit numbers, answer above 0; memory: 6 digits");
    Map<String, String> seen = new HashMap<>();
    for (String[] w : BreakScreen.WORDS) {
      char[] k = w[0].toCharArray(); Arrays.sort(k);
      String twin = seen.put(new String(k), w[0]);
      if (twin != null) throw new AssertionError("same letters: " + twin + ", " + w[0]);
      if (!w[0].matches("[a-z]{5,6}") || w[1].isEmpty() || w[1].toLowerCase().contains(w[0])) throw new AssertionError("word " + w[0]);
    }
    check(seen.size() > 1000, seen.size() + " words, 5 or 6 letters, none with the same letters, no clue gives its word away");
    check(WatchService.longVideo(true, true, 19_000) && WatchService.longVideo(true, false, 151_000) && !WatchService.longVideo(true, false, 30_000),
        "YouTube: normal videos skipped at any length, ads not taken for one");
    check(!WatchService.longVideo(false, true, 199_000) && WatchService.longVideo(false, true, 201_000), "Instagram: 3:20");
    System.out.println("ALL PASSED");
  }
}
