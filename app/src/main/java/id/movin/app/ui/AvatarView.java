package id.movin.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/**
 * Circular avatar view rendering either a user profile photo or their initial letter.
 */
public final class AvatarView extends View {
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix shaderMatrix = new Matrix();

    private Bitmap bitmap;
    private BitmapShader shader;
    private String initial = "C";

    public AvatarView(Context ctx) {
        super(ctx);
        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(Theme.ACCENT_PRIMARY);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(Theme.ACCENT_BRIGHT);

        textPaint.setColor(Theme.LIGHT);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void bind(String username, Bitmap avatarBitmap) {
        String nextInitial = "C";
        if (username != null && !username.trim().isEmpty()) {
            nextInitial = username.trim().substring(0, 1).toUpperCase();
        }
        boolean changed = !nextInitial.equals(this.initial) || this.bitmap != avatarBitmap;
        this.initial = nextInitial;
        if (this.bitmap != avatarBitmap) {
            this.bitmap = avatarBitmap;
            this.shader = (avatarBitmap != null && !avatarBitmap.isRecycled())
                    ? new BitmapShader(avatarBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    : null;
        }
        if (changed) invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = Math.min(w, h) * 0.5f;
        float stroke = Math.max(2f, Theme.dpf(getContext(), r > Theme.dpf(getContext(), 32) ? 2.2f : 1.5f));
        float innerR = Math.max(1f, r - stroke * 0.5f);

        if (shader != null && bitmap != null && !bitmap.isRecycled()) {
            float scale = Math.max((float) w / bitmap.getWidth(), (float) h / bitmap.getHeight());
            float dx = (w - bitmap.getWidth() * scale) * 0.5f;
            float dy = (h - bitmap.getHeight() * scale) * 0.5f;
            shaderMatrix.reset();
            shaderMatrix.setScale(scale, scale);
            shaderMatrix.postTranslate(dx, dy);
            shader.setLocalMatrix(shaderMatrix);
            imagePaint.setShader(shader);
            c.drawCircle(cx, cy, innerR, imagePaint);
        } else {
            c.drawCircle(cx, cy, innerR, bgPaint);
            textPaint.setTextSize(r * 0.82f);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textY = cy - (fm.ascent + fm.descent) * 0.5f;
            c.drawText(initial, cx, textY, textPaint);
        }

        borderPaint.setStrokeWidth(stroke);
        c.drawCircle(cx, cy, innerR, borderPaint);
    }
}
