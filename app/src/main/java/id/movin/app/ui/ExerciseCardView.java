package id.movin.app.ui;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import id.movin.app.model.ExerciseItem;
import id.movin.app.model.WorkoutLog;

/**
 * Native card row representing a single exercise in Dashboard, Manage, or Priority mode.
 */
public final class ExerciseCardView extends LinearLayout {
    public static final int MODE_DASHBOARD = 0;
    public static final int MODE_MANAGE = 1;
    public static final int MODE_PRIORITY = 2;

    public interface CardListener {
        void onToggleDone(String id);
        void onLogClick(String id);
        void onEdit(String id);
        void onDelete(String id);
        void onMoveStep(String id, int delta);
    }

    private final ExerciseItem item;
    private final int mode;
    private final boolean doneToday;

    private final TextView titleView;
    private final TextView rankBadge;
    private FrameLayout dragHandle;
    private FrameLayout upBtn;
    private FrameLayout downBtn;
    private IconView upIcon;
    private IconView downIcon;
    private boolean placeholderMode = false;

    public ExerciseCardView(Context ctx, ExerciseItem item, WorkoutLog todayLog, int rank, int total,
                            int mode, boolean allowDrag, CardListener listener) {
        this(ctx, item, todayLog, rank, total, mode, allowDrag, mode == MODE_PRIORITY, listener);
    }

    public ExerciseCardView(Context ctx, ExerciseItem item, WorkoutLog todayLog, int rank, int total,
                            int mode, boolean allowDrag, boolean showDayBadge, CardListener listener) {
        super(ctx);
        this.item = item;
        this.mode = mode;
        this.doneToday = todayLog != null;

        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(Theme.dp(ctx, 72));
        int padV = Theme.dp(ctx, 10);
        int padL = Theme.dp(ctx, mode == MODE_DASHBOARD ? 6 : 14);
        int padR = Theme.dp(ctx, allowDrag ? 4 : 12);
        setPadding(padL, padV, padR, padV);
        applyNormalBackground();

        // Left checkbox in Dashboard mode
        if (mode == MODE_DASHBOARD) {
            FrameLayout checkHit = new FrameLayout(ctx);
            int hit = Theme.dp(ctx, 48);
            checkHit.setLayoutParams(new LayoutParams(hit, hit));
            checkHit.setBackground(Theme.ripple(0x00000000, 0, 0, Theme.dpf(ctx, 12), Theme.RIPPLE_ACCENT));

            FrameLayout box = new FrameLayout(ctx);
            int boxSz = Theme.dp(ctx, 26);
            FrameLayout.LayoutParams boxLp = new FrameLayout.LayoutParams(boxSz, boxSz, Gravity.CENTER);
            box.setLayoutParams(boxLp);
            if (doneToday) {
                box.setBackground(Theme.roundedBox(Theme.ACCENT_BRIGHT, Theme.ACCENT_BRIGHT,
                        Math.max(1, Theme.dp(ctx, 1.5f)), Theme.dpf(ctx, 8)));
                IconView checkIcon = new IconView(ctx, IconView.ICON_CHECK, Theme.TEXT_ON_ACCENT);
                int icSz = Theme.dp(ctx, 17);
                box.addView(checkIcon, new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
            } else {
                box.setBackground(Theme.roundedBox(Theme.BG_VOID, Theme.ACCENT_PRIMARY,
                        Math.max(2, Theme.dp(ctx, 2f)), Theme.dpf(ctx, 8)));
            }
            checkHit.addView(box);
            checkHit.setContentDescription("Tandai selesai: " + item.name);
            checkHit.setOnClickListener(v -> {
                if (listener != null) listener.onToggleDone(item.id);
            });
            addView(checkHit);
        }

        // Center column
        LinearLayout center = new LinearLayout(ctx);
        center.setOrientation(VERTICAL);
        LayoutParams centerLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        centerLp.leftMargin = Theme.dp(ctx, mode == MODE_DASHBOARD ? 4 : 0);
        centerLp.rightMargin = Theme.dp(ctx, 6);
        center.setLayoutParams(centerLp);

        titleView = new TextView(ctx);
        titleView.setText(item.name);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        titleView.setTypeface(Theme.fontBodyBold(ctx));
        if (doneToday && mode == MODE_DASHBOARD) {
            titleView.setTextColor(Theme.TEXT_SECONDARY);
        } else {
            titleView.setTextColor(Theme.TEXT_PRIMARY);
        }
        center.addView(titleView);

        LinearLayout metaRow = new LinearLayout(ctx);
        metaRow.setOrientation(HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams metaLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        metaLp.topMargin = Theme.dp(ctx, 5);
        metaRow.setLayoutParams(metaLp);

        rankBadge = new TextView(ctx);
        rankBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        rankBadge.setTypeface(Theme.fontStat(ctx));
        rankBadge.setLetterSpacing(0.03f);
        rankBadge.setPadding(Theme.dp(ctx, 9), Theme.dp(ctx, 2), Theme.dp(ctx, 9), Theme.dp(ctx, 2));
        metaRow.addView(rankBadge);

        if (showDayBadge && item.day != null && !item.day.isEmpty()) {
            TextView dayTv = new TextView(ctx);
            dayTv.setText(item.day);
            dayTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            dayTv.setTypeface(Theme.fontBodyBold(ctx));
            dayTv.setTextColor(Theme.ACCENT_BRIGHT);
            dayTv.setPadding(Theme.dp(ctx, 8), Theme.dp(ctx, 2), Theme.dp(ctx, 8), Theme.dp(ctx, 2));
            dayTv.setBackground(Theme.roundedBox(Theme.BG_ACCENT_SOFT, Theme.BORDER_DARK_GREEN,
                    Math.max(1, Theme.dp(ctx, 1)), Theme.dpf(ctx, 999)));
            LayoutParams dayLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            dayLp.leftMargin = Theme.dp(ctx, 6);
            metaRow.addView(dayTv, dayLp);
        }

        TextView catTv = new TextView(ctx);
        catTv.setText(item.category);
        catTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        catTv.setTypeface(Theme.fontBodySemi(ctx));
        catTv.setTextColor(Theme.TEXT_SECONDARY);
        catTv.setPadding(Theme.dp(ctx, 9), Theme.dp(ctx, 2), Theme.dp(ctx, 9), Theme.dp(ctx, 2));
        catTv.setBackground(Theme.roundedBox(Theme.BG_ELEVATED, Theme.BORDER_DARK,
                Math.max(1, Theme.dp(ctx, 1)), Theme.dpf(ctx, 999)));
        LayoutParams catLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        catLp.leftMargin = Theme.dp(ctx, 6);
        metaRow.addView(catTv, catLp);

        if (mode == MODE_DASHBOARD && !item.session.isEmpty()) {
            TextView sessTv = new TextView(ctx);
            sessTv.setText(item.session);
            sessTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            sessTv.setTypeface(Theme.fontBody(ctx));
            sessTv.setTextColor(Theme.TEXT_MUTED);
            LayoutParams sLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            sLp.leftMargin = Theme.dp(ctx, 8);
            metaRow.addView(sessTv, sLp);
        }
        center.addView(metaRow);

        TextView detailTv = new TextView(ctx);
        detailTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LayoutParams dLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        dLp.topMargin = Theme.dp(ctx, 5);
        detailTv.setLayoutParams(dLp);
        if (mode == MODE_DASHBOARD) {
            if (doneToday) {
                detailTv.setText("Tercatat: " + todayLog.getResultSummary());
                detailTv.setTextColor(Theme.ACCENT_BRIGHT);
                detailTv.setTypeface(Theme.fontBodySemi(ctx));
            } else {
                detailTv.setText("Target: " + item.getTargetSummary() + "  •  Catat →");
                detailTv.setTextColor(Theme.TEXT_SECONDARY);
                detailTv.setTypeface(Theme.fontBody(ctx));
            }
            center.setOnClickListener(v -> {
                if (listener != null) listener.onLogClick(item.id);
            });
        } else {
            String s = item.getTargetSummary();
            if (!item.session.isEmpty()) s += " • " + item.session;
            detailTv.setText(s);
            detailTv.setTextColor(Theme.TEXT_SECONDARY);
            detailTv.setTypeface(Theme.fontBody(ctx));
        }
        center.addView(detailTv);
        addView(center);

        // Right controls based on mode
        if (mode == MODE_MANAGE) {
            TextView editBtn = makeSmallButton(ctx, "Ubah", Theme.TEXT_PRIMARY,
                    Theme.ripple(Theme.BG_ELEVATED, Theme.BORDER_DARK,
                            Math.max(1, Theme.dp(ctx, 1)), Theme.dpf(ctx, 12), Theme.RIPPLE_ACCENT));
            editBtn.setOnClickListener(v -> {
                if (listener != null) listener.onEdit(item.id);
            });
            LayoutParams eLp = new LayoutParams(LayoutParams.WRAP_CONTENT, Theme.dp(ctx, 44));
            eLp.rightMargin = Theme.dp(ctx, 6);
            addView(editBtn, eLp);

            TextView delBtn = makeSmallButton(ctx, "Hapus", Theme.ACCENT_BRIGHT,
                    Theme.ripple(Theme.BG_SUBTLE_SOFT, Theme.ACCENT_PRIMARY,
                            Math.max(1, Theme.dp(ctx, 1)), Theme.dpf(ctx, 12), Theme.RIPPLE_ACCENT));
            delBtn.setOnClickListener(v -> {
                if (listener != null) listener.onDelete(item.id);
            });
            addView(delBtn, new LayoutParams(LayoutParams.WRAP_CONTENT, Theme.dp(ctx, 44)));
        } else if (mode == MODE_PRIORITY) {
            upIcon = new IconView(ctx, IconView.ICON_UP, Theme.TEXT_SECONDARY);
            upBtn = makeStepButton(ctx, upIcon, "Naikkan urutan", () -> {
                if (listener != null) listener.onMoveStep(item.id, -1);
            });
            addView(upBtn);

            downIcon = new IconView(ctx, IconView.ICON_DOWN, Theme.TEXT_SECONDARY);
            downBtn = makeStepButton(ctx, downIcon, "Turunkan urutan", () -> {
                if (listener != null) listener.onMoveStep(item.id, 1);
            });
            addView(downBtn);
        }

        if (allowDrag && (mode == MODE_DASHBOARD || mode == MODE_PRIORITY)) {
            dragHandle = new FrameLayout(ctx);
            int hw = Theme.dp(ctx, 48);
            dragHandle.setLayoutParams(new LayoutParams(hw, hw));
            dragHandle.setContentDescription("Seret untuk mengurutkan latihan");
            IconView grip = new IconView(ctx, IconView.ICON_GRIP, Theme.TEXT_SECONDARY);
            int gSz = Theme.dp(ctx, 24);
            dragHandle.addView(grip, new FrameLayout.LayoutParams(gSz, gSz, Gravity.CENTER));
            addView(dragHandle);
        }

        updateRank(rank, total);
    }

    private TextView makeSmallButton(Context ctx, String label, int color, android.graphics.drawable.Drawable bg) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Theme.fontBodyBold(ctx));
        tv.setTextColor(color);
        tv.setGravity(Gravity.CENTER);
        tv.setMinHeight(Theme.dp(ctx, 44));
        tv.setPadding(Theme.dp(ctx, 12), 0, Theme.dp(ctx, 12), 0);
        tv.setBackground(bg);
        return tv;
    }

    private FrameLayout makeStepButton(Context ctx, IconView icon, String desc, Runnable onClick) {
        FrameLayout frame = new FrameLayout(ctx);
        int w = Theme.dp(ctx, 38);
        int h = Theme.dp(ctx, 46);
        frame.setLayoutParams(new LayoutParams(w, h));
        frame.setContentDescription(desc);
        frame.setBackground(Theme.ripple(0x00000000, 0, 0, Theme.dpf(ctx, 10), Theme.RIPPLE_ACCENT));
        int icSz = Theme.dp(ctx, 20);
        frame.addView(icon, new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
        frame.setOnClickListener(v -> onClick.run());
        return frame;
    }

    public String getExerciseId() {
        return item.id;
    }

    public View getDragHandleView() {
        return dragHandle;
    }

    public void updateRank(int rank, int total) {
        Context ctx = getContext();
        if (mode == MODE_PRIORITY && rank == 1) {
            rankBadge.setText("PRIORITAS #1");
        } else {
            rankBadge.setText("#" + rank);
        }
        if (rank == 1) {
            rankBadge.setTextColor(Theme.TEXT_ON_ACCENT);
            rankBadge.setBackground(Theme.roundedBox(Theme.ACCENT_BRIGHT, Theme.ACCENT_BRIGHT,
                    Math.max(1, Theme.dp(ctx, 1)), Theme.dpf(ctx, 999)));
        } else {
            rankBadge.setTextColor(Theme.ACCENT_BRIGHT);
            rankBadge.setBackground(Theme.roundedBox(Theme.BG_SUBTLE_SOFT, Theme.ACCENT_PRIMARY,
                    Math.max(1, Theme.dp(ctx, 1)), Theme.dpf(ctx, 999)));
        }

        if (upBtn != null && upIcon != null) {
            boolean canUp = rank > 1;
            upBtn.setEnabled(canUp);
            upIcon.setColor(canUp ? Theme.TEXT_SECONDARY : 0x447D808D);
        }
        if (downBtn != null && downIcon != null) {
            boolean canDown = rank < total;
            downBtn.setEnabled(canDown);
            downIcon.setColor(canDown ? Theme.TEXT_SECONDARY : 0x447D808D);
        }
    }

    public void setPlaceholderMode(boolean placeholder) {
        if (this.placeholderMode == placeholder) return;
        this.placeholderMode = placeholder;
        Context ctx = getContext();
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).setVisibility(placeholder ? INVISIBLE : VISIBLE);
        }
        if (placeholder) {
            setBackground(Theme.dashedBox(
                    0x2272B01D,
                    Theme.BORDER_ACCENT,
                    Math.max(2, Theme.dp(ctx, 1.5f)),
                    Theme.dpf(ctx, 6),
                    Theme.dpf(ctx, 4),
                    Theme.dpf(ctx, 16)
            ));
        } else {
            applyNormalBackground();
        }
    }

    private void applyNormalBackground() {
        Context ctx = getContext();
        boolean dim = doneToday && mode == MODE_DASHBOARD;
        setBackground(Theme.roundedBox(
                dim ? Theme.BG_CARD_DONE : Theme.BG_SURFACE,
                dim ? Theme.BORDER_DONE : Theme.BORDER_DARK,
                Math.max(1, Theme.dp(ctx, 1)),
                Theme.dpf(ctx, 16)
        ));
    }
}
