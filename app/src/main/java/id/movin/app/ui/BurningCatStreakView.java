package id.movin.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;

/**
 * Standing cartoon cat lifting a heavy barbell at maximum effort in front of a fire backdrop.
 * Static by default; when clicked, animates releasing its right arm to flex its bicep while its
 * left arm keeps holding the barbell overhead unchanged, winking its left eye, and making the
 * flames move and expand slightly.
 */
public final class BurningCatStreakView extends View {
    private static final int FIRE_OUTER = 0xFFFF5722;
    private static final int FIRE_MID = 0xFFFF9800;
    private static final int FIRE_CORE = 0xFFFFEE58;
    private static final int FIRE_GLOW = 0x36FF7043;
    private static final int SWEAT_BLUE = 0xFF7DD3FC;

    private static final long ANIM_DURATION_MS = 2300L;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF oval = new RectF();

    private int streakDays = 0;
    private boolean isAnimating = false;
    private long animStartMs = 0L;

    public BurningCatStreakView(Context ctx) {
        super(ctx);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        setClickable(true);
        setContentDescription("Kucing mengangkat barbell. Ketuk untuk animasi flexing otot.");
        setOnClickListener(v -> triggerFlexAnimation());
    }

    public void setStreakDays(int days) {
        this.streakDays = Math.max(0, days);
        invalidate();
    }

    public void triggerFlexAnimation() {
        animStartMs = SystemClock.uptimeMillis();
        isAnimating = true;
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = Theme.dp(getContext(), 108);
        int h = Theme.dp(getContext(), 108);
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec));
    }

    private static float easeOutCubic(float x) {
        float t = Math.max(0f, Math.min(1f, x));
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float easeInOutCubic(float x) {
        float t = Math.max(0f, Math.min(1f, x));
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) * 0.5f;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float s = Math.min(w, h);
        float ox = (w - s) * 0.5f;
        float oy = (h - s) * 0.5f;
        float u = s / 110f;

        float flex = 0f;
        double animSec = 0.0;
        if (isAnimating) {
            long elapsed = SystemClock.uptimeMillis() - animStartMs;
            if (elapsed >= ANIM_DURATION_MS) {
                isAnimating = false;
                flex = 0f;
            } else {
                animSec = elapsed / 1000.0;
                if (elapsed < 300L) {
                    flex = easeOutCubic(elapsed / 300f);
                } else if (elapsed < 1950L) {
                    flex = 1.0f;
                } else {
                    flex = 1.0f - easeInOutCubic((elapsed - 1950L) / 350f);
                }
            }
        }

        // Fire scale: static 1.0 when idle; grows ~16-19% and dances when clicked
        float fireWave = isAnimating ? (float) Math.sin(animSec * 11.0) * 0.03f * flex : 0f;
        float fireScale = 1.0f + 0.16f * flex + fireWave;

        // 1. Fire glow & layered flames BEHIND the standing cat
        fillPaint.setColor(FIRE_GLOW);
        c.drawCircle(ox + 52f * u, oy + 63f * u, 35f * u * fireScale, fillPaint);

        drawFireBackdrop(c, ox, oy, u, animSec, isAnimating ? flex : 0f, 1.00f * fireScale, FIRE_OUTER, 0.0);
        drawFireBackdrop(c, ox, oy, u, animSec, isAnimating ? flex : 0f, 0.77f * fireScale, FIRE_MID, 1.4);
        drawFireBackdrop(c, ox, oy, u, animSec, isAnimating ? flex : 0f, 0.53f * fireScale, FIRE_CORE, 2.7);

        // Rising embers only during click animation
        if (isAnimating && flex > 0.15f) {
            for (int i = 0; i < 5; i++) {
                double cyc = (animSec * (1.4 + i * 0.18) + i * 0.23) % 1.0;
                float ex = ox + (28f + i * 12f + (float) Math.sin(animSec * 6.0 + i) * 3.5f) * u;
                float ey = oy + (84f - (float) cyc * 58f) * u;
                float er = (float) ((1.0 - cyc) * 2.5f) * flex * u;
                if (er > 0.3f) {
                    fillPaint.setColor((i % 2 == 0) ? FIRE_CORE : FIRE_MID);
                    c.drawCircle(ex, ey, er, fillPaint);
                }
            }
        }

        float outlineW = Math.max(1.6f, 2.0f * u);

        // 2. Heavy Overhead Barbell (stays overhead at y=19u, bent slightly at ends from max weight!)
        path.reset();
        path.moveTo(ox + 8f * u, oy + 22f * u);
        path.quadTo(ox + 52f * u, oy + 16.5f * u, ox + 96f * u, oy + 22f * u);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(3.2f, 4.8f * u));
        c.drawPath(path, strokePaint);
        strokePaint.setColor(Theme.LIGHT);
        strokePaint.setStrokeWidth(Math.max(1.8f, 2.5f * u));
        c.drawPath(path, strokePaint);

        // Heavy double barbell plates (left & right)
        drawPlate(c, ox + 8.5f * u, oy + 14.5f * u, ox + 13.0f * u, oy + 28.5f * u, Theme.ACCENT_PRIMARY, outlineW * 0.8f, u);
        drawPlate(c, ox + 13.5f * u, oy + 11.0f * u, ox + 19.2f * u, oy + 31.0f * u, Theme.ACCENT_BRIGHT, outlineW * 0.85f, u);
        drawPlate(c, ox + 84.8f * u, oy + 11.0f * u, ox + 90.5f * u, oy + 31.0f * u, Theme.ACCENT_BRIGHT, outlineW * 0.85f, u);
        drawPlate(c, ox + 91.0f * u, oy + 14.5f * u, ox + 95.5f * u, oy + 28.5f * u, Theme.ACCENT_PRIMARY, outlineW * 0.8f, u);

        // Max-effort strain lines near barbell when lifting with both hands (idle)
        if (flex < 0.25f) {
            strokePaint.setColor(Theme.ACCENT_BRIGHT);
            strokePaint.setStrokeWidth(Math.max(1.2f, 1.5f * u));
            c.drawLine(ox + 5f * u, oy + 10f * u, ox + 9f * u, oy + 12.5f * u, strokePaint);
            c.drawLine(ox + 4f * u, oy + 21f * u, ox + 7.2f * u, oy + 21f * u, strokePaint);
            c.drawLine(ox + 99f * u, oy + 10f * u, ox + 95f * u, oy + 12.5f * u, strokePaint);
            c.drawLine(ox + 100f * u, oy + 21f * u, ox + 96.8f * u, oy + 21f * u, strokePaint);
        }

        // 3. Standing Cat Tail & Wide Planted Legs ("seekor kucing berdiri")
        path.reset();
        path.moveTo(ox + 43f * u, oy + 84f * u);
        path.quadTo(ox + 26f * u, oy + 86f * u, ox + 28f * u, oy + 73f * u);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(3.2f, 5.4f * u));
        c.drawPath(path, strokePaint);
        strokePaint.setColor(Theme.LIGHT);
        strokePaint.setStrokeWidth(Math.max(1.8f, 3.0f * u));
        c.drawPath(path, strokePaint);

        // Left & right standing legs
        drawLimbSegment(c, ox + 45.5f * u, oy + 82f * u, ox + 41.5f * u, oy + 97f * u, 7.6f * u, 4.6f * u);
        drawLimbSegment(c, ox + 58.5f * u, oy + 82f * u, ox + 62.5f * u, oy + 97f * u, 7.6f * u, 4.6f * u);

        // Planted feet paws
        drawFootPaw(c, ox + 36f * u, oy + 94.5f * u, ox + 46.5f * u, oy + 100.5f * u, outlineW * 0.85f);
        drawFootPaw(c, ox + 57.5f * u, oy + 94.5f * u, ox + 68f * u, oy + 100.5f * u, outlineW * 0.85f);

        // 4. LEFT ARM (Screen-left): UNCHANGED ("tidak berubah") — stays locked overhead gripping barbell!
        float lShoulderX = ox + 42f * u;
        float lShoulderY = oy + 65f * u;
        float lElbowX = ox + 36.5f * u;
        float lElbowY = oy + 42f * u;
        float lHandX = ox + 38.5f * u;
        float lHandY = oy + 19.2f * u;
        drawArmChain(c, lShoulderX, lShoulderY, lElbowX, lElbowY, lHandX, lHandY, 7.8f * u, 4.6f * u);
        drawGripPaw(c, lHandX, lHandY, 3.3f * u, outlineW * 0.85f);

        // 5. RIGHT ARM (Screen-right): Overhead in idle; releases & flexes bicep muscle when clicked!
        float rShoulderX = ox + 62f * u;
        float rShoulderY = oy + 65f * u;
        float bicepPump = isAnimating ? flex * (float) Math.abs(Math.sin(animSec * 9.0)) : 0f;

        float rElbowX = lerp(ox + 67.5f * u, ox + 83.5f * u, flex);
        float rElbowY = lerp(oy + 42f * u, oy + 65.5f * u, flex);
        float rHandX = lerp(ox + 65.5f * u, ox + (79.5f - bicepPump * 2.2f) * u, flex);
        float rHandY = lerp(oy + 19.2f * u, oy + (45.5f - bicepPump * 2.5f) * u, flex);

        drawArmChain(c, rShoulderX, rShoulderY, rElbowX, rElbowY, rHandX, rHandY, 7.8f * u, 4.6f * u);

        // Prominent flexing bicep bulge on upper right arm when flexing!
        if (flex > 0.25f) {
            float bulgeScale = (flex - 0.25f) / 0.75f;
            float bx = (rShoulderX + rElbowX) * 0.5f - 0.5f * u;
            float by = (rShoulderY + rElbowY) * 0.5f - (3.6f + bicepPump * 1.8f) * u;
            float br = (4.6f + bicepPump * 1.5f) * bulgeScale * u;
            fillPaint.setColor(Theme.LIGHT);
            c.drawCircle(bx, by, br, fillPaint);
            strokePaint.setColor(Theme.BG_VOID);
            strokePaint.setStrokeWidth(outlineW * 0.85f);
            c.drawCircle(bx, by, br, strokePaint);

            // Comic flex power arcs above the bulging bicep
            if (flex > 0.55f) {
                strokePaint.setColor(Theme.ACCENT_BRIGHT);
                strokePaint.setStrokeWidth(Math.max(1.2f, 1.5f * u));
                oval.set(bx - br * 1.1f, by - br * 1.55f, bx + br * 1.1f, by + br * 0.65f);
                c.drawArc(oval, 205f, 130f, false, strokePaint);
            }
        }
        drawGripPaw(c, rHandX, rHandY, 3.3f * u, outlineW * 0.85f);

        // 6. Athletic Cat Torso & Powerlifting Belt
        oval.set(ox + 40.5f * u, oy + 62.5f * u, ox + 63.5f * u, oy + 85.5f * u);
        fillPaint.setColor(Theme.ACCENT_PRIMARY);
        c.drawRoundRect(oval, 8f * u, 8f * u, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(outlineW);
        c.drawRoundRect(oval, 8f * u, 8f * u, strokePaint);

        // Powerlifting belt
        oval.set(ox + 40.8f * u, oy + 76.5f * u, ox + 63.2f * u, oy + 81.2f * u);
        fillPaint.setColor(Theme.ACCENT_BRIGHT);
        c.drawRoundRect(oval, 2f * u, 2f * u, fillPaint);
        strokePaint.setStrokeWidth(outlineW * 0.7f);
        c.drawRoundRect(oval, 2f * u, 2f * u, strokePaint);
        fillPaint.setColor(Theme.LIGHT);
        c.drawRect(ox + 49.5f * u, oy + 77.2f * u, ox + 54.5f * u, oy + 80.5f * u, fillPaint);

        // 7. Cat Ears & Head
        drawTriangle(c,
                ox + 38.5f * u, oy + 49f * u,
                ox + 36.5f * u, oy + 34.5f * u,
                ox + 48f * u, oy + 42.5f * u,
                Theme.LIGHT, outlineW);
        drawTriangle(c,
                ox + 40f * u, oy + 47f * u,
                ox + 38.8f * u, oy + 38.2f * u,
                ox + 46f * u, oy + 43.2f * u,
                Theme.ACCENT_BRIGHT, 0f);

        drawTriangle(c,
                ox + 65.5f * u, oy + 49f * u,
                ox + 67.5f * u, oy + 34.5f * u,
                ox + 56f * u, oy + 42.5f * u,
                Theme.LIGHT, outlineW);
        drawTriangle(c,
                ox + 64f * u, oy + 47f * u,
                ox + 65.2f * u, oy + 38.2f * u,
                ox + 58f * u, oy + 43.2f * u,
                Theme.ACCENT_BRIGHT, 0f);

        // Round cat head
        oval.set(ox + 36.5f * u, oy + 41f * u, ox + 67.5f * u, oy + 65.5f * u);
        fillPaint.setColor(Theme.LIGHT);
        c.drawOval(oval, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(outlineW);
        c.drawOval(oval, strokePaint);

        // Athletic green sweatband
        path.reset();
        path.moveTo(ox + 38.2f * u, oy + 47.2f * u);
        path.quadTo(ox + 52f * u, oy + 44.8f * u, ox + 65.8f * u, oy + 47.2f * u);
        strokePaint.setColor(Theme.ACCENT_BRIGHT);
        strokePaint.setStrokeWidth(Math.max(2f, 3.2f * u));
        c.drawPath(path, strokePaint);

        // 8. Eyes (Left-side eye winks when clicked! Right-side eye stays open & confident!)
        strokePaint.setColor(Theme.BG_VOID);
        if (flex > 0.35f) {
            // Left eye ("bagian kiri") winking!
            path.reset();
            path.moveTo(ox + 42.5f * u, oy + 50.8f * u);
            path.lineTo(ox + 48.2f * u, oy + 52.8f * u);
            path.lineTo(ox + 42.5f * u, oy + 54.8f * u);
            strokePaint.setStrokeWidth(Math.max(1.6f, 2.1f * u));
            c.drawPath(path, strokePaint);
        } else {
            // Max-effort straining left eye + sweat drop on left temple
            fillPaint.setColor(Theme.BG_VOID);
            c.drawCircle(ox + 46.2f * u, oy + 52.8f * u, 2.4f * u, fillPaint);
            fillPaint.setColor(Theme.LIGHT);
            c.drawCircle(ox + 45.6f * u, oy + 52.1f * u, 0.8f * u, fillPaint);

            strokePaint.setStrokeWidth(Math.max(1.3f, 1.8f * u));
            c.drawLine(ox + 42.5f * u, oy + 49.4f * u, ox + 49.0f * u, oy + 51.0f * u, strokePaint);

            // Sweat drop showing maximum effort
            path.reset();
            path.moveTo(ox + 39.5f * u, oy + 50.5f * u);
            path.quadTo(ox + 37.5f * u, oy + 54.8f * u, ox + 39.5f * u, oy + 55.8f * u);
            path.quadTo(ox + 41.5f * u, oy + 54.8f * u, ox + 39.5f * u, oy + 50.5f * u);
            fillPaint.setColor(SWEAT_BLUE);
            c.drawPath(path, fillPaint);
        }

        // Right-side eye (always open; fierce in max-lift, confident in flex)
        fillPaint.setColor(Theme.BG_VOID);
        c.drawCircle(ox + 57.8f * u, oy + 52.8f * u, 2.4f * u, fillPaint);
        fillPaint.setColor(Theme.LIGHT);
        c.drawCircle(ox + 57.2f * u, oy + 52.1f * u, 0.85f * u, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(1.3f, 1.8f * u));
        if (flex > 0.35f) {
            c.drawLine(ox + 55.0f * u, oy + 49.8f * u, ox + 61.2f * u, oy + 49.2f * u, strokePaint);
        } else {
            c.drawLine(ox + 61.5f * u, oy + 49.4f * u, ox + 55.0f * u, oy + 51.0f * u, strokePaint);
        }

        // Nose
        drawTriangle(c,
                ox + 50.2f * u, oy + 55.2f * u,
                ox + 53.8f * u, oy + 55.2f * u,
                ox + 52.0f * u, oy + 57.1f * u,
                Theme.ACCENT_PRIMARY, 0f);

        // Mouth: clenched gritted teeth at max effort (idle) -> confident champion grin on click!
        if (flex > 0.4f) {
            path.reset();
            path.moveTo(ox + 47.5f * u, oy + 58.6f * u);
            path.quadTo(ox + 52f * u, oy + 63.0f * u, ox + 57.2f * u, oy + 57.8f * u);
            strokePaint.setColor(Theme.BG_VOID);
            strokePaint.setStrokeWidth(Math.max(1.4f, 1.9f * u));
            c.drawPath(path, strokePaint);
        } else {
            oval.set(ox + 46.8f * u, oy + 58.0f * u, ox + 57.2f * u, oy + 61.8f * u);
            fillPaint.setColor(0xFFFFFFFF);
            c.drawRoundRect(oval, 1.8f * u, 1.8f * u, fillPaint);
            strokePaint.setColor(Theme.BG_VOID);
            strokePaint.setStrokeWidth(Math.max(1.1f, 1.4f * u));
            c.drawRoundRect(oval, 1.8f * u, 1.8f * u, strokePaint);
            c.drawLine(ox + 47.4f * u, oy + 59.9f * u, ox + 56.6f * u, oy + 59.9f * u, strokePaint);
        }

        // Whiskers
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(1.0f, 1.2f * u));
        c.drawLine(ox + 33.5f * u, oy + 54.5f * u, ox + 39.2f * u, oy + 55.2f * u, strokePaint);
        c.drawLine(ox + 34.0f * u, oy + 57.8f * u, ox + 39.5f * u, oy + 57.4f * u, strokePaint);
        c.drawLine(ox + 70.5f * u, oy + 54.5f * u, ox + 64.8f * u, oy + 55.2f * u, strokePaint);
        c.drawLine(ox + 70.0f * u, oy + 57.8f * u, ox + 64.5f * u, oy + 57.4f * u, strokePaint);

        // Only continue invalidating while click animation is active!
        if (isAnimating && isAttachedToWindow() && getWindowVisibility() == VISIBLE && isShown()) {
            postInvalidateOnAnimation();
        }
    }

    private void drawFireBackdrop(Canvas c, float ox, float oy, float u, double t, float animFactor,
                                  float scale, int color, double phase) {
        float cx = ox + 52f * u;
        float base = oy + 96f * u;
        float rx = 31f * u * scale;
        float h = 66f * u * scale;

        float w1 = animFactor > 0f ? (float) Math.sin(t * 9.5 + phase) * 4.2f * u * animFactor : 0f;
        float w2 = animFactor > 0f ? (float) Math.cos(t * 11.0 + phase + 1.2) * 3.8f * u * animFactor : 0f;
        float w3 = animFactor > 0f ? (float) Math.sin(t * 10.2 + phase + 2.3) * 4.2f * u * animFactor : 0f;

        path.reset();
        path.moveTo(cx - rx * 0.78f, base);
        path.quadTo(cx - rx * 1.10f, base - h * 0.36f, cx - rx * 0.68f + w1 * 0.6f, base - h * 0.72f + w2);
        path.quadTo(cx - rx * 0.36f, base - h * 0.52f, cx - rx * 0.28f, base - h * 0.64f);
        path.quadTo(cx - rx * 0.16f, base - h * 0.86f, cx + w1, base - h + w3 * 0.5f);
        path.quadTo(cx + rx * 0.16f, base - h * 0.86f, cx + rx * 0.28f, base - h * 0.64f);
        path.quadTo(cx + rx * 0.36f, base - h * 0.52f, cx + rx * 0.68f + w3 * 0.6f, base - h * 0.72f - w2);
        path.quadTo(cx + rx * 1.10f, base - h * 0.36f, cx + rx * 0.78f, base);
        path.close();

        fillPaint.setColor(color);
        c.drawPath(path, fillPaint);
    }

    private void drawPlate(Canvas c, float l, float top, float r, float bot, int fill, float sw, float u) {
        oval.set(l, top, r, bot);
        fillPaint.setColor(fill);
        c.drawRoundRect(oval, 1.8f * u, 1.8f * u, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(sw);
        c.drawRoundRect(oval, 1.8f * u, 1.8f * u, strokePaint);
    }

    private void drawLimbSegment(Canvas c, float x1, float y1, float x2, float y2, float outerW, float innerW) {
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(3f, outerW));
        c.drawLine(x1, y1, x2, y2, strokePaint);
        strokePaint.setColor(Theme.LIGHT);
        strokePaint.setStrokeWidth(Math.max(1.8f, innerW));
        c.drawLine(x1, y1, x2, y2, strokePaint);
    }

    private void drawArmChain(Canvas c, float sx, float sy, float ex, float ey, float hx, float hy,
                              float outerW, float innerW) {
        path.reset();
        path.moveTo(sx, sy);
        path.lineTo(ex, ey);
        path.lineTo(hx, hy);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(3f, outerW));
        c.drawPath(path, strokePaint);
        strokePaint.setColor(Theme.LIGHT);
        strokePaint.setStrokeWidth(Math.max(1.8f, innerW));
        c.drawPath(path, strokePaint);
    }

    private void drawGripPaw(Canvas c, float cx, float cy, float r, float sw) {
        fillPaint.setColor(Theme.LIGHT);
        c.drawCircle(cx, cy, r, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(sw);
        c.drawCircle(cx, cy, r, strokePaint);
    }

    private void drawFootPaw(Canvas c, float l, float top, float r, float bot, float sw) {
        oval.set(l, top, r, bot);
        fillPaint.setColor(Theme.LIGHT);
        c.drawOval(oval, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(sw);
        c.drawOval(oval, strokePaint);
    }

    private void drawTriangle(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3,
                              int fill, float outlineWidth) {
        path.reset();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        fillPaint.setColor(fill);
        c.drawPath(path, fillPaint);
        if (outlineWidth > 0f) {
            strokePaint.setColor(Theme.BG_VOID);
            strokePaint.setStrokeWidth(outlineWidth);
            c.drawPath(path, strokePaint);
        }
    }
}
