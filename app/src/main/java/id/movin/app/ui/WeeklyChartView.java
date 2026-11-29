package id.movin.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import id.movin.app.util.WorkoutLogic;
import java.util.ArrayList;
import java.util.List;

/**
 * Native Canvas 7-day line chart with soft area gradient and data nodes.
 */
public final class WeeklyChartView extends View {
    private final List<WorkoutLogic.DayStat> stats = new ArrayList<>();
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint areaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint countPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path areaPath = new Path();

    public WeeklyChartView(Context ctx) {
        super(ctx);
        gridPaint.setColor(Theme.BORDER_DARK);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(Math.max(1f, Theme.dpf(ctx, 1f)));

        areaPaint.setStyle(Paint.Style.FILL);

        glowLinePaint.setColor(0x4272B01D);
        glowLinePaint.setStyle(Paint.Style.STROKE);
        glowLinePaint.setStrokeWidth(Theme.dpf(ctx, 6.5f));
        glowLinePaint.setStrokeCap(Paint.Cap.ROUND);
        glowLinePaint.setStrokeJoin(Paint.Join.ROUND);

        linePaint.setColor(Theme.ACCENT_BRIGHT);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Theme.dpf(ctx, 2.8f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        haloPaint.setColor(0x3872B01D);
        haloPaint.setStyle(Paint.Style.FILL);

        nodeOuterPaint.setStyle(Paint.Style.FILL);
        nodeInnerPaint.setStyle(Paint.Style.FILL);

        countPaint.setColor(Theme.TEXT_PRIMARY);
        countPaint.setTextAlign(Paint.Align.CENTER);
        countPaint.setTypeface(Typeface.DEFAULT_BOLD);
        countPaint.setTextSize(Theme.dpf(ctx, 11.5f));

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(Theme.dpf(ctx, 12f));
    }

    public void setStats(List<WorkoutLogic.DayStat> newStats) {
        stats.clear();
        if (newStats != null) stats.addAll(newStats);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int h = Theme.dp(getContext(), 178);
        setMeasuredDimension(resolveSize(Theme.dp(getContext(), 220), widthMeasureSpec), h);
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int n = stats.size();
        if (n == 0) return;
        Context ctx = getContext();
        float w = getWidth();
        float h = getHeight();
        float labelH = Theme.dpf(ctx, 26f);
        float topPad = Theme.dpf(ctx, 26f);
        float chartTop = topPad;
        float chartBottom = h - labelH;
        float chartH = Math.max(1f, chartBottom - chartTop);

        int max = 1;
        for (WorkoutLogic.DayStat s : stats) {
            if (s.count > max) max = s.count;
        }

        // Horizontal reference grid lines
        c.drawLine(0, chartBottom, w, chartBottom, gridPaint);
        c.drawLine(0, chartTop + chartH * 0.5f, w, chartTop + chartH * 0.5f, gridPaint);
        c.drawLine(0, chartTop, w, chartTop, gridPaint);

        float slot = w / n;
        float[] xs = new float[n];
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) {
            WorkoutLogic.DayStat s = stats.get(i);
            xs[i] = slot * i + slot * 0.5f;
            float ratio = s.count <= 0 ? 0f : (s.count / (float) max);
            ys[i] = chartBottom - (chartH * ratio);
        }

        linePath.reset();
        areaPath.reset();
        linePath.moveTo(xs[0], ys[0]);
        areaPath.moveTo(xs[0], chartBottom);
        areaPath.lineTo(xs[0], ys[0]);
        for (int i = 1; i < n; i++) {
            linePath.lineTo(xs[i], ys[i]);
            areaPath.lineTo(xs[i], ys[i]);
        }
        areaPath.lineTo(xs[n - 1], chartBottom);
        areaPath.close();

        areaPaint.setShader(new LinearGradient(
                0, chartTop, 0, chartBottom,
                0x6672B01D, 0x000D0A0B, Shader.TileMode.CLAMP));
        c.drawPath(areaPath, areaPaint);
        areaPaint.setShader(null);

        c.drawPath(linePath, glowLinePaint);
        c.drawPath(linePath, linePaint);

        float rHalo = Theme.dpf(ctx, 8.5f);
        float rOuter = Theme.dpf(ctx, 4.8f);
        float rInner = Theme.dpf(ctx, 2.2f);

        for (int i = 0; i < n; i++) {
            WorkoutLogic.DayStat s = stats.get(i);
            float cx = xs[i];
            float cy = ys[i];

            if (s.isToday || s.count > 0) {
                c.drawCircle(cx, cy, s.isToday ? rHalo : rHalo * 0.75f, haloPaint);
            }
            nodeOuterPaint.setColor(s.count > 0 ? Theme.ACCENT_BRIGHT : Theme.SLATE);
            c.drawCircle(cx, cy, rOuter, nodeOuterPaint);

            nodeInnerPaint.setColor(s.count > 0 ? Theme.LIGHT : Theme.BG_VOID);
            c.drawCircle(cx, cy, rInner, nodeInnerPaint);

            if (s.count > 0) {
                c.drawText(String.valueOf(s.count), cx, cy - Theme.dpf(ctx, 8f), countPaint);
            }

            labelPaint.setColor(s.isToday ? Theme.ACCENT_BRIGHT : Theme.TEXT_SECONDARY);
            labelPaint.setTypeface(s.isToday ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            c.drawText(s.shortDayLabel, cx, h - Theme.dpf(ctx, 6f), labelPaint);
        }
    }
}
