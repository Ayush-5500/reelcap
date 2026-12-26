package app.reelcap;

import android.content.Context;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.Random;
import java.util.function.Consumer;

/** The full-screen covers the watcher puts over Instagram / YouTube. */
final class BreakScreen {
  static final int MATH_QUESTIONS = 5, WORD_QUESTIONS = 3, QUESTIONS = MATH_QUESTIONS + WORD_QUESTIONS;
  static final String[][] WORDS = {
      {"orange", "A citrus fruit, also a color"}, {"window", "You look through it to see outside"},
      {"pencil", "You write or draw with it"}, {"garden", "Where you grow plants"},
      {"bottle", "Holds water or juice"}, {"hammer", "A tool for hitting nails"},
      {"jacket", "You wear it when it's cold"}, {"purple", "A color, mix of red and blue"},
      {"rocket", "Flies up into space"}, {"candle", "You light it for light, or on a cake"},
      {"bridge", "Crosses a river or road"}, {"monkey", "A climbing animal that loves bananas"},
      {"pillow", "You rest your head on it"}, {"guitar", "A musical instrument with strings"},
      {"basket", "You carry fruits or clothes in it"}, {"ladder", "You climb it to reach high places"},
      {"sunset", "The sky turns orange at the end of the day"}, {"forest", "Full of trees"},
  };

  /** Break: 5 quick sums + 3 unscramble-the-word puzzles (with a hint), in random order, then continue.
   *  No open-ended typing, so it can't be bypassed by mashing random letters. */
  static View breakView(Context c, Consumer<Integer> done, Runnable home) {
    LinearLayout root = column(c);
    Random rnd = new Random();
    root.addView(Ui.label(c, "Break · " + Core.store(c).breakMin() + " min watched"));
    TextView title = Ui.text(c, "Time for a short break.", 32, Ui.NUM, Ui.TEXT);
    root.addView(title, Ui.lp(-1, -2, Ui.dp(c, 6)));

    root.addView(Ui.label(c, "Quick questions"), Ui.lp(-1, -2, Ui.dp(c, 30)));
    TextView q = Ui.text(c, "", 44, Ui.NUM, Ui.TEXT);
    root.addView(q, Ui.lp(-1, -2, Ui.dp(c, 4)));
    TextView qn = Ui.text(c, "", 13, Ui.MED, Ui.MUTED);
    root.addView(qn);
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    EditText ans = field(c);
    ans.setInputType(InputType.TYPE_CLASS_TEXT);
    ans.setTextSize(24); ans.setTypeface(Ui.NUM);
    ans.setHint("Answer");
    row.addView(ans, new LinearLayout.LayoutParams(0, -2, 1));
    TextView check = Ui.pill(c, "Check", Ui.TEXT, false);
    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
    cl.leftMargin = Ui.dp(c, 12);
    row.addView(check, cl);
    root.addView(row, Ui.lp(-1, -2, Ui.dp(c, 10)));
    TextView hint = Ui.text(c, "", 13, Ui.BODY, Ui.MUTED);
    root.addView(hint, Ui.lp(-1, -2, Ui.dp(c, 6)));

    TextView go = Ui.pill(c, "Continue watching", Ui.GREEN, true);
    root.addView(go, Ui.lp(-1, -2, Ui.dp(c, 34)));
    TextView leave = Ui.text(c, "Go home instead", 14, Ui.MED, Ui.MUTED);
    leave.setGravity(Gravity.CENTER);
    leave.setPadding(0, Ui.dp(c, 16), 0, Ui.dp(c, 16));
    leave.setOnClickListener(v -> home.run());
    root.addView(leave);

    boolean[] seq = new boolean[QUESTIONS];   // true = word-unscramble; exactly WORD_QUESTIONS of them, shuffled
    for (int i = QUESTIONS - WORD_QUESTIONS; i < QUESTIONS; i++) seq[i] = true;
    for (int i = seq.length - 1; i > 0; i--) { int j = rnd.nextInt(i + 1); boolean t = seq[i]; seq[i] = seq[j]; seq[j] = t; }

    int[] solved = new int[1];
    String[] target = new String[1];
    Runnable update = () -> {
      boolean ready = solved[0] >= QUESTIONS;
      go.setEnabled(ready);
      go.animate().alpha(ready ? 1 : 0.3f).setDuration(200).start();
    };
    Runnable next = () -> {
      if (solved[0] >= QUESTIONS) { q.setText("All done ✓"); q.setTextColor(Ui.GREEN); qn.setText(""); hint.setText(""); row.setVisibility(View.GONE); update.run(); return; }
      if (!seq[solved[0]]) {
        int a, b; String s;
        switch (rnd.nextInt(3)) {
          case 0: a = 10 + rnd.nextInt(50); b = 10 + rnd.nextInt(40); s = a + " + " + b; target[0] = String.valueOf(a + b); break;
          case 1: a = 30 + rnd.nextInt(60); b = 10 + rnd.nextInt(a - 19); s = a + " − " + b; target[0] = String.valueOf(a - b); break;
          default: a = 2 + rnd.nextInt(8); b = 2 + rnd.nextInt(9); s = a + " × " + b; target[0] = String.valueOf(a * b);
        }
        q.setTextSize(44);
        q.setText(s + " = ?");
        hint.setText("");
      } else {
        String[] wh = WORDS[rnd.nextInt(WORDS.length)];
        String word = wh[0];
        target[0] = word;
        char[] ch = word.toCharArray();
        do { for (int i = ch.length - 1; i > 0; i--) { int j = rnd.nextInt(i + 1); char t = ch[i]; ch[i] = ch[j]; ch[j] = t; } }
        while (new String(ch).equals(word));
        q.setTextSize(30);
        q.setText("Unscramble: " + new String(ch).toUpperCase());
        hint.setText("Hint: " + wh[1]);
      }
      qn.setText("Question " + (solved[0] + 1) + " of " + QUESTIONS);
      update.run();
    };
    check.setOnClickListener(v -> {
      if (ans.getText().toString().trim().equalsIgnoreCase(target[0])) { solved[0]++; ans.setText(""); next.run(); }
      else { ans.setText(""); Ui.shake(ans); }
    });
    go.setOnClickListener(v -> { if (go.isEnabled()) done.accept(QUESTIONS); });
    next.run();
    View v = wrap(c, root, home);
    go.postDelayed(update, 700);   // re-dim after the entrance animation, which fades everything to full
    return v;
  }

  /** Hourly limit: nothing to do but wait. */
  static View hourView(Context c, long waitMs, Runnable home) {
    LinearLayout root = column(c);
    root.addView(Ui.label(c, "Hourly limit"));
    root.addView(Ui.text(c, Core.store(c).capMin() + " minutes this hour.", 32, Ui.NUM, Ui.TEXT), Ui.lp(-1, -2, Ui.dp(c, 6)));
    // Round UP to the next whole minute: the plain clock format drops seconds, so showing the exact target
    // could land in the current minute and look like "you can watch again" when you still can't, yet.
    long target = (System.currentTimeMillis() + waitMs) / 60_000 * 60_000 + 60_000;
    root.addView(Ui.text(c, "You can watch again at " + Core.clock(target) + ".", 18, Ui.BODY, Ui.MUTED),
        Ui.lp(-1, -2, Ui.dp(c, 14)));
    TextView go = Ui.pill(c, "Go home", Ui.TEXT, true);
    go.setOnClickListener(v -> home.run());
    root.addView(go, Ui.lp(-1, -2, Ui.dp(c, 34)));
    return wrap(c, root, home);
  }

  // ---------- pieces ----------
  static LinearLayout column(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(Ui.dp(c, 24), Ui.dp(c, 72), Ui.dp(c, 24), Ui.dp(c, 48));
    return l;
  }
  /** Scrollable, opaque, and Back goes home instead of revealing the app underneath. */
  static View wrap(Context c, LinearLayout root, Runnable home) {
    ScrollView sv = new ScrollView(c) {
      @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) { if (e.getAction() == KeyEvent.ACTION_UP) home.run(); return true; }
        return super.dispatchKeyEvent(e);
      }
    };
    sv.setBackground(Glass.backdrop());
    sv.setFillViewport(true);
    sv.addView(root);
    for (int i = 0; i < root.getChildCount(); i++) Ui.enter(root.getChildAt(i), 20L * i);
    return sv;
  }
  static EditText field(Context c) {
    EditText e = new EditText(c);
    e.setTextColor(Ui.TEXT); e.setHintTextColor(Ui.MUTED); e.setTextSize(16);
    e.setPadding(Ui.dp(c, 18), Ui.dp(c, 14), Ui.dp(c, 18), Ui.dp(c, 14));
    return Ui.glass(e, 22, 0);
  }
}
