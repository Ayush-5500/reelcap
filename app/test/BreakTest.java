package app.reelcap;

import java.util.*;

/** Laptop self-check of the break questions and the long-video rule. */
public class BreakTest {
  static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); System.out.println("ok  " + what); }
  public static void main(String[] a) {
    Random r = new Random();
    check(BreakScreen.QUESTIONS == 9, "9 questions per break");
    Set<Integer> orders = new HashSet<>();
    for (int i = 0; i < 20_000; i++) {
      int[] h = BreakScreen.hardSum(r), e = BreakScreen.sum(r);
      int x = h[0] % 10, y = Math.abs(h[1]) % 10;
      if (h[0] < 100 || h[0] > 999 || Math.abs(h[1]) < 11 || Math.abs(h[1]) > 99 || h[0] + h[1] <= 0 || (h[1] > 0 ? x + y < 10 : x >= y))
        throw new AssertionError("difficult sum " + h[0] + " " + h[1]);
      if (e[0] < 10 || e[0] > 99 || Math.abs(e[1]) < 10 || Math.abs(e[1]) > 99 || e[0] + e[1] <= 0) throw new AssertionError("easy sum " + e[0] + " " + e[1]);
      int bits = BreakScreen.hardSums(r);
      if (Integer.bitCount(bits) != 3 || bits >= 32) throw new AssertionError("order " + bits);
      orders.add(bits);
      String d = BreakScreen.digits(r);
      if (!d.matches("[0-9]{6}") || new StringBuilder(d).reverse().toString().equals(d)) throw new AssertionError("digits " + d);
    }
    check(orders.size() == 10, "sums: 3 difficult + 2 easy, in every possible order");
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
