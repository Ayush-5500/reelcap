package app.reelcap;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.*;

/** Liquid glass. The page backdrop (soft glows on near-black) is a formula, so a glass panel can work out what lies behind
 *  it and bend it at its edges like a lens, on the GPU, without capturing or blurring the screen. That keeps it smooth.
 *  Before Android 13 (no RuntimeShader) it falls back to a plain see-through panel. */
final class Glass extends Drawable {
  private static final String BACKDROP =
      "uniform float uW;"
    + "float3 glow(float2 u, float2 c, float r, float3 col) { float d = 1 - smoothstep(r * 0.15, r, length(u - c)); return col * d; }"
    + "float3 back(float2 p) {"
    + "  float2 u = p / uW;"
    + "  return float3(0.056, 0.058, 0.052)"
    + "    + glow(u, float2(0.95, 0.22), 0.62, float3(0.050, 0.270, 0.180))"
    + "    + glow(u, float2(0.02, 1.02), 0.60, float3(0.250, 0.140, 0.030))"
    + "    + glow(u, float2(0.98, 1.75), 0.66, float3(0.030, 0.170, 0.210));"
    + "}"
    + "float3 dither(float2 p) { return float3((fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 160.0); }";
  private static final String PLAIN = BACKDROP + "half4 main(float2 p) { return half4(half3(back(p) + dither(p)), 1); }";
  private static final String LENS = BACKDROP
    + "uniform float2 uPos, uMid, uHalf; uniform float uR, uDp; uniform float4 uTint; uniform float3 uTouch;"
    + "half4 main(float2 p) {"
    + "  float2 q = p - uMid, a = abs(q) - uHalf + uR;"
    + "  float sd = length(max(a, 0)) + min(max(a.x, a.y), 0) - uR;"                 // distance to the rounded edge, < 0 inside
    + "  float cover = clamp(0.5 - sd, 0, 1);"
    + "  if (cover <= 0) return half4(0);"
    + "  float2 n = (a.x > 0 && a.y > 0 ? normalize(a) : a.x > a.y ? float2(1, 0) : float2(0, 1)) * float2(q.x < 0 ? -1 : 1, q.y < 0 ? -1 : 1);"
    + "  float t = clamp(-sd / min(22 * uDp, uR), 0, 1);"
    + "  float bend = 1 - sqrt(1 - (1 - t) * (1 - t));"                              // thick rounded rim, flat middle
    + "  float2 w = p + uPos, off = n * bend * 90 * uDp;"
    + "  float3 c = float3(back(w - off * 0.85).r, back(w - off).g, back(w - off * 1.15).b);"   // colours split slightly at the rim
    + "  c = c * 1.15 + 0.030 + 0.07 * bend;"
    + "  c = mix(c, uTint.rgb * (1 + 0.12 * bend), uTint.a);"
    + "  float light = dot(n, normalize(float2(-0.55, -0.83)));"
    + "  float rim = (1 - smoothstep(0.2 * uDp, 1.6 * uDp, -sd));"
    + "  c += rim * (0.10 + 0.42 * light * light * (light > 0 ? 1 : 0.55));"         // bright top-left, softer bottom-right
    + "  c += uTouch.z * 0.22 * exp(-dot(p - uTouch.xy, p - uTouch.xy) / (5200 * uDp * uDp));"
    + "  c = clamp(c + dither(w), 0, 1);"
    + "  return half4(half3(c * cover), cover);"
    + "}";

  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final View host;        // null = this is the page backdrop itself
  private final float radius, dp;
  private final int tint;
  private final int[] at = {0, 0}, now = {0, 0};
  private float tx, ty, touch;

  private Glass(View host, float radius, int tint, float dp) {
    this.host = host; this.radius = radius; this.tint = tint; this.dp = dp;
    if (Build.VERSION.SDK_INT >= 33) paint.setShader(new RuntimeShader(host == null ? PLAIN : LENS));
    if (host == null) return;
    // When the panel moves (scrolling, opening a day), redraw it so the glow behind it shifts with it.
    ViewTreeObserver.OnPreDrawListener moved = () -> {
      host.getLocationInWindow(now);
      if (now[0] != at[0] || now[1] != at[1]) { at[0] = now[0]; at[1] = now[1]; host.invalidate(); }
      return true;
    };
    host.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      public void onViewAttachedToWindow(View v) { v.getViewTreeObserver().addOnPreDrawListener(moved); }
      public void onViewDetachedFromWindow(View v) { v.getViewTreeObserver().removeOnPreDrawListener(moved); }
    });
  }
  static Glass backdrop() { return new Glass(null, 0, 0, 1); }
  /** Glass behind `host`, tinted with `tint` (its alpha = how strong; 0 = clear). */
  static Glass on(View host, float radius, int tint) { return new Glass(host, radius, tint, Ui.dp(host.getContext(), 100) / 100f); }

  /** Light under the finger. amount 0..1 */
  void touch(float x, float y, float amount) { tx = x; ty = y; touch = amount; invalidateSelf(); }
  float touch() { return touch; }
  float tx() { return tx; }
  float ty() { return ty; }

  @Override public void draw(Canvas c) {
    Rect b = getBounds();
    if (b.isEmpty()) return;
    float r = Math.min(radius, Math.min(b.width(), b.height()) / 2f);
    if (Build.VERSION.SDK_INT >= 33) {
      RuntimeShader s = (RuntimeShader) paint.getShader();
      if (host == null) s.setFloatUniform("uW", b.width());
      else {
        host.getLocationInWindow(at);
        s.setFloatUniform("uW", host.getRootView().getWidth());
        s.setFloatUniform("uPos", at[0], at[1]);
        s.setFloatUniform("uMid", b.exactCenterX(), b.exactCenterY());
        s.setFloatUniform("uHalf", b.width() / 2f, b.height() / 2f);
        s.setFloatUniform("uR", r);
        s.setFloatUniform("uDp", dp);
        s.setFloatUniform("uTint", Color.red(tint) / 255f, Color.green(tint) / 255f, Color.blue(tint) / 255f, Color.alpha(tint) / 255f);
        s.setFloatUniform("uTouch", tx, ty, touch);
      }
      c.drawRect(b, paint);
    } else if (host == null) c.drawColor(Ui.BG);
    else {
      paint.setColor(0x14FFFFFF); c.drawRoundRect(new RectF(b), r, r, paint);
      paint.setColor(tint); c.drawRoundRect(new RectF(b), r, r, paint);
    }
  }
  @Override public void setAlpha(int a) { paint.setAlpha(a); }
  @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); }
  @Override public int getOpacity() { return host == null ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT; }
}
