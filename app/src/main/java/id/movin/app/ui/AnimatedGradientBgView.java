package id.movin.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/**
 * Unbounded edge-to-edge animated multi-layer gradient background using the Movin' color palette
 * (#0D0A0B, #454955, #F3EFF5, #72B01D, #3F7D20).
 *
 * Orbs and aurora waves sweep far past all four screen edges (from -0.50w/+1.50w and -0.42h/+1.42h)
 * and behind transparent system status/navigation bars so the motion feels open, flexible, and never
 * boxed inside the viewport. Accelerates smoothly when the user scrolls.
 */
public final class AnimatedGradientBgView extends View {
    private static final float BASE_SPEED = 0.78f;
    private static final float BOOST_SPEED = 2.65f;
    private static final float BOOST_DECAY_PER_SEC = 2.25f;

    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix shaderMatrix = new Matrix();

    private final LinearGradient baseShader;
    private final LinearGradient ribbonShader;
    private final RadialGradient forestOrb;
    private final RadialGradient limeOrb;
    private final RadialGradient slateOrb;
    private final RadialGradient mistOrb;

    private long lastFrameMs = 0L;
    private double phase = 0.0;
    private float scrollBoost = 0f;

    public AnimatedGradientBgView(Context ctx) {
        super(ctx);
        baseShader = new LinearGradient(
                -1f, -1f, 1f, 1f,
                new int[]{Theme.BG_VOID, 0xFF252832, 0xFF1C3C15, 0xFF264917, Theme.BG_VOID},
                new float[]{0f, 0.28f, 0.56f, 0.78f, 1f},
                Shader.TileMode.MIRROR);

        // Sweeping aurora ribbon that enters from outside one bezel and exits completely past the other
        ribbonShader = new LinearGradient(
                -1f, 0f, 1f, 0f,
                new int[]{0x000D0A0B, 0x363F7D20, 0x4C72B01D, 0x2E454955, 0x000D0A0B},
                new float[]{0f, 0.28f, 0.52f, 0.76f, 1f},
                Shader.TileMode.CLAMP);

        forestOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x943F7D20, 0x4A3F7D20, 0x003F7D20},
                new float[]{0f, 0.54f, 1f},
                Shader.TileMode.CLAMP);

        limeOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x7072B01D, 0x3072B01D, 0x0072B01D},
                new float[]{0f, 0.50f, 1f},
                Shader.TileMode.CLAMP);

        slateOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x92454955, 0x48454955, 0x00454955},
                new float[]{0f, 0.56f, 1f},
                Shader.TileMode.CLAMP);

        mistOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x22F3EFF5, 0x0CF3EFF5, 0x00F3EFF5},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP);
    }

    /**
     * Boosts animation speed proportionally when the user scrolls or drags vertically.
     */
    public void onUserScrolled(float deltaPx) {
        float abs = Math.abs(deltaPx);
        if (abs <= 0.5f) return;
        float impulse = Math.min(0.60f, abs / 36f);
        scrollBoost = Math.min(1.75f, scrollBoost + impulse);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastFrameMs = SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        if (lastFrameMs == 0L) lastFrameMs = now;
        double dt = Math.min(0.05, Math.max(0.0, (now - lastFrameMs) / 1000.0));
        lastFrameMs = now;

        if (scrollBoost > 0f) {
            scrollBoost = Math.max(0f, scrollBoost - (float) (dt * BOOST_DECAY_PER_SEC));
        }
        double speed = BASE_SPEED + (BOOST_SPEED * scrollBoost);
        phase += dt * speed;

        float maxDim = Math.max(w, h);

        // 1. Unbounded continuously flowing base gradient (travels past screen edges via TileMode.MIRROR)
        float flowX = (float) ((phase * 0.24) % 4.0) * w;
        float flowY = (float) ((phase * 0.19) % 4.0) * h;
        shaderMatrix.reset();
        shaderMatrix.postScale(w * 1.25f, h * 1.25f);
        shaderMatrix.postRotate((float) Math.toDegrees(phase * 0.26));
        shaderMatrix.postTranslate(
                flowX + (float) Math.cos(phase * 0.42) * w * 0.55f,
                flowY + (float) Math.sin(phase * 0.36) * h * 0.55f);
        baseShader.setLocalMatrix(shaderMatrix);
        basePaint.setShader(baseShader);
        c.drawRect(0, 0, w, h, basePaint);

        // 2. Off-screen sweeping aurora ribbon: enters well outside one bezel (-0.85 maxDim)
        //    and exits completely past the opposite bezel (+1.85 maxDim)
        double sweepProgress = (phase * 0.21) % 1.0;
        if (sweepProgress < 0) sweepProgress += 1.0;
        float sweepPos = (-0.85f + 2.70f * (float) sweepProgress) * maxDim;
        shaderMatrix.reset();
        shaderMatrix.postScale(maxDim * 0.62f, maxDim * 1.8f);
        shaderMatrix.postRotate(-34f + 14f * (float) Math.sin(phase * 0.31));
        shaderMatrix.postTranslate(sweepPos, h * 0.5f);
        ribbonShader.setLocalMatrix(shaderMatrix);
        wavePaint.setShader(ribbonShader);
        c.drawRect(0, 0, w, h, wavePaint);

        // 3. Oversized radial orbs whose centers orbit far BEYOND [-0.48w..+1.48w] and [-0.40h..+1.40h]
        //    so color fields bleed naturally in and out of the physical screen frame
        drawOrb(c, forestOrb,
                w * (0.50f + 0.96f * (float) Math.cos(phase * 0.68)),
                h * (0.34f + 0.76f * (float) Math.sin(phase * 0.84)),
                maxDim * 0.96f);

        drawOrb(c, slateOrb,
                w * (0.50f + 0.92f * (float) Math.cos(phase * 0.54 + 3.4)),
                h * (0.56f + 0.82f * (float) Math.sin(phase * 0.66 + 2.2)),
                maxDim * 0.92f);

        drawOrb(c, limeOrb,
                w * (0.50f + 0.98f * (float) Math.sin(phase * 0.79 + 1.6)),
                h * (0.68f + 0.74f * (float) Math.cos(phase * 0.61 + 0.8)),
                maxDim * 0.86f);

        drawOrb(c, mistOrb,
                w * (0.50f + 0.88f * (float) Math.sin(phase * 0.49 + 4.5)),
                h * (0.24f + 0.68f * (float) Math.cos(phase * 0.73 + 2.0)),
                maxDim * 0.68f);

        if (isAttachedToWindow() && getWindowVisibility() == VISIBLE && isShown()) {
            postInvalidateOnAnimation();
        }
    }

    private void drawOrb(Canvas c, RadialGradient gradient, float cx, float cy, float radius) {
        shaderMatrix.reset();
        shaderMatrix.postScale(radius, radius);
        shaderMatrix.postTranslate(cx, cy);
        gradient.setLocalMatrix(shaderMatrix);
        orbPaint.setShader(gradient);
        c.drawRect(0, 0, getWidth(), getHeight(), orbPaint);
    }
}
