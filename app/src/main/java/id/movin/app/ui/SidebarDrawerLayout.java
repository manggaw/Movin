package id.movin.app.ui;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Native slide-over Sidebar Drawer grouping all feature menus into labeled categories.
 */
public final class SidebarDrawerLayout extends FrameLayout {
    public static final int NAV_DASHBOARD = 0;
    public static final int NAV_PROGRESS = 1;
    public static final int NAV_MANAGE = 2;
    public static final int NAV_PRIORITY = 3;
    public static final int NAV_PROFILE = 4;
    public static final int NAV_BACKUP = 5;
    public static final int NAV_HISTORY = 6;

    public interface NavListener {
        void onNavigate(int navTarget);
    }

    private static final class NavRow {
        final LinearLayout root;
        final View activeIndicator;
        final IconView icon;
        final TextView pill;

        NavRow(LinearLayout root, View activeIndicator, IconView icon, TextView pill) {
            this.root = root;
            this.activeIndicator = activeIndicator;
            this.icon = icon;
            this.pill = pill;
        }
    }

    private final View scrimView;
    private final LinearLayout drawerPanel;
    private final LinearLayout headerBox;
    private final TextView footerText;
    private final AvatarView avatarView;
    private final TextView usernameText;
    private final Map<Integer, NavRow> navRows = new LinkedHashMap<>();
    private final NavListener navListener;

    private boolean isOpen = false;
    private int drawerWidthPx = 0;
    private final int touchSlop;
    private boolean edgeDragging = false;
    private float downX;
    private float downY;

    public SidebarDrawerLayout(Context ctx, View mainContent, NavListener listener) {
        super(ctx);
        this.navListener = listener;
        this.touchSlop = ViewConfiguration.get(ctx).getScaledTouchSlop();

        addView(mainContent, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        scrimView = new View(ctx);
        scrimView.setBackgroundColor(0xBF0D0A0B);
        scrimView.setAlpha(0f);
        scrimView.setVisibility(GONE);
        scrimView.setOnClickListener(v -> closeDrawer());
        addView(scrimView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
        drawerWidthPx = Math.min(Math.round(screenW * 0.84f), Theme.dp(ctx, 315));

        drawerPanel = new LinearLayout(ctx);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        drawerPanel.setBackgroundColor(0xEE15171D);
        drawerPanel.setElevation(Theme.dpf(ctx, 20));
        drawerPanel.setClickable(true);
        drawerPanel.setTranslationX(-drawerWidthPx);

        // Right green accent divider along drawer edge
        FrameLayout drawerWrapper = new FrameLayout(ctx);
        drawerWrapper.addView(drawerPanel, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        View rightBorder = new View(ctx);
        rightBorder.setBackgroundColor(Theme.BORDER_DARK_GREEN);
        drawerWrapper.addView(rightBorder, new LayoutParams(
                Math.max(1, Theme.dp(ctx, 1.2f)), LayoutParams.MATCH_PARENT, Gravity.END));

        // 1. Profile Header
        headerBox = new LinearLayout(ctx);
        headerBox.setOrientation(LinearLayout.HORIZONTAL);
        headerBox.setGravity(Gravity.CENTER_VERTICAL);
        headerBox.setBackground(Theme.sidebarHeaderBackground());
        headerBox.setPadding(Theme.dp(ctx, 16), Theme.dp(ctx, 20), Theme.dp(ctx, 8), Theme.dp(ctx, 20));

        LinearLayout profileTapZone = new LinearLayout(ctx);
        profileTapZone.setOrientation(LinearLayout.HORIZONTAL);
        profileTapZone.setGravity(Gravity.CENTER_VERTICAL);
        profileTapZone.setBackground(Theme.ripple(0x00000000, 0, 0, Theme.dpf(ctx, 12), Theme.RIPPLE_ACCENT));
        profileTapZone.setOnClickListener(v -> {
            closeDrawer();
            if (navListener != null) navListener.onNavigate(NAV_PROFILE);
        });

        avatarView = new AvatarView(ctx);
        int avSz = Theme.dp(ctx, 50);
        profileTapZone.addView(avatarView, new LinearLayout.LayoutParams(avSz, avSz));

        LinearLayout userCol = new LinearLayout(ctx);
        userCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams userLp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        userLp.leftMargin = Theme.dp(ctx, 12);
        userCol.setLayoutParams(userLp);

        usernameText = new TextView(ctx);
        usernameText.setTextColor(Theme.TEXT_PRIMARY);
        usernameText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        usernameText.setTypeface(Theme.fontHeadingItalic(ctx));
        usernameText.setSingleLine(true);
        usernameText.setEllipsize(TextUtils.TruncateAt.END);
        userCol.addView(usernameText);

        LinearLayout badgeRow = new LinearLayout(ctx);
        badgeRow.setOrientation(LinearLayout.HORIZONTAL);
        badgeRow.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(ctx);
        int dotSz = Theme.dp(ctx, 7);
        dot.setBackground(Theme.roundedBox(Theme.ACCENT_BRIGHT, 0, 0, dotSz / 2f));
        badgeRow.addView(dot, new LinearLayout.LayoutParams(dotSz, dotSz));

        TextView champTv = new TextView(ctx);
        champTv.setText("  The Champ!");
        champTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        champTv.setTypeface(Theme.fontBodySemi(ctx));
        champTv.setTextColor(Theme.TEXT_SECONDARY);
        badgeRow.addView(champTv);
        userCol.addView(badgeRow);

        profileTapZone.addView(userCol);
        headerBox.addView(profileTapZone, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout closeBtn = new FrameLayout(ctx);
        int cSz = Theme.dp(ctx, 48);
        closeBtn.setLayoutParams(new LinearLayout.LayoutParams(cSz, cSz));
        closeBtn.setBackground(Theme.ripple(0x00000000, 0, 0, Theme.dpf(ctx, 12), Theme.RIPPLE_ACCENT));
        closeBtn.setContentDescription("Tutup sidebar");
        IconView closeIcon = new IconView(ctx, IconView.ICON_CLOSE, Theme.TEXT_SECONDARY);
        int icSz = Theme.dp(ctx, 22);
        closeBtn.addView(closeIcon, new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
        closeBtn.setOnClickListener(v -> closeDrawer());
        headerBox.addView(closeBtn);

        drawerPanel.addView(headerBox, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        View dividerTop = new View(ctx);
        dividerTop.setBackgroundColor(Theme.BORDER_DARK);
        drawerPanel.addView(dividerTop, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(ctx, 1))));

        // 2. Grouped Navigation Scroll Area
        ScrollView navScroll = new ScrollView(ctx);
        navScroll.setVerticalScrollBarEnabled(false);
        LinearLayout navList = new LinearLayout(ctx);
        navList.setOrientation(LinearLayout.VERTICAL);
        int navPad = Theme.dp(ctx, 12);
        navList.setPadding(navPad, Theme.dp(ctx, 8), navPad, Theme.dp(ctx, 16));

        addGroupLabel(ctx, navList, "LATIHAN");
        addNavItem(ctx, navList, NAV_DASHBOARD, IconView.ICON_HOME,
                "Dashboard", "Target & ceklis latihan hari ini", true);
        addNavItem(ctx, navList, NAV_PROGRESS, IconView.ICON_CHART,
                "Progres Latihan", "Grafik garis, streak & rekor", true);
        addNavItem(ctx, navList, NAV_HISTORY, IconView.ICON_CLOCK,
                "Riwayat Latihan", "Daftar harian dilakukan & terlewat", true);

        addGroupLabel(ctx, navList, "PROGRAM OLAHRAGA");
        addNavItem(ctx, navList, NAV_MANAGE, IconView.ICON_DUMBBELL,
                "Kelola Latihan", "Tambah, ubah & hapus latihan", true);
        addNavItem(ctx, navList, NAV_PRIORITY, IconView.ICON_SORT,
                "Urutan Latihan", "Seret urutan sesi #1 – #N", false);

        addGroupLabel(ctx, navList, "PENGATURAN & DATA");
        addNavItem(ctx, navList, NAV_PROFILE, IconView.ICON_USER,
                "Profil Pengguna", "Foto profil & nama panggilan", false);
        addNavItem(ctx, navList, NAV_BACKUP, IconView.ICON_BACKUP,
                "Backup Lokal", "Simpan / pulihkan file .json", false);

        navScroll.addView(navList, new ScrollView.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        drawerPanel.addView(navScroll, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, 0, 1f));

        // 3. Footer ("Movin' v1.1")
        View dividerBot = new View(ctx);
        dividerBot.setBackgroundColor(Theme.BORDER_DARK);
        drawerPanel.addView(dividerBot, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(ctx, 1))));

        footerText = new TextView(ctx);
        footerText.setText("Movin' v1.1");
        footerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        footerText.setTypeface(Theme.fontBodySemi(ctx));
        footerText.setTextColor(Theme.TEXT_MUTED);
        footerText.setPadding(Theme.dp(ctx, 16), Theme.dp(ctx, 14), Theme.dp(ctx, 16), Theme.dp(ctx, 16));
        drawerPanel.addView(footerText);

        // Attach wrapper as sliding panel
        drawerPanel.setTranslationX(0f);
        drawerWrapper.setTranslationX(-drawerWidthPx);
        drawerWrapper.setElevation(Theme.dpf(ctx, 20));
        addView(drawerWrapper, new LayoutParams(drawerWidthPx, LayoutParams.MATCH_PARENT, Gravity.START));

        this.slidingView = drawerWrapper;
    }

    private final View slidingView;

    public void applySystemInsets(int topInset, int bottomInset) {
        Context ctx = getContext();
        headerBox.setPadding(
                Theme.dp(ctx, 16),
                Theme.dp(ctx, 18) + topInset,
                Theme.dp(ctx, 8),
                Theme.dp(ctx, 18));
        footerText.setPadding(
                Theme.dp(ctx, 16),
                Theme.dp(ctx, 14),
                Theme.dp(ctx, 16),
                Theme.dp(ctx, 16) + bottomInset);
    }

    private void addGroupLabel(Context ctx, LinearLayout parent, String title) {
        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Theme.fontHeading(ctx));
        tv.setLetterSpacing(0.11f);
        tv.setTextColor(Theme.ACCENT_BRIGHT);
        tv.setPadding(Theme.dp(ctx, 10), Theme.dp(ctx, 16), Theme.dp(ctx, 10), Theme.dp(ctx, 6));
        parent.addView(tv);
    }

    private void addNavItem(Context ctx, LinearLayout parent, int navId, int iconType,
                            String title, String subtitle, boolean hasPill) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Theme.dp(ctx, 56));
        row.setPadding(Theme.dp(ctx, 6), Theme.dp(ctx, 8), Theme.dp(ctx, 12), Theme.dp(ctx, 8));

        View indicator = new View(ctx);
        int indW = Theme.dp(ctx, 4);
        int indH = Theme.dp(ctx, 28);
        indicator.setBackground(Theme.roundedBox(Theme.ACCENT_BRIGHT, 0, 0, indW / 2f));
        indicator.setVisibility(INVISIBLE);
        row.addView(indicator, new LinearLayout.LayoutParams(indW, indH));

        IconView icon = new IconView(ctx, iconType, Theme.TEXT_SECONDARY);
        int icSz = Theme.dp(ctx, 22);
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(icSz, icSz);
        icLp.leftMargin = Theme.dp(ctx, 10);
        row.addView(icon, icLp);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        tLp.leftMargin = Theme.dp(ctx, 12);
        textCol.setLayoutParams(tLp);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        titleTv.setTypeface(Theme.fontBodyBold(ctx));
        titleTv.setTextColor(Theme.TEXT_PRIMARY);
        textCol.addView(titleTv);

        TextView subTv = new TextView(ctx);
        subTv.setText(subtitle);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        subTv.setTypeface(Theme.fontBody(ctx));
        subTv.setTextColor(Theme.TEXT_MUTED);
        textCol.addView(subTv);
        row.addView(textCol);

        TextView pill = null;
        if (hasPill) {
            pill = new TextView(ctx);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            pill.setTypeface(Theme.fontStat(ctx));
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(Theme.dp(ctx, 9), Theme.dp(ctx, 2), Theme.dp(ctx, 9), Theme.dp(ctx, 2));
            row.addView(pill, new LinearLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        }

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = Theme.dp(ctx, 3);
        parent.addView(row, rowLp);

        row.setOnClickListener(v -> {
            closeDrawer();
            if (navListener != null) navListener.onNavigate(navId);
        });

        navRows.put(navId, new NavRow(row, indicator, icon, pill));
    }

    public void bindState(String username, Bitmap avatarBitmap, int activeNav, int doneCount, int totalCount,
                          int streakDays, int totalLogs, int totalExercises) {
        avatarView.bind(username, avatarBitmap);
        usernameText.setText(username);

        Context ctx = getContext();
        for (Map.Entry<Integer, NavRow> entry : navRows.entrySet()) {
            boolean active = entry.getKey() == activeNav;
            NavRow nr = entry.getValue();
            nr.activeIndicator.setVisibility(active ? VISIBLE : INVISIBLE);
            nr.icon.setColor(active ? Theme.ACCENT_BRIGHT : Theme.TEXT_SECONDARY);
            nr.root.setBackground(Theme.ripple(
                    active ? Theme.BG_ACCENT_SOFT : 0x00000000,
                    0, 0, Theme.dpf(ctx, 14), Theme.RIPPLE_ACCENT));

            if (nr.pill != null) {
                if (entry.getKey() == NAV_DASHBOARD) {
                    nr.pill.setText(doneCount + "/" + totalCount);
                } else if (entry.getKey() == NAV_PROGRESS) {
                    nr.pill.setText(streakDays + "h");
                } else if (entry.getKey() == NAV_HISTORY) {
                    nr.pill.setText(String.valueOf(totalLogs));
                } else if (entry.getKey() == NAV_MANAGE) {
                    nr.pill.setText(String.valueOf(totalExercises));
                }
                nr.pill.setTextColor(active ? Theme.TEXT_ON_ACCENT : Theme.TEXT_SECONDARY);
                nr.pill.setBackground(Theme.roundedBox(
                        active ? Theme.ACCENT_BRIGHT : Theme.BG_ELEVATED,
                        0, 0, Theme.dpf(ctx, 999)));
            }
        }
    }

    public boolean isDrawerOpen() {
        return isOpen;
    }

    public void openDrawer() {
        isOpen = true;
        scrimView.setVisibility(VISIBLE);
        animateTo(0f, 1f);
    }

    public void closeDrawer() {
        if (!isOpen && slidingView.getTranslationX() <= -drawerWidthPx + 1f) return;
        isOpen = false;
        animateTo(-drawerWidthPx, 0f);
    }

    private void animateTo(float targetX, float targetAlpha) {
        ObjectAnimator tx = ObjectAnimator.ofFloat(slidingView, View.TRANSLATION_X, targetX);
        tx.setDuration(220);
        tx.setInterpolator(new DecelerateInterpolator());
        tx.start();

        scrimView.animate()
                .alpha(targetAlpha)
                .setDuration(220)
                .withEndAction(() -> {
                    if (!isOpen) scrimView.setVisibility(GONE);
                })
                .start();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = ev.getX();
            downY = ev.getY();
            edgeDragging = false;
        } else if (action == MotionEvent.ACTION_MOVE) {
            float dx = ev.getX() - downX;
            float dy = Math.abs(ev.getY() - downY);
            if (!isOpen && downX < Theme.dp(getContext(), 22) && dx > touchSlop && dx > dy * 1.3f) {
                edgeDragging = true;
                scrimView.setVisibility(VISIBLE);
                return true;
            }
            if (isOpen && dx < -touchSlop && Math.abs(dx) > dy * 1.3f) {
                edgeDragging = true;
                return true;
            }
        }
        return super.onInterceptTouchEvent(ev);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!edgeDragging) return super.onTouchEvent(ev);
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            float dx = ev.getX() - downX;
            float base = isOpen ? 0f : -drawerWidthPx;
            float nextX = Math.max(-drawerWidthPx, Math.min(0f, base + dx));
            slidingView.setTranslationX(nextX);
            float progress = 1f + (nextX / drawerWidthPx);
            scrimView.setAlpha(Math.max(0f, Math.min(1f, progress)));
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            edgeDragging = false;
            float progress = 1f + (slidingView.getTranslationX() / drawerWidthPx);
            if (progress > 0.42f) {
                openDrawer();
            } else {
                isOpen = true;
                closeDrawer();
            }
            return true;
        }
        return super.onTouchEvent(ev);
    }
}
