package id.movin.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;
import id.movin.app.R;

/**
 * Standing cartoon cat lifting a heavy barbell at maximum effort in front of a fire backdrop.
 * Static by default; when clicked, plays fire + fierce cat battle-cry sound effects and animates
 * releasing its right arm into an anatomically elongated fusiform bicep flex (while its left arm
 * keeps holding the barbell overhead unchanged), winking its left eye, and making the flames
 * move and expand.
 */
public final class BurningCatStreakView extends View {
    private static final int FIRE_OUTER = 0xFFFF5722;
    private static final int FIRE_MID = 0xFFFF9800;
    private static final int FIRE_CORE = 0xFFFFEE58;
    private static final int FIRE_GLOW = 0x38FF7043;
    private static final int SWEAT_BLUE = 0xFF7DD3FC;

    private static final long ANIM_DURATION_MS = 2300L;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path armPath = new Path();
    private final RectF oval = new RectF();

    private int streakDays = 0;
    private boolean isAnimating = false;
    private long animStartMs = 0L;

    // Native low-latency SoundPool for fire & cat battle-cry SFX
    private SoundPool soundPool;
    private int sfxFireId = 0;
    private int sfxCatId = 0;
    private boolean fireReady = false;
    private boolean catReady = false;
    private boolean pendingPlay = false;
    private int activeFireStream = 0;
    private int activeCatStream = 0;

    public BurningCatStreakView(Context ctx) {
        super(ctx);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        setClickable(true);
        setContentDescription("Kucing mengangkat barbell. Ketuk untuk animasi flexing otot dan efek suara.");
        setOnClickListener(v -> triggerFlexAnimation());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ensureSoundPool();
    }

    @Override
    protected void onDetachedFromWindow() {
        releaseSoundPool();
        super.onDetachedFromWindow();
    }

    private void ensureSoundPool() {
        if (soundPool != null) return;
        try {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build();
            fireReady = false;
            catReady = false;
            soundPool.setOnLoadCompleteListener((sp, sampleId, status) -> {
                if (status != 0) return;
                if (sampleId == sfxFireId) fireReady = true;
                if (sampleId == sfxCatId) catReady = true;
                if (pendingPlay && fireReady && catReady) {
                    pendingPlay = false;
                    playFlexSoundsNow();
                }
            });
            Context ctx = getContext();
            sfxFireId = soundPool.load(ctx, R.raw.sfx_fire, 1);
            sfxCatId = soundPool.load(ctx, R.raw.sfx_cat_roar, 1);
        } catch (Exception ignored) {
            soundPool = null;
        }
    }

    private void releaseSoundPool() {
        if (soundPool != null) {
            try {
                soundPool.release();
            } catch (Exception ignored) {
                // Ignore audio teardown errors
            }
            soundPool = null;
            sfxFireId = 0;
            sfxCatId = 0;
            fireReady = false;
            catReady = false;
            pendingPlay = false;
        }
    }

    private void playFlexSoundsNow() {
        if (soundPool == null) return;
        if (activeFireStream != 0) soundPool.stop(activeFireStream);
        if (activeCatStream != 0) soundPool.stop(activeCatStream);
        float jitter = 0.97f + (float) ((SystemClock.uptimeMillis() % 7) * 0.01f);
        if (fireReady && sfxFireId != 0) {
            activeFireStream = soundPool.play(sfxFireId, 0.88f, 0.88f, 1, 0, jitter);
        }
        if (catReady && sfxCatId != 0) {
            activeCatStream = soundPool.play(sfxCatId, 1.0f, 1.0f, 2, 0, jitter);
        }
    }

    public void setStreakDays(int days) {
        this.streakDays = Math.max(0, days);
        invalidate();
    }

    public void triggerFlexAnimation() {
        animStartMs = SystemClock.uptimeMillis();
        isAnimating = true;
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        ensureSoundPool();
        if (fireReady && catReady) {
            playFlexSoundsNow();
        } else {
            pendingPlay = true;
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = Theme.dp(getContext(), 110);
        int h = Theme.dp(getContext(), 110);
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
                if (elapsed < 320L) {
                    flex = easeOutCubic(elapsed / 320f);
                } else if (elapsed < 1920L) {
                    flex = 1.0f;
                } else {
                    flex = 1.0f - easeInOutCubic((elapsed - 1920L) / 380f);
                }
            }
        }

        // Fire scale: static 1.0 when idle; grows ~16-19% and flickers dynamically when clicked
        float fireWave = isAnimating ? (float) Math.sin(animSec * 11.0) * 0.03f * flex : 0f;
        float fireScale = 1.0f + 0.16f * flex + fireWave;

        // 1. Fire glow & layered flames BEHIND the standing cat
        fillPaint.setColor(FIRE_GLOW);
        c.drawCircle(ox + 51f * u, oy + 63f * u, 35f * u * fireScale, fillPaint);

        drawFireBackdrop(c, ox, oy, u, animSec, isAnimating ? flex : 0f, 1.00f * fireScale, FIRE_OUTER, 0.0);
        drawFireBackdrop(c, ox, oy, u, animSec, isAnimating ? flex : 0f, 0.77f * fireScale, FIRE_MID, 1.4);
        drawFireBackdrop(c, ox, oy, u, animSec, isAnimating ? flex : 0f, 0.53f * fireScale, FIRE_CORE, 2.7);

        // Rising embers only during click animation
        if (isAnimating && flex > 0.15f) {
            for (int i = 0; i < 5; i++) {
                double cyc = (animSec * (1.4 + i * 0.18) + i * 0.23) % 1.0;
                float ex = ox + (26f + i * 12f + (float) Math.sin(animSec * 6.0 + i) * 3.5f) * u;
                float ey = oy + (84f - (float) cyc * 58f) * u;
                float er = (float) ((1.0 - cyc) * 2.5f) * flex * u;
                if (er > 0.3f) {
                    fillPaint.setColor((i % 2 == 0) ? FIRE_CORE : FIRE_MID);
                    c.drawCircle(ex, ey, er, fillPaint);
                }
            }
        }

        float outlineW = Math.max(1.5f, 1.95f * u);

        // 2. Heavy Overhead Barbell (bent slightly at ends from max weight)
        path.reset();
        path.moveTo(ox + 7.5f * u, oy + 22f * u);
        path.quadTo(ox + 51f * u, oy + 16.5f * u, ox + 94.5f * u, oy + 22f * u);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(3.2f, 4.8f * u));
        c.drawPath(path, strokePaint);
        strokePaint.setColor(Theme.LIGHT);
        strokePaint.setStrokeWidth(Math.max(1.8f, 2.5f * u));
        c.drawPath(path, strokePaint);

        // Heavy double barbell plates
        drawPlate(c, ox + 8.0f * u, oy + 14.5f * u, ox + 12.5f * u, oy + 28.5f * u, Theme.ACCENT_PRIMARY, outlineW * 0.8f, u);
        drawPlate(c, ox + 13.0f * u, oy + 11.0f * u, ox + 18.7f * u, oy + 31.0f * u, Theme.ACCENT_BRIGHT, outlineW * 0.85f, u);
        drawPlate(c, ox + 83.3f * u, oy + 11.0f * u, ox + 89.0f * u, oy + 31.0f * u, Theme.ACCENT_BRIGHT, outlineW * 0.85f, u);
        drawPlate(c, ox + 89.5f * u, oy + 14.5f * u, ox + 94.0f * u, oy + 28.5f * u, Theme.ACCENT_PRIMARY, outlineW * 0.8f, u);

        if (flex < 0.25f) {
            strokePaint.setColor(Theme.ACCENT_BRIGHT);
            strokePaint.setStrokeWidth(Math.max(1.2f, 1.5f * u));
            c.drawLine(ox + 4.5f * u, oy + 10f * u, ox + 8.5f * u, oy + 12.5f * u, strokePaint);
            c.drawLine(ox + 3.5f * u, oy + 21f * u, ox + 6.7f * u, oy + 21f * u, strokePaint);
            c.drawLine(ox + 97.5f * u, oy + 10f * u, ox + 93.5f * u, oy + 12.5f * u, strokePaint);
            c.drawLine(ox + 98.5f * u, oy + 21f * u, ox + 95.3f * u, oy + 21f * u, strokePaint);
        }

        // 3. Standing Cat Tail & Wide Planted Legs
        path.reset();
        path.moveTo(ox + 42f * u, oy + 84f * u);
        path.quadTo(ox + 25f * u, oy + 86f * u, ox + 27f * u, oy + 73f * u);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(3.2f, 5.4f * u));
        c.drawPath(path, strokePaint);
        strokePaint.setColor(Theme.LIGHT);
        strokePaint.setStrokeWidth(Math.max(1.8f, 3.0f * u));
        c.drawPath(path, strokePaint);

        drawLimbSegment(c, ox + 44.5f * u, oy + 82f * u, ox + 40.5f * u, oy + 97f * u, 7.6f * u, 4.6f * u);
        drawLimbSegment(c, ox + 57.5f * u, oy + 82f * u, ox + 61.5f * u, oy + 97f * u, 7.6f * u, 4.6f * u);

        drawFootPaw(c, ox + 35f * u, oy + 94.5f * u, ox + 45.5f * u, oy + 100.5f * u, outlineW * 0.85f);
        drawFootPaw(c, ox + 56.5f * u, oy + 94.5f * u, ox + 67f * u, oy + 100.5f * u, outlineW * 0.85f);

        // 4. LEFT ARM (Screen-left): UNCHANGED ("tidak berubah") — stays locked overhead gripping barbell!
        float lSx = ox + 41.2f * u;
        float lSy = oy + 65.0f * u;
        float lEx = ox + 35.8f * u;
        float lEy = oy + 42.2f * u;
        float lHx = ox + 37.8f * u;
        float lHy = oy + 19.2f * u;
        drawAnatomicalArm(c, lSx, lSy, lEx, lEy, lHx, lHy, 0.22f, 0f, -1f, u, outlineW * 0.9f);
        drawPawFist(c, lHx, lHy, -90f, false, u, outlineW * 0.85f);

        // 5. RIGHT ARM (Screen-right): 2-bone kinematics + elongated fusiform biceps brachii contraction!
        float rSx = ox + 60.8f * u;
        float rSy = oy + 65.0f * u;
        float upperLen = 23.2f * u;
        float foreLen = 23.0f * u;

        // Deliberate muscular contraction rhythm during the flex hold (forearm curls in -> elongated bicep peaks)
        float squeezeWave = 0f;
        if (isAnimating && flex > 0.2f) {
            squeezeWave = 0.5f + 0.5f * (float) Math.sin(animSec * 8.6 - 0.8);
        }
        float contraction = flex * (0.52f + 0.48f * squeezeWave);

        // Shoulder angle: -76 deg (overhead lift) -> +3 deg to -4 deg (classic horizontal front bicep pose)
        float shoulderDeg = lerp(-76f, 3.5f - 6.5f * squeezeWave, flex);
        // Forearm angle: -95 deg (overhead grip) -> -112 deg to -134 deg (curling inward toward head!)
        float foreDeg = lerp(-95f, -112f - 22f * squeezeWave, flex);

        double sRad = Math.toRadians(shoulderDeg);
        double fRad = Math.toRadians(foreDeg);
        float rEx = rSx + (float) Math.cos(sRad) * upperLen;
        float rEy = rSy + (float) Math.sin(sRad) * upperLen;
        float rHx = rEx + (float) Math.cos(fRad) * foreLen;
        float rHy = rEy + (float) Math.sin(fRad) * foreLen;

        drawAnatomicalArm(c, rSx, rSy, rEx, rEy, rHx, rHy, contraction, flex, 1f, u, outlineW * 0.9f);
        drawPawFist(c, rHx, rHy, foreDeg, flex > 0.45f, u, outlineW * 0.85f);

        // 6. Athletic Cat Torso & Powerlifting Belt
        oval.set(ox + 39.5f * u, oy + 62.5f * u, ox + 62.5f * u, oy + 85.5f * u);
        fillPaint.setColor(Theme.ACCENT_PRIMARY);
        c.drawRoundRect(oval, 8f * u, 8f * u, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(outlineW);
        c.drawRoundRect(oval, 8f * u, 8f * u, strokePaint);

        oval.set(ox + 39.8f * u, oy + 76.5f * u, ox + 62.2f * u, oy + 81.2f * u);
        fillPaint.setColor(Theme.ACCENT_BRIGHT);
        c.drawRoundRect(oval, 2f * u, 2f * u, fillPaint);
        strokePaint.setStrokeWidth(outlineW * 0.7f);
        c.drawRoundRect(oval, 2f * u, 2f * u, strokePaint);
        fillPaint.setColor(Theme.LIGHT);
        c.drawRect(ox + 48.5f * u, oy + 77.2f * u, ox + 53.5f * u, oy + 80.5f * u, fillPaint);

        // 7. Cat Ears & Head
        drawTriangle(c,
                ox + 37.5f * u, oy + 49f * u,
                ox + 35.5f * u, oy + 34.5f * u,
                ox + 47f * u, oy + 42.5f * u,
                Theme.LIGHT, outlineW);
        drawTriangle(c,
                ox + 39f * u, oy + 47f * u,
                ox + 37.8f * u, oy + 38.2f * u,
                ox + 45f * u, oy + 43.2f * u,
                Theme.ACCENT_BRIGHT, 0f);

        drawTriangle(c,
                ox + 64.5f * u, oy + 49f * u,
                ox + 66.5f * u, oy + 34.5f * u,
                ox + 55f * u, oy + 42.5f * u,
                Theme.LIGHT, outlineW);
        drawTriangle(c,
                ox + 63f * u, oy + 47f * u,
                ox + 64.2f * u, oy + 38.2f * u,
                ox + 57f * u, oy + 43.2f * u,
                Theme.ACCENT_BRIGHT, 0f);

        oval.set(ox + 35.5f * u, oy + 41f * u, ox + 66.5f * u, oy + 65.5f * u);
        fillPaint.setColor(Theme.LIGHT);
        c.drawOval(oval, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(outlineW);
        c.drawOval(oval, strokePaint);

        // Sweatband
        path.reset();
        path.moveTo(ox + 37.2f * u, oy + 47.2f * u);
        path.quadTo(ox + 51f * u, oy + 44.8f * u, ox + 64.8f * u, oy + 47.2f * u);
        strokePaint.setColor(Theme.ACCENT_BRIGHT);
        strokePaint.setStrokeWidth(Math.max(2f, 3.2f * u));
        c.drawPath(path, strokePaint);

        // 8. Eyes (Left-side eye winks when clicked; right-side eye stays open & fierce!)
        strokePaint.setColor(Theme.BG_VOID);
        if (flex > 0.35f) {
            path.reset();
            path.moveTo(ox + 41.5f * u, oy + 50.8f * u);
            path.lineTo(ox + 47.2f * u, oy + 52.8f * u);
            path.lineTo(ox + 41.5f * u, oy + 54.8f * u);
            strokePaint.setStrokeWidth(Math.max(1.6f, 2.1f * u));
            c.drawPath(path, strokePaint);
        } else {
            fillPaint.setColor(Theme.BG_VOID);
            c.drawCircle(ox + 45.2f * u, oy + 52.8f * u, 2.4f * u, fillPaint);
            fillPaint.setColor(Theme.LIGHT);
            c.drawCircle(ox + 44.6f * u, oy + 52.1f * u, 0.8f * u, fillPaint);

            strokePaint.setStrokeWidth(Math.max(1.3f, 1.8f * u));
            c.drawLine(ox + 41.5f * u, oy + 49.4f * u, ox + 48.0f * u, oy + 51.0f * u, strokePaint);

            path.reset();
            path.moveTo(ox + 38.5f * u, oy + 50.5f * u);
            path.quadTo(ox + 36.5f * u, oy + 54.8f * u, ox + 38.5f * u, oy + 55.8f * u);
            path.quadTo(ox + 40.5f * u, oy + 54.8f * u, ox + 38.5f * u, oy + 50.5f * u);
            fillPaint.setColor(SWEAT_BLUE);
            c.drawPath(path, fillPaint);
        }

        fillPaint.setColor(Theme.BG_VOID);
        c.drawCircle(ox + 56.8f * u, oy + 52.8f * u, 2.4f * u, fillPaint);
        fillPaint.setColor(Theme.LIGHT);
        c.drawCircle(ox + 56.2f * u, oy + 52.1f * u, 0.85f * u, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(1.3f, 1.8f * u));
        if (flex > 0.35f) {
            c.drawLine(ox + 54.0f * u, oy + 49.8f * u, ox + 60.2f * u, oy + 49.0f * u, strokePaint);
        } else {
            c.drawLine(ox + 60.5f * u, oy + 49.4f * u, ox + 54.0f * u, oy + 51.0f * u, strokePaint);
        }

        // Nose
        drawTriangle(c,
                ox + 49.2f * u, oy + 55.2f * u,
                ox + 52.8f * u, oy + 55.2f * u,
                ox + 51.0f * u, oy + 57.1f * u,
                Theme.ACCENT_PRIMARY, 0f);

        // Mouth: clenched gritted teeth in max lift -> open roaring battle-cry mouth when flexing!
        if (flex > 0.4f) {
            float roarOpen = (0.75f + 0.25f * squeezeWave) * u;
            oval.set(ox + 46.2f * u, oy + 57.8f * u, ox + 55.8f * u, oy + 57.8f * u + 5.4f * roarOpen);
            fillPaint.setColor(FIRE_OUTER);
            c.drawRoundRect(oval, 2.6f * u, 2.6f * u, fillPaint);
            // Tiny upper cat fangs inside the roaring mouth
            drawTriangle(c, ox + 47.4f * u, oy + 58.0f * u, ox + 49.0f * u, oy + 58.0f * u, ox + 48.2f * u, oy + 59.8f * u, 0xFFFFFFFF, 0f);
            drawTriangle(c, ox + 53.0f * u, oy + 58.0f * u, ox + 54.6f * u, oy + 58.0f * u, ox + 53.8f * u, oy + 59.8f * u, 0xFFFFFFFF, 0f);
            strokePaint.setColor(Theme.BG_VOID);
            strokePaint.setStrokeWidth(Math.max(1.2f, 1.5f * u));
            c.drawRoundRect(oval, 2.6f * u, 2.6f * u, strokePaint);
        } else {
            oval.set(ox + 45.8f * u, oy + 58.0f * u, ox + 56.2f * u, oy + 61.8f * u);
            fillPaint.setColor(0xFFFFFFFF);
            c.drawRoundRect(oval, 1.8f * u, 1.8f * u, fillPaint);
            strokePaint.setColor(Theme.BG_VOID);
            strokePaint.setStrokeWidth(Math.max(1.1f, 1.4f * u));
            c.drawRoundRect(oval, 1.8f * u, 1.8f * u, strokePaint);
            c.drawLine(ox + 46.4f * u, oy + 59.9f * u, ox + 55.6f * u, oy + 59.9f * u, strokePaint);
        }

        // Whiskers
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(Math.max(1.0f, 1.2f * u));
        c.drawLine(ox + 32.5f * u, oy + 54.5f * u, ox + 38.2f * u, oy + 55.2f * u, strokePaint);
        c.drawLine(ox + 33.0f * u, oy + 57.8f * u, ox + 38.5f * u, oy + 57.4f * u, strokePaint);
        c.drawLine(ox + 69.5f * u, oy + 54.5f * u, ox + 63.8f * u, oy + 55.2f * u, strokePaint);
        c.drawLine(ox + 69.0f * u, oy + 57.8f * u, ox + 63.5f * u, oy + 57.4f * u, strokePaint);

        if (isAnimating && isAttachedToWindow() && getWindowVisibility() == VISIBLE && isShown()) {
            postInvalidateOnAnimation();
        }
    }

    /**
     * Renders an anatomical upper arm (deltoid tie-in + elongated fusiform biceps brachii belly +
     * triceps sweep) and tapered brachioradialis forearm along the true bone vectors.
     */
    private void drawAnatomicalArm(Canvas c, float sx, float sy, float ex, float ey, float hx, float hy,
                                   float contraction, float flexAmount, float sideSign, float u, float sw) {
        // --- 1. Upper arm (Shoulder -> Elbow) with elongated spindle-shaped biceps brachii ---
        float dx1 = ex - sx;
        float dy1 = ey - sy;
        float len1 = Math.max(1f, (float) Math.hypot(dx1, dy1));
        float ux1 = dx1 / len1;
        float uy1 = dy1 / len1;
        // Normal pointing toward the bicep crest (upward when horizontal, inward when overhead)
        float bx1 = uy1 * sideSign;
        float by1 = -ux1 * sideSign;

        float baseShoulder = 2.9f * u;
        float deltoidCap = (3.3f + 0.9f * contraction) * u;
        float tieIn = 2.45f * u;
        // Elongated fusiform bicep belly stretching from t=0.20 all the way to t=0.88!
        float bicepRiseProx = (2.8f + 4.2f * contraction) * u;
        float bicepRiseDist = (2.7f + 4.5f * contraction) * u;
        float elbowFold = 2.1f * u;
        float tricepSweep = (2.7f + 1.15f * contraction) * u;

        armPath.reset();
        // Start at top of shoulder -> deltoid curve -> deltoid-bicep tie-in crease (t=0.20)
        armPath.moveTo(sx + bx1 * baseShoulder, sy + by1 * baseShoulder);
        armPath.quadTo(
                sx + ux1 * (len1 * 0.11f) + bx1 * deltoidCap,
                sy + uy1 * (len1 * 0.11f) + by1 * deltoidCap,
                sx + ux1 * (len1 * 0.20f) + bx1 * tieIn,
                sy + uy1 * (len1 * 0.20f) + by1 * tieIn);
        // Elongated spindle-shaped biceps brachii belly spanning 68% of the humerus (t=0.20 -> 0.88)
        armPath.cubicTo(
                sx + ux1 * (len1 * 0.34f) + bx1 * bicepRiseProx,
                sy + uy1 * (len1 * 0.34f) + by1 * bicepRiseProx,
                sx + ux1 * (len1 * 0.75f) + bx1 * bicepRiseDist,
                sy + uy1 * (len1 * 0.75f) + by1 * bicepRiseDist,
                sx + ux1 * (len1 * 0.90f) + bx1 * elbowFold,
                sy + uy1 * (len1 * 0.90f) + by1 * elbowFold);
        // Wrap around pointed olecranon elbow tip (t=1.04)
        armPath.quadTo(
                ex + ux1 * (2.2f * u),
                ey + uy1 * (2.2f * u),
                ex - bx1 * (2.4f * u),
                ey - by1 * (2.4f * u));
        // Long triceps sweep underneath from elbow back to armpit
        armPath.cubicTo(
                sx + ux1 * (len1 * 0.68f) - bx1 * tricepSweep,
                sy + uy1 * (len1 * 0.68f) - by1 * tricepSweep,
                sx + ux1 * (len1 * 0.28f) - bx1 * (tricepSweep * 0.95f),
                sy + uy1 * (len1 * 0.28f) - by1 * (tricepSweep * 0.95f),
                sx - bx1 * baseShoulder,
                sy - by1 * baseShoulder);
        armPath.close();

        fillPaint.setColor(Theme.LIGHT);
        c.drawPath(armPath, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(sw);
        c.drawPath(armPath, strokePaint);

        // Internal elongated muscle separation striation & tension accent when flexing
        if (flexAmount > 0.35f) {
            // Subtle brachialis groove running lengthwise beneath the elongated bicep belly
            armPath.reset();
            armPath.moveTo(
                    sx + ux1 * (len1 * 0.27f) + bx1 * (1.3f * u),
                    sy + uy1 * (len1 * 0.27f) + by1 * (1.3f * u));
            armPath.quadTo(
                    sx + ux1 * (len1 * 0.54f) + bx1 * ((2.1f + 1.1f * contraction) * u),
                    sy + uy1 * (len1 * 0.54f) + by1 * ((2.1f + 1.1f * contraction) * u),
                    sx + ux1 * (len1 * 0.82f) + bx1 * (1.2f * u),
                    sy + uy1 * (len1 * 0.82f) + by1 * (1.2f * u));
            strokePaint.setColor(Theme.SLATE);
            strokePaint.setStrokeWidth(Math.max(1.0f, 1.15f * u));
            c.drawPath(armPath, strokePaint);

            // Elongated highlight arc above the flexed bicep ridge
            if (contraction > 0.55f) {
                armPath.reset();
                float lift = bicepRiseDist + 2.2f * u;
                armPath.moveTo(
                        sx + ux1 * (len1 * 0.34f) + bx1 * (lift * 0.88f),
                        sy + uy1 * (len1 * 0.34f) + by1 * (lift * 0.88f));
                armPath.quadTo(
                        sx + ux1 * (len1 * 0.55f) + bx1 * (lift * 1.06f),
                        sy + uy1 * (len1 * 0.55f) + by1 * (lift * 1.06f),
                        sx + ux1 * (len1 * 0.76f) + bx1 * (lift * 0.88f),
                        sy + uy1 * (len1 * 0.76f) + by1 * (lift * 0.88f));
                strokePaint.setColor(Theme.ACCENT_BRIGHT);
                strokePaint.setStrokeWidth(Math.max(1.2f, 1.45f * u));
                c.drawPath(armPath, strokePaint);
            }
        }

        // --- 2. Tapered Forearm (Elbow -> Wrist) with brachioradialis contour ---
        float dx2 = hx - ex;
        float dy2 = hy - ey;
        float len2 = Math.max(1f, (float) Math.hypot(dx2, dy2));
        float ux2 = dx2 / len2;
        float uy2 = dy2 / len2;
        float bx2 = uy2 * sideSign;
        float by2 = -ux2 * sideSign;

        float foreBellyIn = (2.8f + 0.9f * contraction) * u;
        float foreBellyOut = (2.5f + 0.5f * contraction) * u;
        float wristHalf = 1.85f * u;

        armPath.reset();
        armPath.moveTo(ex + bx2 * (2.2f * u), ey + by2 * (2.2f * u));
        armPath.cubicTo(
                ex + ux2 * (len2 * 0.24f) + bx2 * foreBellyIn,
                ey + uy2 * (len2 * 0.24f) + by2 * foreBellyIn,
                ex + ux2 * (len2 * 0.65f) + bx2 * (wristHalf * 1.2f),
                ey + uy2 * (len2 * 0.65f) + by2 * (wristHalf * 1.2f),
                hx + bx2 * wristHalf,
                hy + by2 * wristHalf);
        armPath.lineTo(hx - bx2 * wristHalf, hy - by2 * wristHalf);
        armPath.cubicTo(
                ex + ux2 * (len2 * 0.65f) - bx2 * (wristHalf * 1.15f),
                ey + uy2 * (len2 * 0.65f) - by2 * (wristHalf * 1.15f),
                ex + ux2 * (len2 * 0.26f) - bx2 * foreBellyOut,
                ey + uy2 * (len2 * 0.26f) - by2 * foreBellyOut,
                ex - bx2 * (2.3f * u),
                ey - by2 * (2.3f * u));
        armPath.close();

        fillPaint.setColor(Theme.LIGHT);
        c.drawPath(armPath, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(sw);
        c.drawPath(armPath, strokePaint);
    }

    private void drawPawFist(Canvas c, float cx, float cy, float angleDeg, boolean clenchedDetail,
                             float u, float sw) {
        c.save();
        c.translate(cx, cy);
        c.rotate(angleDeg);
        oval.set(-3.1f * u, -3.5f * u, 3.4f * u, 3.5f * u);
        fillPaint.setColor(Theme.LIGHT);
        c.drawRoundRect(oval, 2.4f * u, 2.4f * u, fillPaint);
        strokePaint.setColor(Theme.BG_VOID);
        strokePaint.setStrokeWidth(sw);
        c.drawRoundRect(oval, 2.4f * u, 2.4f * u, strokePaint);
        if (clenchedDetail) {
            strokePaint.setStrokeWidth(Math.max(1.0f, 1.15f * u));
            c.drawLine(-0.6f * u, -2.0f * u, -0.6f * u, 2.0f * u, strokePaint);
            c.drawLine(-2.2f * u, 0f, 1.1f * u, 0f, strokePaint);
        }
        c.restore();
    }

    private void drawFireBackdrop(Canvas c, float ox, float oy, float u, double t, float animFactor,
                                  float scale, int color, double phase) {
        float cx = ox + 51f * u;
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
