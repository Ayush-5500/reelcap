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
    System.out.println("ALL PASSED");
  }
}
