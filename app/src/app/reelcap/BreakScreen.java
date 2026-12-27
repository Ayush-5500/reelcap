package app.reelcap;

import android.content.Context;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** The full-screen covers the watcher puts over Instagram / YouTube. */
final class BreakScreen {
  static final int MATH_QUESTIONS = 5, WORD_QUESTIONS = 3, QUESTIONS = MATH_QUESTIONS + WORD_QUESTIONS;
  // 5 or 6 letters only: with 7, sliding past a letter in the ring would pick it up by mistake (see Wheel.hit).
  static final String[][] WORDS = {
      {"orange", "A citrus fruit, also a color"}, {"window", "You look through it to see outside"},
      {"pencil", "You write or draw with it"}, {"school", "Where children go to learn"},
      {"bottle", "Holds water or juice"}, {"hammer", "A tool for hitting nails"},
      {"jacket", "You wear it when it's cold"}, {"purple", "A color, mix of red and blue"},
      {"rocket", "Flies up into space"}, {"candle", "You light it for light, or on a cake"},
      {"bridge", "Crosses a river or road"}, {"monkey", "A climbing animal that loves bananas"},
      {"pillow", "You rest your head on it"}, {"guitar", "A musical instrument with strings"},
      {"basket", "You carry fruits or clothes in it"}, {"ladder", "You climb it to reach high places"},
      {"sunset", "The sky turns orange at the end of the day"}, {"flower", "It blooms on a plant and smells nice"},
      {"banana", "A long yellow fruit you peel"}, {"carrot", "An orange vegetable rabbits love"},
      {"potato", "Chips and fries are made from it"}, {"tomato", "Red, and used to make ketchup"},
      {"cherry", "A small red fruit, often on top of a cake"}, {"mango", "The king of fruits, eaten in summer"},
      {"onion", "Cutting it makes you cry"}, {"pepper", "Black powder kept next to the salt"},
      {"butter", "You spread it on toast"}, {"cheese", "Made from milk, and goes on pizza"},
      {"pizza", "A round Italian food cut into slices"}, {"noodle", "One long string of Maggi"},
      {"salad", "Raw vegetables mixed in a bowl"}, {"coffee", "A hot drink that wakes you up"},
      {"juice", "A drink squeezed from fruit"}, {"sugar", "It makes your tea sweet"},
      {"honey", "Bees make it"}, {"cookie", "A sweet, crunchy biscuit"},
      {"water", "You drink it when you're thirsty"}, {"dinner", "The meal you eat at night"},
      {"rabbit", "An animal with long ears that hops"}, {"kitten", "A baby cat"},
      {"tiger", "A big cat with stripes"}, {"zebra", "Looks like a horse with black and white stripes"},
      {"turtle", "A slow animal with a shell"}, {"spider", "It has eight legs and makes a web"},
      {"lizard", "A small reptile that climbs walls"}, {"whale", "The biggest animal in the sea"},
      {"dragon", "A story creature that breathes fire"}, {"doctor", "You visit one when you are sick"},
      {"police", "They catch thieves"}, {"farmer", "Grows crops in a field"},
      {"pirate", "A robber at sea with an eye patch"}, {"family", "Your parents, brothers and sisters"},
      {"mother", "Another word for mum"}, {"uncle", "Your father's brother"},
      {"thumb", "The short, thick finger"}, {"muscle", "It grows when you lift weights"},
      {"summer", "The hottest season"}, {"winter", "The coldest season"},
      {"yellow", "The color of the sun in drawings"}, {"circle", "A perfectly round shape"},
      {"number", "Seven is one, and so is ten"}, {"planet", "Earth is one, and so is Mars"},
      {"island", "Land with water all around it"}, {"jungle", "A thick forest full of wild animals"},
      {"river", "Water that flows to the sea"}, {"castle", "A king lives in this big stone building"},
      {"temple", "A place where people go to pray"}, {"hotel", "You stay here on a holiday"},
      {"office", "Many people go here to work"}, {"market", "A place to buy fruits and vegetables"},
      {"museum", "A place that shows very old things"}, {"tunnel", "A road that goes through a hill"},
      {"train", "It runs on rails"}, {"engine", "The part that makes a car move"},
      {"helmet", "It protects your head on a bike"}, {"flight", "A trip in an airplane"},
      {"ticket", "You need one to enter a cinema"}, {"wallet", "You keep your money in it"},
      {"money", "You pay for things with it"}, {"pocket", "A small bag sewn into your pants"},
      {"button", "You push it through a hole to close a shirt"}, {"towel", "You dry yourself with it after a bath"},
      {"mirror", "You see your own face in it"}, {"needle", "Thin and sharp, used for sewing"},
      {"knife", "You cut vegetables with it"}, {"camera", "It takes photos"},
      {"laptop", "A computer you can fold and carry"}, {"phone", "You call people with it"},
      {"watch", "You wear it on your wrist to see the time"}, {"wheel", "A car has four, a bike has two"},
      {"magnet", "It pulls iron things towards it"}, {"piano", "A musical instrument with black and white keys"},
      {"violin", "A musical instrument played with a bow"}, {"puzzle", "A picture cut into pieces that you join"},
      {"movie", "You watch it in a cinema"}, {"paper", "You write on it, and it's made from trees"},
  };

  /** Break: 5 quick sums (number keypad), then 3 slide-the-letters words with hints and unlimited tries, then continue.
   *  solved[0] = questions already answered; the caller keeps it, so a break that closes and reopens carries on.
   *  No open-ended typing, so it can't be bypassed by mashing random letters. */
  static View breakView(Context c, int[] solved, Consumer<Integer> done, Runnable home) {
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
    ans.setInputType(InputType.TYPE_CLASS_NUMBER);
    ans.setTextSize(24); ans.setTypeface(Ui.NUM);
    ans.setHint("Answer");
    row.addView(ans, new LinearLayout.LayoutParams(0, -2, 1));
    TextView check = Ui.pill(c, "Check", Ui.TEXT, false);
    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
    cl.leftMargin = Ui.dp(c, 12);
    row.addView(check, cl);
    root.addView(row, Ui.lp(-1, -2, Ui.dp(c, 10)));

    // Word puzzle: clue, letter ring, and a button that fills in the next letter. Shown after the sums.
    LinearLayout puzzle = new LinearLayout(c);
    puzzle.setOrientation(LinearLayout.VERTICAL);
    puzzle.setGravity(Gravity.CENTER_HORIZONTAL);
    puzzle.setVisibility(View.GONE);
    TextView clue = Ui.text(c, "", 17, Ui.MED, Ui.TEXT);
    puzzle.addView(clue, Ui.lp(-1, -2, Ui.dp(c, 10)));
    TextView note = Ui.text(c, "", 13, Ui.BODY, Ui.MUTED);
    puzzle.addView(note, Ui.lp(-1, -2, Ui.dp(c, 4)));
    root.addView(puzzle);

    TextView go = Ui.pill(c, "Continue watching", Ui.GREEN, true);
    root.addView(go, Ui.lp(-1, -2, Ui.dp(c, 34)));
    TextView leave = Ui.text(c, "Go home instead", 14, Ui.MED, Ui.MUTED);
    leave.setGravity(Gravity.CENTER);
    leave.setPadding(0, Ui.dp(c, 16), 0, Ui.dp(c, 16));
    leave.setOnClickListener(v -> home.run());
    root.addView(leave);

    List<String[]> words = new ArrayList<>(Arrays.asList(WORDS));
    Collections.shuffle(words, rnd);
    int[] shown = new int[1];   // shown = letters given away by the Hint button
    String[] target = new String[1];
    Runnable update = () -> {
      boolean ready = solved[0] >= QUESTIONS;
      go.setEnabled(ready);
      go.animate().alpha(ready ? 1 : 0.3f).setDuration(200).start();
    };
    Wheel[] wheel = new Wheel[1];
    TextView hint = Ui.pill(c, "Hint: show a letter", Ui.AMBER, false);
    Runnable next = () -> {
      if (solved[0] >= QUESTIONS) { q.setText("All done ✓"); q.setTextColor(Ui.GREEN); qn.setText(""); row.setVisibility(View.GONE); puzzle.setVisibility(View.GONE); update.run(); return; }
      if (solved[0] < MATH_QUESTIONS) {
        int a, b; String s;
        switch (rnd.nextInt(3)) {
          case 0: a = 10 + rnd.nextInt(50); b = 10 + rnd.nextInt(40); s = a + " + " + b; target[0] = String.valueOf(a + b); break;
          case 1: a = 30 + rnd.nextInt(60); b = 10 + rnd.nextInt(a - 19); s = a + " − " + b; target[0] = String.valueOf(a - b); break;
          default: a = 2 + rnd.nextInt(8); b = 2 + rnd.nextInt(9); s = a + " × " + b; target[0] = String.valueOf(a * b);
        }
        q.setText(s + " = ?");
      } else {
        if (puzzle.getVisibility() != View.VISIBLE) {   // sums finished: swap the answer box and keypad for the letters
          c.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(ans.getWindowToken(), 0);
          title.setVisibility(View.GONE);
          row.setVisibility(View.GONE);
          puzzle.setVisibility(View.VISIBLE);
        }
        String[] wh = words.get(solved[0] - MATH_QUESTIONS);
        target[0] = wh[0].toUpperCase(Locale.ROOT);
        List<String> ch = Arrays.asList(target[0].split(""));
        do Collections.shuffle(ch, rnd); while (String.join("", ch).equals(target[0]));
        wheel[0].setLetters(String.join("", ch));
        shown[0] = 0;
        hint.setEnabled(true); hint.setAlpha(1);
        q.setText(slots(target[0], 0));
        clue.setText("Clue: " + wh[1]);
        note.setText("Slide through the letters in order. Try as many times as you like.");
      }
      qn.setText("Question " + (solved[0] + 1) + " of " + QUESTIONS);
      update.run();
    };
    wheel[0] = new Wheel(c, w -> q.setText(w.isEmpty() ? slots(target[0], shown[0]) : String.join(" ", w.split(""))), w -> {
      if (w.equals(target[0])) { solved[0]++; next.run(); return; }
      q.setText(slots(target[0], shown[0]));
      if (w.length() > 1) { note.setText("Not that one. Try again, or tap Hint."); Ui.shake(q); }
    });
    puzzle.addView(wheel[0], Ui.lp(Ui.dp(c, 260), Ui.dp(c, 260), Ui.dp(c, 14)));
    hint.setOnClickListener(v -> {
      q.setText(slots(target[0], ++shown[0]));
      if (shown[0] == target[0].length()) { hint.setEnabled(false); hint.setAlpha(0.3f); }
    });
    puzzle.addView(hint, Ui.lp(-2, -2, Ui.dp(c, 14)));
    check.setOnClickListener(v -> {
      if (ans.getText().toString().trim().equals(target[0])) { solved[0]++; ans.setText(""); next.run(); }
      else { ans.setText(""); Ui.shake(ans); }
    });
    go.setOnClickListener(v -> { if (go.isEnabled()) done.accept(QUESTIONS); });
    next.run();
    View v = wrap(c, root, home);
    go.postDelayed(update, 700);   // re-dim after the entrance animation, which fades everything to full
    return v;
  }

  /** "B O _ _ _ _": the first `shown` letters, blanks for the rest. */
  static String slots(String word, int shown) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < word.length(); i++) b.append(i == 0 ? "" : " ").append(i < shown ? word.charAt(i) : '_');
    return b.toString();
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
