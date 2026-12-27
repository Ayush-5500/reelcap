package app.reelcap;

/** Holds back the first seconds of a clip that might be an ad. They are dropped if a long video follows or the clip stops,
 *  and counted in full once it has gone on too long to be an ad. */
final class Gate {
  static final long PLAIN_MS = 30_000, AD_MS = 60_000;   // wait for a clip with no sign either way / one that looks like an ad
  private long held;
  private boolean ad, open;

  void reset() { held = 0; ad = open = false; }
  boolean open() { return open; }
  /** Seconds not saved yet. The timer already shows them unless the clip looks like an ad. */
  long pending() { return ad ? 0 : held; }
  /** dt more of this clip has played; returns how much to count now. */
  long pass(boolean looksLikeAd, long dt) {
    if (looksLikeAd && !ad) open = false;   // an ad started after Shorts: wait again
    ad = looksLikeAd;
    if (open) return dt;
    held += dt;
    if (held < (ad ? AD_MS : PLAIN_MS)) return 0;
    open = true;
    long all = held;
    held = 0;
    return all;
  }
}
