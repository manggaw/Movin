package id.movin.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/**
 * Crisp anti-aliased vector icon renderer using Android Canvas.
 */
public final class IconView extends View {
    public static final int ICON_MENU = 1;
    public static final int ICON_CLOSE = 2;
    public static final int ICON_PLUS = 3;
    public static final int ICON_HOME = 4;
    public static final int ICON_LIST = 5;
    public static final int ICON_SORT = 6;
    public static final int ICON_USER = 7;
    public static final int ICON_BACKUP = 8;
    public static final int ICON_CHECK = 9;
    public static final int ICON_GRIP = 10;
    public static final int ICON_UP = 11;
    public static final int ICON_DOWN = 12;
    public static final int ICON_EDIT = 13;
    public static final int ICON_CLOCK = 14;
    public static final int ICON_CHART = 15;
    public static final int ICON_DUMBBELL = 16;
    public static final int ICON_FLAME = 17;
    public static final int ICON_TRASH = 18;
    public static final int ICON_CAMERA = 19;

    private int iconType;
    private int color;
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public IconView(Context context, int iconType, int color) {
        super(context);
        this.iconType = iconType;
        this.color = color;
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        updatePaints();
    }

    public void setIcon(int iconType) {
        this.iconType = iconType;
        invalidate();
    }

    public void setColor(int color) {
        this.color = color;
        updatePaints();
        invalidate();
    }

    private void updatePaints() {
        strokePaint.setColor(color);
        fillPaint.setColor(color);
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
        float unit = s / 24f;

        strokePaint.setStrokeWidth(Math.max(2f, unit * (iconType == ICON_CHECK ? 3.0f : 2.1f)));
        path.reset();

        switch (iconType) {
            case ICON_MENU:
                c.drawLine(ox + 4 * unit, oy + 6.5f * unit, ox + 20 * unit, oy + 6.5f * unit, strokePaint);
                c.drawLine(ox + 4 * unit, oy + 12 * unit, ox + 20 * unit, oy + 12 * unit, strokePaint);
                c.drawLine(ox + 4 * unit, oy + 17.5f * unit, ox + 15 * unit, oy + 17.5f * unit, strokePaint);
                break;

            case ICON_CLOSE:
                c.drawLine(ox + 6 * unit, oy + 6 * unit, ox + 18 * unit, oy + 18 * unit, strokePaint);
                c.drawLine(ox + 18 * unit, oy + 6 * unit, ox + 6 * unit, oy + 18 * unit, strokePaint);
                break;

            case ICON_PLUS:
                strokePaint.setStrokeWidth(Math.max(2.2f, unit * 2.5f));
                c.drawLine(ox + 12 * unit, oy + 5 * unit, ox + 12 * unit, oy + 19 * unit, strokePaint);
                c.drawLine(ox + 5 * unit, oy + 12 * unit, ox + 19 * unit, oy + 12 * unit, strokePaint);
                break;

            case ICON_HOME:
                path.moveTo(ox + 3.5f * unit, oy + 11 * unit);
                path.lineTo(ox + 12 * unit, oy + 3.8f * unit);
                path.lineTo(ox + 20.5f * unit, oy + 11 * unit);
                path.moveTo(ox + 6 * unit, oy + 9.5f * unit);
                path.lineTo(ox + 6 * unit, oy + 20 * unit);
                path.lineTo(ox + 10 * unit, oy + 20 * unit);
                path.lineTo(ox + 10 * unit, oy + 14.5f * unit);
                path.lineTo(ox + 14 * unit, oy + 14.5f * unit);
                path.lineTo(ox + 14 * unit, oy + 20 * unit);
                path.lineTo(ox + 18 * unit, oy + 20 * unit);
                path.lineTo(ox + 18 * unit, oy + 9.5f * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_LIST:
                c.drawCircle(ox + 5 * unit, oy + 6.5f * unit, 1.3f * unit, fillPaint);
                c.drawCircle(ox + 5 * unit, oy + 12 * unit, 1.3f * unit, fillPaint);
                c.drawCircle(ox + 5 * unit, oy + 17.5f * unit, 1.3f * unit, fillPaint);
                c.drawLine(ox + 9.5f * unit, oy + 6.5f * unit, ox + 20 * unit, oy + 6.5f * unit, strokePaint);
                c.drawLine(ox + 9.5f * unit, oy + 12 * unit, ox + 20 * unit, oy + 12 * unit, strokePaint);
                c.drawLine(ox + 9.5f * unit, oy + 17.5f * unit, ox + 20 * unit, oy + 17.5f * unit, strokePaint);
                break;

            case ICON_SORT:
                path.moveTo(ox + 8 * unit, oy + 19.5f * unit);
                path.lineTo(ox + 8 * unit, oy + 4.5f * unit);
                path.moveTo(ox + 4.5f * unit, oy + 8 * unit);
                path.lineTo(ox + 8 * unit, oy + 4.5f * unit);
                path.lineTo(ox + 11.5f * unit, oy + 8 * unit);

                path.moveTo(ox + 16 * unit, oy + 4.5f * unit);
                path.lineTo(ox + 16 * unit, oy + 19.5f * unit);
                path.moveTo(ox + 12.5f * unit, oy + 16 * unit);
                path.lineTo(ox + 16 * unit, oy + 19.5f * unit);
                path.lineTo(ox + 19.5f * unit, oy + 16 * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_USER:
                c.drawCircle(ox + 12 * unit, oy + 8.2f * unit, 3.8f * unit, strokePaint);
                path.addArc(ox + 4.5f * unit, oy + 14.2f * unit, ox + 19.5f * unit, oy + 25.5f * unit, 180f, 180f);
                c.drawPath(path, strokePaint);
                break;

            case ICON_BACKUP:
                path.moveTo(ox + 12 * unit, oy + 4 * unit);
                path.lineTo(ox + 12 * unit, oy + 15.5f * unit);
                path.moveTo(ox + 7.5f * unit, oy + 11 * unit);
                path.lineTo(ox + 12 * unit, oy + 15.5f * unit);
                path.lineTo(ox + 16.5f * unit, oy + 11 * unit);
                path.moveTo(ox + 5 * unit, oy + 19.8f * unit);
                path.lineTo(ox + 19 * unit, oy + 19.8f * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_CHECK:
                path.moveTo(ox + 5 * unit, oy + 12.5f * unit);
                path.lineTo(ox + 9.8f * unit, oy + 17.3f * unit);
                path.lineTo(ox + 19.2f * unit, oy + 7.2f * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_GRIP:
                float r = 1.55f * unit;
                float[] ys = {6.2f, 12f, 17.8f};
                for (float y : ys) {
                    c.drawCircle(ox + 9.2f * unit, oy + y * unit, r, fillPaint);
                    c.drawCircle(ox + 14.8f * unit, oy + y * unit, r, fillPaint);
                }
                break;

            case ICON_UP:
                path.moveTo(ox + 6 * unit, oy + 15 * unit);
                path.lineTo(ox + 12 * unit, oy + 9 * unit);
                path.lineTo(ox + 18 * unit, oy + 15 * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_DOWN:
                path.moveTo(ox + 6 * unit, oy + 9 * unit);
                path.lineTo(ox + 12 * unit, oy + 15 * unit);
                path.lineTo(ox + 18 * unit, oy + 9 * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_EDIT:
                path.moveTo(ox + 4.5f * unit, oy + 19.5f * unit);
                path.lineTo(ox + 8.5f * unit, oy + 19.5f * unit);
                path.lineTo(ox + 19 * unit, oy + 9 * unit);
                path.lineTo(ox + 15 * unit, oy + 5 * unit);
                path.lineTo(ox + 4.5f * unit, oy + 15.5f * unit);
                path.close();
                c.drawPath(path, strokePaint);
                break;

            case ICON_CLOCK:
                c.drawCircle(ox + 12 * unit, oy + 12 * unit, 8 * unit, strokePaint);
                path.moveTo(ox + 12 * unit, oy + 7.5f * unit);
                path.lineTo(ox + 12 * unit, oy + 12 * unit);
                path.lineTo(ox + 15.5f * unit, oy + 14 * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_CHART:
                path.moveTo(ox + 4 * unit, oy + 17.5f * unit);
                path.lineTo(ox + 9.5f * unit, oy + 12 * unit);
                path.lineTo(ox + 13.8f * unit, oy + 15 * unit);
                path.lineTo(ox + 20 * unit, oy + 6.5f * unit);
                c.drawPath(path, strokePaint);
                c.drawCircle(ox + 20 * unit, oy + 6.5f * unit, 1.8f * unit, fillPaint);
                break;

            case ICON_DUMBBELL:
                c.drawLine(ox + 7.5f * unit, oy + 12 * unit, ox + 16.5f * unit, oy + 12 * unit, strokePaint);
                c.drawLine(ox + 7.5f * unit, oy + 7.5f * unit, ox + 7.5f * unit, oy + 16.5f * unit, strokePaint);
                c.drawLine(ox + 16.5f * unit, oy + 7.5f * unit, ox + 16.5f * unit, oy + 16.5f * unit, strokePaint);
                c.drawLine(ox + 4 * unit, oy + 9.5f * unit, ox + 4 * unit, oy + 14.5f * unit, strokePaint);
                c.drawLine(ox + 20 * unit, oy + 9.5f * unit, ox + 20 * unit, oy + 14.5f * unit, strokePaint);
                break;

            case ICON_FLAME:
                path.moveTo(ox + 12 * unit, oy + 3 * unit);
                path.cubicTo(ox + 13 * unit, oy + 8 * unit, ox + 18 * unit, oy + 10 * unit, ox + 18 * unit, oy + 15 * unit);
                path.cubicTo(ox + 18 * unit, oy + 18.5f * unit, ox + 15.5f * unit, oy + 21 * unit, ox + 12 * unit, oy + 21 * unit);
                path.cubicTo(ox + 8.5f * unit, oy + 21 * unit, ox + 6 * unit, oy + 18.5f * unit, ox + 6 * unit, oy + 15 * unit);
                path.cubicTo(ox + 6 * unit, oy + 12.5f * unit, ox + 7.5f * unit, oy + 11 * unit, ox + 8.5f * unit, oy + 9.5f * unit);
                path.cubicTo(ox + 9.5f * unit, oy + 11.5f * unit, ox + 10.5f * unit, oy + 12 * unit, ox + 11 * unit, oy + 12 * unit);
                path.cubicTo(ox + 11.5f * unit, oy + 9 * unit, ox + 11 * unit, oy + 6 * unit, ox + 12 * unit, oy + 3 * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_TRASH:
                c.drawLine(ox + 4.5f * unit, oy + 7 * unit, ox + 19.5f * unit, oy + 7 * unit, strokePaint);
                path.moveTo(ox + 9.5f * unit, oy + 7 * unit);
                path.lineTo(ox + 9.5f * unit, oy + 4.5f * unit);
                path.lineTo(ox + 14.5f * unit, oy + 4.5f * unit);
                path.lineTo(ox + 14.5f * unit, oy + 7 * unit);
                path.moveTo(ox + 6.5f * unit, oy + 7 * unit);
                path.lineTo(ox + 7.5f * unit, oy + 19.5f * unit);
                path.lineTo(ox + 16.5f * unit, oy + 19.5f * unit);
                path.lineTo(ox + 17.5f * unit, oy + 7 * unit);
                c.drawPath(path, strokePaint);
                break;

            case ICON_CAMERA:
                path.moveTo(ox + 4 * unit, oy + 8.5f * unit);
                path.lineTo(ox + 7.5f * unit, oy + 8.5f * unit);
                path.lineTo(ox + 9.2f * unit, oy + 6 * unit);
                path.lineTo(ox + 14.8f * unit, oy + 6 * unit);
                path.lineTo(ox + 16.5f * unit, oy + 8.5f * unit);
                path.lineTo(ox + 20 * unit, oy + 8.5f * unit);
                path.lineTo(ox + 20 * unit, oy + 18.5f * unit);
                path.lineTo(ox + 4 * unit, oy + 18.5f * unit);
                path.close();
                c.drawPath(path, strokePaint);
                c.drawCircle(ox + 12 * unit, oy + 13.5f * unit, 3.2f * unit, strokePaint);
                break;
        }
    }
}
