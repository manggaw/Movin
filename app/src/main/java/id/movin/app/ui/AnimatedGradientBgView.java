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
 * Full-screen animated multi-layer gradient background using the Movin' color palette
 * (#0D0A0B, #454955, #F3EFF5, #72B01D, #3F7D20). Flows continuously and accelerates smoothly
 * whenever the user scrolls the screen.
 */
public final class AnimatedGradientBgView extends View {
    private static final float BASE_SPEED = 0.72f;
    private static final float BOOST_SPEED = 2.45f;
    private static final float BOOST_DECAY_PER_SEC = 2.35f;

    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix shaderMatrix = new Matrix();

    private final LinearGradient baseShader;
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
                new int[]{Theme.BG_VOID, 0xFF272A33, 0xFF1D3B16, Theme.BG_VOID},
                new float[]{0f, 0.36f, 0.72f, 1f},
                Shader.TileMode.MIRROR);

        forestOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x8A3F7D20, 0x423F7D20, 0x003F7D20},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP);

        limeOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x6472B01D, 0x2B72B01D, 0x0072B01D},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP);

        slateOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x8C454955, 0x44454955, 0x00454955},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP);

        mistOrb = new RadialGradient(
                0f, 0f, 1f,
                new int[]{0x1CF3EFF5, 0x0AF3EFF5, 0x00F3EFF5},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP);
    }

    /**
     * Boosts animation speed proportionally when the user scrolls or drags vertically.
     */
    public void onUserScrolled(float deltaPx) {
        float abs = Math.abs(deltaPx);
        if (abs <= 0.5f) return;
        float impulse = Math.min(0.55f, abs / 38f);
        scrollBoost = Math.min(1.65f, scrollBoost + impulse);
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

        // 1. Rotating & drifting base linear gradient
        shaderMatrix.reset();
        shaderMatrix.postScale(w * 0.85f, h * 0.85f);
        shaderMatrix.postRotate((float) Math.toDegrees(phase * 0.35));
        shaderMatrix.postTranslate(
                w * 0.5f + (float) Math.cos(phase * 0.55) * w * 0.28f,
                h * 0.5f + (float) Math.sin(phase * 0.45) * h * 0.28f);
        baseShader.setLocalMatrix(shaderMatrix);
        basePaint.setShader(baseShader);
        c.drawRect(0, 0, w, h, basePaint);

        // 2. Drifting radial aurora orbs from the Movin' palette
        drawOrb(c, forestOrb,
                w * (0.50f + 0.40f * (float) Math.cos(phase * 0.82)),
                h * (0.28f + 0.26f * (float) Math.sin(phase * 1.05)),
                maxDim * 0.68f);

        drawOrb(c, slateOrb,
                w * (0.50f + 0.38f * (float) Math.cos(phase * 0.64 + 3.6)),
                h * (0.54f + 0.32f * (float) Math.sin(phase * 0.78 + 2.4)),
                maxDim * 0.64f);

        drawOrb(c, limeOrb,
                w * (0.50f + 0.42f * (float) Math.sin(phase * 0.94 + 1.7)),
                h * (0.72f + 0.25f * (float) Math.cos(phase * 0.74 + 0.9)),
                maxDim * 0.58f);

        drawOrb(c, mistOrb,
                w * (0.50f + 0.34f * (float) Math.sin(phase * 0.58 + 4.5)),
                h * (0.22f + 0.20f * (float) Math.cos(phase * 0.88 + 2.1)),
                maxDim * 0.46f);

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
