import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;
import java.util.Scanner;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** ReelCap laptop unlock tool. Type the 6-digit code the phone shows; get the 8-digit code to type back. */
public class Unlock {
  static byte[] hex(String s) {
    s = s.trim();
    byte[] b = new byte[s.length() / 2];
    for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
    return b;
  }
  /** Same formula as Store.answer in the app. */
  static String answer(byte[] key, String challenge) throws Exception {
    Mac m = Mac.getInstance("HmacSHA256");
    m.init(new SecretKeySpec(key, "HmacSHA256"));
    byte[] h = m.doFinal(("reelcap:" + challenge).getBytes(StandardCharsets.UTF_8));
    long v = 0;
    for (int i = 0; i < 6; i++) v = (v << 8) | (h[i] & 0xff);
    return String.format(Locale.US, "%08d", v % 100_000_000L);
  }
  public static void main(String[] a) throws Exception {
    byte[] key = hex(new String(Files.readAllBytes(Paths.get(a[0])), StandardCharsets.US_ASCII));
    Scanner in = new Scanner(System.in);
    System.out.print("Code shown on the phone (6 digits): ");
    String c = in.nextLine().trim();
    if (!c.matches("[12]\\d{5}")) { System.out.println("That is not a ReelCap code."); return; }
    System.out.println(c.charAt(0) == '1' ? "This code is for: REMOVING ReelCap" : "This code is for: RAISING your limits");
    System.out.println("Type this on the phone:  " + answer(key, c));
  }
}
