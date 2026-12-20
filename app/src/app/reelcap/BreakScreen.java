package app.reelcap;

import android.content.Context;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.Random;
import java.util.function.BiConsumer;

/** The full-screen covers the watcher puts over Instagram / YouTube. */
final class BreakScreen {
  static final int MIN_WORDS = 15, QUESTIONS = 5;

  /** Break: write what you watched (15+ words), answer 5 very easy sums, then continue. */
  static View breakView(Context c, BiConsumer<String, Integer> done, Runnable home) {
    LinearLayout root = column(c);
    Random rnd = new Random();
    root.addView(Ui.label(c, "Break · " + Core.store(c).breakMin() + " min watched"));
    TextView title = Ui.text(c, "Time for a short break.", 32, Ui.NUM, Ui.TEXT);
    root.addView(title, Ui.lp(-1, -2, Ui.dp(c, 6)));

    // 1. summary
    root.addView(Ui.label(c, "1  What did you watch?"), Ui.lp(-1, -2, Ui.dp(c, 30)));
    EditText sum = field(c);
    sum.setHint("A few lines about the videos you just watched");
    sum.setMinLines(4);
    sum.setGravity(Gravity.TOP);
    sum.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    root.addView(sum, Ui.lp(-1, -2, Ui.dp(c, 10)));
    TextView words = Ui.text(c, "0 / " + MIN_WORDS + " words", 13, Ui.MED, Ui.MUTED);
    root.addView(words, Ui.lp(-1, -2, Ui.dp(c, 6)));

    // 2. maths
    root.addView(Ui.label(c, "2  Quick maths"), Ui.lp(-1, -2, Ui.dp(c, 30)));
    TextView q = Ui.text(c, "", 44, Ui.NUM, Ui.TEXT);
    root.addView(q, Ui.lp(-1, -2, Ui.dp(c, 4)));
    TextView qn = Ui.text(c, "", 13, Ui.MED, Ui.MUTED);
    root.addView(qn);
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    EditText ans = field(c);
    ans.setInputType(InputType.TYPE_CLASS_NUMBER);
    ans.setTextSize(24); ans.setTypeface(Ui.NUM);
    ans.setHint("Answer");
    row.addView(ans, new LinearLayout.LayoutParams(0, -2, 1));
    TextView check = Ui.pill(c, "Check", Ui.TEXT, false);
    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
    cl.leftMargin = Ui.dp(c, 12);
    row.addView(check, cl);
    root.addView(row, Ui.lp(-1, -2, Ui.dp(c, 10)));

    TextView go = Ui.pill(c, "Continue watching", Ui.GREEN, true);
    root.addView(go, Ui.lp(-1, -2, Ui.dp(c, 34)));
    TextView leave = Ui.text(c, "Go home instead", 14, Ui.MED, Ui.MUTED);
    leave.setGravity(Gravity.CENTER);
    leave.setPadding(0, Ui.dp(c, 16), 0, Ui.dp(c, 16));
    leave.setOnClickListener(v -> home.run());
    root.addView(leave);

    int[] st = new int[3];   // solved, answer, words
    Runnable update = () -> {
      boolean ready = st[2] >= MIN_WORDS && st[0] >= QUESTIONS;
      go.setEnabled(ready);
      go.animate().alpha(ready ? 1 : 0.3f).setDuration(200).start();
    };
    Runnable next = () -> {
      if (st[0] >= QUESTIONS) { q.setText("All done ✓"); q.setTextColor(Ui.GREEN); qn.setText(""); row.setVisibility(View.GONE); update.run(); return; }
      int a, b; String s;
      switch (rnd.nextInt(3)) {
        case 0: a = 10 + rnd.nextInt(50); b = 10 + rnd.nextInt(40); s = a + " + " + b; st[1] = a + b; break;
        case 1: a = 30 + rnd.nextInt(60); b = 10 + rnd.nextInt(a - 19); s = a + " − " + b; st[1] = a - b; break;
        default: a = 2 + rnd.nextInt(8); b = 2 + rnd.nextInt(9); s = a + " × " + b; st[1] = a * b;
      }
      q.setText(s + " = ?");
      qn.setText("Question " + (st[0] + 1) + " of " + QUESTIONS);
      update.run();
    };
    check.setOnClickListener(v -> {
      if (ans.getText().toString().trim().equals(String.valueOf(st[1]))) { st[0]++; ans.setText(""); next.run(); }
      else { ans.setText(""); Ui.shake(ans); }
    });
    sum.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
      public void onTextChanged(CharSequence s, int a, int b, int d) {}
      public void afterTextChanged(Editable s) {
        String t = s.toString().trim();
        st[2] = t.isEmpty() ? 0 : t.split("\\s+").length;
        words.setText(Math.min(st[2], MIN_WORDS) + " / " + MIN_WORDS + " words" + (st[2] >= MIN_WORDS ? "  ✓" : ""));
        words.setTextColor(st[2] >= MIN_WORDS ? Ui.GREEN : Ui.MUTED);
        update.run();
      }
    });
    go.setOnClickListener(v -> { if (go.isEnabled()) done.accept(sum.getText().toString().trim(), QUESTIONS); });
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
    root.addView(Ui.text(c, "You can watch again at " + Core.clock(System.currentTimeMillis() + waitMs) + ".", 18, Ui.BODY, Ui.MUTED),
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
