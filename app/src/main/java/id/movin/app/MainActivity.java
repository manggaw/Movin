package id.movin.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import id.movin.app.data.WorkoutRepository;
import id.movin.app.model.ExerciseItem;
import id.movin.app.model.WorkoutLog;
import id.movin.app.ui.AnimatedGradientBgView;
import id.movin.app.ui.AvatarView;
import id.movin.app.ui.BurningCatStreakView;
import id.movin.app.ui.DragReorderListView;
import id.movin.app.ui.ExerciseCardView;
import id.movin.app.ui.IconView;
import id.movin.app.ui.SidebarDrawerLayout;
import id.movin.app.ui.Theme;
import id.movin.app.ui.WeeklyChartView;
import id.movin.app.util.WorkoutLogic;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Main native Android Activity for Movin' v1.1 exercise tracker (100% offline, zero WebView/HTML).
 */
public final class MainActivity extends Activity {
    private static final int REQ_EXPORT_JSON = 1001;
    private static final int REQ_IMPORT_JSON = 1002;
    private static final int REQ_PICK_AVATAR = 1003;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODO = 1;
    private static final int FILTER_DONE = 2;
    private static final String[] FILTER_LABELS = {
            "Semua", "Belum", "Selesai", "Kekuatan", "Kardio", "Core", "Fleksibilitas"
    };

    private WorkoutRepository repo;
    private AnimatedGradientBgView gradientBg;
    private float lastTouchY = 0f;
    private SidebarDrawerLayout drawerLayout;
    private FrameLayout screenContainer;
    private TextView topbarTitle;
    private LinearLayout topbarDateBox;
    private TextView topbarDayTv;
    private TextView topbarDateTv;

    // Undo snackbar
    private LinearLayout snackbarView;
    private TextView snackbarText;
    private TextView snackbarAction;
    private Runnable snackbarCallback;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideSnackbarTask = () -> {
        if (snackbarView != null) snackbarView.setVisibility(View.GONE);
        snackbarCallback = null;
    };

    // Clock tick refresh (updates greeting & midnight rollover)
    private final Runnable minuteRefreshTask = new Runnable() {
        @Override
        public void run() {
            refreshHeaderAndGreetingOnly();
            mainHandler.postDelayed(this, 60_000L);
        }
    };

    private int activeNav = SidebarDrawerLayout.NAV_DASHBOARD;
    private int dashboardFilter = FILTER_ALL;

    // Dashboard views
    private DragReorderListView dashboardDragList;
    private AvatarView heroAvatar;
    private TextView heroGreetingTime;
    private TextView heroUsername;
    private TextView heroMotivation;
    private TextView progressLabel;
    private TextView progressPercent;
    private FrameLayout progressTrack;
    private View progressFill;
    private TextView kpiWeekValue;
    private TextView kpiTotalValue;
    private final List<TextView> weekDots = new ArrayList<>();
    private TextView streakMainValue;
    private TextView streakSubText;
    private BurningCatStreakView burningCatView;
    private final List<TextView> filterChips = new ArrayList<>();
    private TextView dashboardHint;
    private LinearLayout dashboardEmptyBox;
    private TextView dashboardEmptyText;
    private TextView dashboardEmptyBtn;

    // Progress screen views
    private ScrollView progressView;
    private LinearLayout progressCol;

    // Manage screen views
    private ScrollView manageView;
    private TextView formTitle;
    private EditText inputExName;
    private TextView exErrorText;
    private String selectedCategory = WorkoutLogic.CATEGORIES.get(0);
    private final List<TextView> categoryChips = new ArrayList<>();
    private String selectedType = ExerciseItem.TYPE_SETS_REPS;
    private final List<TextView> typeChips = new ArrayList<>();
    private LinearLayout setsRepsBox;
    private LinearLayout durationBox;
    private EditText inputSets;
    private EditText inputReps;
    private EditText inputWeight;
    private EditText inputDuration;
    private EditText inputDistance;
    private String selectedSession = "";
    private final List<TextView> sessionChips = new ArrayList<>();
    private boolean placeAtTop = false;
    private TextView placeLabel;
    private LinearLayout placeRow;
    private TextView chipPlaceBottom;
    private TextView chipPlaceTop;
    private TextView submitBtn;
    private TextView cancelEditBtn;
    private String editingId = null;
    private LinearLayout manageListContainer;
    private TextView manageEmptyText;
    private LinearLayout manageBulkBox;

    // Priority screen views
    private DragReorderListView priorityDragList;
    private LinearLayout priorityEmptyBox;

    // Profile (Avatar & Username) views
    private ScrollView profileView;
    private AvatarView profileAvatarView;
    private TextView btnRemoveAvatar;
    private TextView profilePreviewText;
    private EditText inputUsername;
    private TextView usernameCounter;
    private TextView usernameErrorText;

    // Backup screen views
    private ScrollView backupView;
    private TextView backupStatsText;

    private final ExerciseCardView.CardListener cardListener = new ExerciseCardView.CardListener() {
        @Override
        public void onToggleDone(String id) {
            ExerciseItem ex = repo.getExerciseById(id);
            if (ex == null) return;
            getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (repo.getTodayLogForExercise(id) != null) {
                final WorkoutRepository.DeletedLogs removed = repo.unlogToday(id);
                renderActiveScreen();
                showSnackbar("Catatan " + ex.name + " dibatalkan", "URUNGKAN", () -> {
                    repo.restoreLogs(removed);
                    renderActiveScreen();
                });
            } else {
                try {
                    WorkoutRepository.LogResult res = repo.quickCompleteToday(id);
                    renderActiveScreen();
                    showSnackbar(res.isPersonalRecord
                            ? "REKOR BARU! " + ex.name + " tercatat"
                            : ex.name + " selesai sesuai target", null, null);
                } catch (IllegalArgumentException e) {
                    showSnackbar(e.getMessage(), null, null);
                }
            }
        }

        @Override
        public void onLogClick(String id) {
            ExerciseItem ex = repo.getExerciseById(id);
            if (ex != null) showLogWorkoutDialog(ex);
        }

        @Override
        public void onEdit(String id) {
            ExerciseItem ex = repo.getExerciseById(id);
            if (ex != null) startEditExercise(ex);
        }

        @Override
        public void onDelete(String id) {
            final WorkoutRepository.DeletedExercise deleted = repo.deleteExercise(id);
            if (deleted != null) {
                if (id.equals(editingId)) resetExerciseForm();
                renderActiveScreen();
                showSnackbar("Latihan dihapus", "URUNGKAN", () -> {
                    repo.restoreExercise(deleted);
                    renderActiveScreen();
                });
            }
        }

        @Override
        public void onMoveStep(String id, int delta) {
            if (repo.moveExerciseStep(id, delta)) {
                getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                renderActiveScreen();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(Theme.BG_VOID);
        getWindow().setNavigationBarColor(Theme.BG_VOID);

        repo = new WorkoutRepository(this);

        FrameLayout rootStack = new FrameLayout(this);
        rootStack.setBackgroundColor(Theme.BG_VOID);

        gradientBg = new AnimatedGradientBgView(this);
        rootStack.addView(gradientBg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout mainShell = new LinearLayout(this);
        mainShell.setOrientation(LinearLayout.VERTICAL);

        mainShell.addView(buildTopBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View topDivider = new View(this);
        topDivider.setBackgroundColor(Theme.BORDER_DARK);
        mainShell.addView(topDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(this, 1))));

        screenContainer = new FrameLayout(this);
        mainShell.addView(screenContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        buildDashboardView();
        buildProgressView();
        buildManageView();
        buildPriorityView();
        buildProfileView();
        buildBackupView();

        attachScrollBoost(dashboardDragList.getScrollView());
        attachScrollBoost(priorityDragList.getScrollView());
        attachScrollBoost(progressView);
        attachScrollBoost(manageView);
        attachScrollBoost(profileView);
        attachScrollBoost(backupView);

        drawerLayout = new SidebarDrawerLayout(this, mainShell, this::switchNav);
        rootStack.addView(drawerLayout, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        snackbarView = buildSnackbar();
        FrameLayout.LayoutParams sbLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        int m = Theme.dp(this, 16);
        sbLp.setMargins(m, m, m, Theme.dp(this, 20));
        rootStack.addView(snackbarView, sbLp);

        setContentView(rootStack);
        switchNav(SidebarDrawerLayout.NAV_DASHBOARD);
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderActiveScreen();
        mainHandler.removeCallbacks(minuteRefreshTask);
        mainHandler.postDelayed(minuteRefreshTask, 60_000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        mainHandler.removeCallbacks(minuteRefreshTask);
    }

    private void attachScrollBoost(ScrollView sv) {
        if (sv == null) return;
        sv.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            if (gradientBg != null) {
                gradientBg.onUserScrolled(scrollY - oldScrollY);
            }
        });
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lastTouchY = ev.getRawY();
        } else if (action == MotionEvent.ACTION_MOVE) {
            float ry = ev.getRawY();
            float dy = ry - lastTouchY;
            lastTouchY = ry;
            if (gradientBg != null && Math.abs(dy) > 1.5f) {
                gradientBg.onUserScrolled(dy * 0.55f);
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen()) {
            drawerLayout.closeDrawer();
            return;
        }
        if (activeNav != SidebarDrawerLayout.NAV_DASHBOARD) {
            switchNav(SidebarDrawerLayout.NAV_DASHBOARD);
            return;
        }
        super.onBackPressed();
    }

    /* ==================== TOP BAR & SNACKBAR ==================== */

    private View buildTopBar() {
        FrameLayout bar = new FrameLayout(this);
        bar.setBackgroundColor(Theme.BG_TOPBAR);
        bar.setMinimumHeight(Theme.dp(this, 60));
        int padH = Theme.dp(this, 8);
        int padV = Theme.dp(this, 6);
        bar.setPadding(padH, padV, padH, padV);

        // Centered menu title spanning full width symmetrically
        topbarTitle = new TextView(this);
        topbarTitle.setText("Dashboard");
        topbarTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        topbarTitle.setTypeface(Typeface.DEFAULT_BOLD);
        topbarTitle.setTextColor(Theme.TEXT_PRIMARY);
        topbarTitle.setGravity(Gravity.CENTER);
        topbarTitle.setSingleLine(true);
        topbarTitle.setEllipsize(TextUtils.TruncateAt.END);
        FrameLayout.LayoutParams tLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        tLp.leftMargin = Theme.dp(this, 86);
        tLp.rightMargin = Theme.dp(this, 86);
        bar.addView(topbarTitle, tLp);

        // Left menu button
        FrameLayout menuBtn = new FrameLayout(this);
        int hit = Theme.dp(this, 48);
        menuBtn.setBackground(Theme.ripple(0x00000000, 0, 0, Theme.dpf(this, 14), Theme.RIPPLE_ACCENT));
        menuBtn.setContentDescription("Buka menu sidebar");
        IconView menuIcon = new IconView(this, IconView.ICON_MENU, Theme.TEXT_PRIMARY);
        int icSz = Theme.dp(this, 24);
        menuBtn.addView(menuIcon, new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
        menuBtn.setOnClickListener(v -> {
            hideKeyboard();
            drawerLayout.openDrawer();
        });
        bar.addView(menuBtn, new FrameLayout.LayoutParams(hit, hit, Gravity.START | Gravity.CENTER_VERTICAL));

        // Right day & date stack (shown exclusively on Dashboard)
        topbarDateBox = new LinearLayout(this);
        topbarDateBox.setOrientation(LinearLayout.VERTICAL);
        topbarDateBox.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        topbarDateBox.setPadding(Theme.dp(this, 4), 0, Theme.dp(this, 6), 0);

        topbarDayTv = new TextView(this);
        topbarDayTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        topbarDayTv.setTypeface(Typeface.DEFAULT_BOLD);
        topbarDayTv.setTextColor(Theme.ACCENT_BRIGHT);
        topbarDayTv.setGravity(Gravity.END);
        topbarDayTv.setSingleLine(true);
        topbarDateBox.addView(topbarDayTv);

        topbarDateTv = new TextView(this);
        topbarDateTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        topbarDateTv.setTextColor(Theme.TEXT_SECONDARY);
        topbarDateTv.setGravity(Gravity.END);
        topbarDateTv.setSingleLine(true);
        topbarDateBox.addView(topbarDateTv);

        bar.addView(topbarDateBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL));

        return bar;
    }

    private void updateTopBarDateVisibility(boolean isDashboard) {
        if (topbarDateBox == null || topbarTitle == null) return;
        topbarDateBox.setVisibility(isDashboard ? View.VISIBLE : View.GONE);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) topbarTitle.getLayoutParams();
        int sideMargin = Theme.dp(this, isDashboard ? 88 : 56);
        if (lp.leftMargin != sideMargin || lp.rightMargin != sideMargin) {
            lp.leftMargin = sideMargin;
            lp.rightMargin = sideMargin;
            topbarTitle.setLayoutParams(lp);
        }
        if (isDashboard) {
            LocalDate now = LocalDate.now();
            topbarDayTv.setText(WorkoutLogic.getIndonesianDayName(now));
            topbarDateTv.setText(WorkoutLogic.formatCompactIndonesianDate(now));
        }
    }

    private LinearLayout buildSnackbar() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setVisibility(View.GONE);
        box.setElevation(Theme.dpf(this, 12));
        box.setBackground(Theme.roundedBox(Theme.BG_ELEVATED, Theme.ACCENT_BRIGHT,
                Math.max(2, Theme.dp(this, 1.5f)), Theme.dpf(this, 14)));
        box.setPadding(Theme.dp(this, 16), Theme.dp(this, 6), Theme.dp(this, 8), Theme.dp(this, 6));

        snackbarText = new TextView(this);
        snackbarText.setTextColor(Theme.TEXT_PRIMARY);
        snackbarText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        box.addView(snackbarText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        snackbarAction = new TextView(this);
        snackbarAction.setTextColor(Theme.ACCENT_BRIGHT);
        snackbarAction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        snackbarAction.setTypeface(Typeface.DEFAULT_BOLD);
        snackbarAction.setGravity(Gravity.CENTER);
        snackbarAction.setMinHeight(Theme.dp(this, 42));
        snackbarAction.setPadding(Theme.dp(this, 12), 0, Theme.dp(this, 12), 0);
        snackbarAction.setBackground(Theme.ripple(0x00000000, 0, 0, Theme.dpf(this, 10), Theme.RIPPLE_ACCENT));
        snackbarAction.setOnClickListener(v -> {
            Runnable r = snackbarCallback;
            mainHandler.removeCallbacks(hideSnackbarTask);
            snackbarView.setVisibility(View.GONE);
            snackbarCallback = null;
            if (r != null) r.run();
        });
        box.addView(snackbarAction);
        return box;
    }

    private void showSnackbar(String message, String actionLabel, Runnable action) {
        mainHandler.removeCallbacks(hideSnackbarTask);
        snackbarText.setText(message);
        snackbarCallback = action;
        if (action != null && actionLabel != null) {
            snackbarAction.setText(actionLabel);
            snackbarAction.setVisibility(View.VISIBLE);
        } else {
            snackbarAction.setVisibility(View.GONE);
        }
        snackbarView.setVisibility(View.VISIBLE);
        mainHandler.postDelayed(hideSnackbarTask, action != null ? 5500L : 2600L);
    }

    /* ==================== NAVIGATION ==================== */

    private void switchNav(int navTarget) {
        hideKeyboard();
        this.activeNav = navTarget;
        screenContainer.removeAllViews();

        switch (navTarget) {
            case SidebarDrawerLayout.NAV_PROGRESS:
                topbarTitle.setText("Progres & Riwayat");
                updateTopBarDateVisibility(false);
                screenContainer.addView(progressView);
                break;
            case SidebarDrawerLayout.NAV_MANAGE:
                topbarTitle.setText("Kelola Latihan");
                updateTopBarDateVisibility(false);
                screenContainer.addView(manageView);
                break;
            case SidebarDrawerLayout.NAV_PRIORITY:
                topbarTitle.setText("Urutan Latihan");
                updateTopBarDateVisibility(false);
                screenContainer.addView(priorityDragList);
                break;
            case SidebarDrawerLayout.NAV_PROFILE:
                topbarTitle.setText("Profil Pengguna");
                updateTopBarDateVisibility(false);
                inputUsername.setText(repo.getUsername());
                inputUsername.setSelection(inputUsername.getText().length());
                usernameErrorText.setVisibility(View.GONE);
                screenContainer.addView(profileView);
                break;
            case SidebarDrawerLayout.NAV_BACKUP:
                topbarTitle.setText("Backup Lokal");
                updateTopBarDateVisibility(false);
                screenContainer.addView(backupView);
                break;
            case SidebarDrawerLayout.NAV_DASHBOARD:
            default:
                this.activeNav = SidebarDrawerLayout.NAV_DASHBOARD;
                topbarTitle.setText("Dashboard");
                updateTopBarDateVisibility(true);
                screenContainer.addView(dashboardDragList);
                break;
        }
        renderActiveScreen();
    }

    private void bindSidebar() {
        int streak = WorkoutLogic.calculateCurrentStreak(repo.getLogs(), LocalDate.now());
        drawerLayout.bindState(repo.getUsername(), repo.getAvatarBitmap(), activeNav,
                repo.getDoneTodayCount(), repo.getTotalExerciseCount(), streak,
                repo.getTotalLogCount(), repo.getTotalExerciseCount());
    }

    private void renderActiveScreen() {
        bindSidebar();

        switch (activeNav) {
            case SidebarDrawerLayout.NAV_DASHBOARD:
                renderDashboard();
                break;
            case SidebarDrawerLayout.NAV_PROGRESS:
                renderProgress();
                break;
            case SidebarDrawerLayout.NAV_MANAGE:
                renderManage();
                break;
            case SidebarDrawerLayout.NAV_PRIORITY:
                renderPriority();
                break;
            case SidebarDrawerLayout.NAV_PROFILE:
                updateProfilePreview();
                break;
            case SidebarDrawerLayout.NAV_BACKUP:
                int streak = WorkoutLogic.calculateCurrentStreak(repo.getLogs(), LocalDate.now());
                backupStatsText.setText("Total latihan: " + repo.getTotalExerciseCount()
                        + " • Riwayat tercatat: " + repo.getTotalLogCount() + " sesi"
                        + " • Streak: " + streak + " hari"
                        + " • Username: " + repo.getUsername());
                break;
            default:
                break;
        }
    }

    /* ==================== SCREEN 1: DASHBOARD ==================== */

    private void buildDashboardView() {
        dashboardDragList = new DragReorderListView(this);
        dashboardDragList.setOnReorderListener(orderedIds -> {
            repo.reorderExercises(orderedIds);
            renderDashboard();
            bindSidebar();
        });

        LinearLayout header = dashboardDragList.getHeaderContainer();

        // 1. Hero Greeting & Today Progress Card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(Theme.heroBackground(this));
        int hp = Theme.dp(this, 20);
        hero.setPadding(hp, hp, hp, hp);

        LinearLayout greetRow = new LinearLayout(this);
        greetRow.setOrientation(LinearLayout.HORIZONTAL);
        greetRow.setGravity(Gravity.CENTER_VERTICAL);

        heroAvatar = new AvatarView(this);
        int avSz = Theme.dp(this, 50);
        greetRow.addView(heroAvatar, new LinearLayout.LayoutParams(avSz, avSz));

        LinearLayout greetCol = new LinearLayout(this);
        greetCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gcLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gcLp.leftMargin = Theme.dp(this, 14);
        greetCol.setLayoutParams(gcLp);

        heroGreetingTime = new TextView(this);
        heroGreetingTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        heroGreetingTime.setTypeface(Typeface.DEFAULT_BOLD);
        heroGreetingTime.setTextColor(Theme.ACCENT_BRIGHT);
        greetCol.addView(heroGreetingTime);

        heroUsername = new TextView(this);
        heroUsername.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        heroUsername.setTypeface(Typeface.DEFAULT_BOLD);
        heroUsername.setTextColor(Theme.TEXT_PRIMARY);
        heroUsername.setSingleLine(true);
        heroUsername.setEllipsize(TextUtils.TruncateAt.END);
        greetCol.addView(heroUsername);

        greetRow.addView(greetCol);
        hero.addView(greetRow);

        heroMotivation = new TextView(this);
        heroMotivation.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        heroMotivation.setTextColor(Theme.TEXT_PRIMARY);
        LinearLayout.LayoutParams motLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        motLp.topMargin = Theme.dp(this, 10);
        heroMotivation.setLayoutParams(motLp);
        hero.addView(heroMotivation);

        // Progress label row
        LinearLayout progRow = new LinearLayout(this);
        progRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prLp.topMargin = Theme.dp(this, 14);
        progRow.setLayoutParams(prLp);

        progressLabel = new TextView(this);
        progressLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        progressLabel.setTextColor(Theme.TEXT_SECONDARY);
        progRow.addView(progressLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        progressPercent = new TextView(this);
        progressPercent.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        progressPercent.setTypeface(Typeface.DEFAULT_BOLD);
        progressPercent.setTextColor(Theme.ACCENT_BRIGHT);
        progRow.addView(progressPercent);
        hero.addView(progRow);

        // Progress bar track + fill
        progressTrack = new FrameLayout(this);
        int trH = Theme.dp(this, 10);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, trH);
        trLp.topMargin = Theme.dp(this, 7);
        progressTrack.setLayoutParams(trLp);
        progressTrack.setBackground(Theme.roundedBox(Theme.BG_VOID, Theme.BORDER_DARK,
                Math.max(1, Theme.dp(this, 1)), trH / 2f));

        progressFill = new View(this);
        GradientDrawable fillGrad = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF284D19, Theme.ACCENT_PRIMARY, Theme.ACCENT_BRIGHT}
        );
        fillGrad.setCornerRadius(trH / 2f);
        progressFill.setBackground(fillGrad);
        progressTrack.addView(progressFill, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        hero.addView(progressTrack);

        // Compact KPI strip inside Hero: Minggu Ini | Total Sesi
        LinearLayout kpiRow = new LinearLayout(this);
        kpiRow.setOrientation(LinearLayout.HORIZONTAL);
        kpiRow.setBackground(Theme.roundedBox(0x660D0A0B, Theme.BORDER_DARK,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 14)));
        int kp = Theme.dp(this, 10);
        kpiRow.setPadding(kp, kp, kp, kp);
        LinearLayout.LayoutParams kpiLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        kpiLp.topMargin = Theme.dp(this, 14);
        kpiRow.setLayoutParams(kpiLp);

        kpiWeekValue = addHeroKpi(kpiRow, "Target Minggu Ini", false);
        kpiTotalValue = addHeroKpi(kpiRow, "Total Sesi", true);
        hero.addView(kpiRow);

        // 7-day weekly dots row (Sen - Min)
        LinearLayout weekRow = new LinearLayout(this);
        weekRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams wkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wkLp.topMargin = Theme.dp(this, 12);
        weekRow.setLayoutParams(wkLp);
        weekDots.clear();
        for (int i = 0; i < 7; i++) {
            TextView dot = new TextView(this);
            dot.setGravity(Gravity.CENTER);
            dot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            dot.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, Theme.dp(this, 32), 1f);
            if (i > 0) dLp.leftMargin = Theme.dp(this, 5);
            weekRow.addView(dot, dLp);
            weekDots.add(dot);
        }
        hero.addView(weekRow);

        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.bottomMargin = Theme.dp(this, 12);
        header.addView(hero, heroLp);

        // 2. Dedicated Streak Container (no navigation on click; clicking the cat triggers flex animation)
        LinearLayout streakContainer = new LinearLayout(this);
        streakContainer.setOrientation(LinearLayout.HORIZONTAL);
        streakContainer.setGravity(Gravity.CENTER_VERTICAL);
        streakContainer.setBackground(Theme.streakBackground(this));
        streakContainer.setPadding(Theme.dp(this, 18), Theme.dp(this, 10), Theme.dp(this, 10), Theme.dp(this, 10));

        LinearLayout streakLeft = new LinearLayout(this);
        streakLeft.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams slLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slLp.rightMargin = Theme.dp(this, 8);
        streakLeft.setLayoutParams(slLp);

        TextView streakBadge = new TextView(this);
        streakBadge.setText("STREAK LATIHAN");
        streakBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        streakBadge.setTypeface(Typeface.DEFAULT_BOLD);
        streakBadge.setLetterSpacing(0.11f);
        streakBadge.setTextColor(Theme.ACCENT_BRIGHT);
        streakLeft.addView(streakBadge);

        streakMainValue = new TextView(this);
        streakMainValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        streakMainValue.setTypeface(Typeface.DEFAULT_BOLD);
        streakMainValue.setTextColor(Theme.TEXT_PRIMARY);
        LinearLayout.LayoutParams smLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        smLp.topMargin = Theme.dp(this, 3);
        streakMainValue.setLayoutParams(smLp);
        streakLeft.addView(streakMainValue);

        streakSubText = new TextView(this);
        streakSubText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        streakSubText.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams ssLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ssLp.topMargin = Theme.dp(this, 3);
        streakSubText.setLayoutParams(ssLp);
        streakLeft.addView(streakSubText);

        streakContainer.addView(streakLeft);

        burningCatView = new BurningCatStreakView(this);
        int catSz = Theme.dp(this, 108);
        streakContainer.addView(burningCatView, new LinearLayout.LayoutParams(catSz, catSz));

        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scLp.bottomMargin = Theme.dp(this, 14);
        header.addView(streakContainer, scLp);

        // 3. Filter Chips
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        filterChips.clear();
        for (int i = 0; i < FILTER_LABELS.length; i++) {
            final int filterVal = i;
            TextView chip = makeChip(FILTER_LABELS[i], i == 0);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 38));
            if (i < FILTER_LABELS.length - 1) cLp.rightMargin = Theme.dp(this, 8);
            chip.setLayoutParams(cLp);
            chip.setOnClickListener(v -> {
                dashboardFilter = filterVal;
                renderDashboard();
            });
            filterChips.add(chip);
            chipRow.addView(chip);
        }
        chipScroll.addView(chipRow);
        header.addView(chipScroll);

        dashboardHint = new TextView(this);
        dashboardHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        dashboardHint.setTextColor(Theme.TEXT_MUTED);
        dashboardHint.setPadding(Theme.dp(this, 2), Theme.dp(this, 8), Theme.dp(this, 2), Theme.dp(this, 10));
        header.addView(dashboardHint);

        // Empty state box in footer
        LinearLayout footer = dashboardDragList.getFooterContainer();
        dashboardEmptyBox = new LinearLayout(this);
        dashboardEmptyBox.setOrientation(LinearLayout.VERTICAL);
        dashboardEmptyBox.setGravity(Gravity.CENTER);
        int ep = Theme.dp(this, 28);
        dashboardEmptyBox.setPadding(ep, ep, ep, ep);
        dashboardEmptyBox.setBackground(Theme.dashedBox(
                Theme.BG_SURFACE, Theme.BORDER_ACCENT,
                Math.max(1, Theme.dp(this, 1)),
                Theme.dpf(this, 6), Theme.dpf(this, 4), Theme.dpf(this, 16)));

        dashboardEmptyText = new TextView(this);
        dashboardEmptyText.setGravity(Gravity.CENTER);
        dashboardEmptyText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        dashboardEmptyText.setTextColor(Theme.TEXT_SECONDARY);
        dashboardEmptyBox.addView(dashboardEmptyText);

        dashboardEmptyBtn = makePrimaryButton("+ Tambah Latihan");
        LinearLayout.LayoutParams ebLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 46));
        ebLp.topMargin = Theme.dp(this, 14);
        dashboardEmptyBtn.setPadding(Theme.dp(this, 22), 0, Theme.dp(this, 22), 0);
        dashboardEmptyBtn.setLayoutParams(ebLp);
        dashboardEmptyBtn.setOnClickListener(v -> switchNav(SidebarDrawerLayout.NAV_MANAGE));
        dashboardEmptyBox.addView(dashboardEmptyBtn);

        footer.addView(dashboardEmptyBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private TextView addHeroKpi(LinearLayout row, String label, boolean withDivider) {
        if (withDivider) {
            View div = new View(this);
            div.setBackgroundColor(Theme.BORDER_DARK);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(
                    Math.max(1, Theme.dp(this, 1)), ViewGroup.LayoutParams.MATCH_PARENT);
            dl.topMargin = Theme.dp(this, 2);
            dl.bottomMargin = Theme.dp(this, 2);
            row.addView(div, dl);
        }
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView value = new TextView(this);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setTextColor(Theme.TEXT_PRIMARY);
        value.setGravity(Gravity.CENTER);
        value.setSingleLine(true);
        cell.addView(value);

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        lbl.setTextColor(Theme.TEXT_MUTED);
        lbl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ll.topMargin = Theme.dp(this, 2);
        cell.addView(lbl, ll);

        row.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return value;
    }

    private void refreshHeaderAndGreetingOnly() {
        if (heroGreetingTime == null) return;
        LocalDate today = LocalDate.now();
        if (activeNav == SidebarDrawerLayout.NAV_DASHBOARD && topbarDayTv != null && topbarDateTv != null) {
            topbarDayTv.setText(WorkoutLogic.getIndonesianDayName(today));
            topbarDateTv.setText(WorkoutLogic.formatCompactIndonesianDate(today));
        }

        List<WorkoutLog> logs = repo.getLogs();
        int total = repo.getTotalExerciseCount();
        int done = repo.getDoneTodayCount();
        int pct = total > 0 ? Math.round((done * 100f) / total) : 0;
        int streak = WorkoutLogic.calculateCurrentStreak(logs, today);
        int bestStreak = WorkoutLogic.calculateBestStreak(logs);
        int weekDays = WorkoutLogic.countActiveDaysInCurrentWeek(logs, today);

        heroAvatar.bind(repo.getUsername(), repo.getAvatarBitmap());
        heroGreetingTime.setText(WorkoutLogic.getGreetingByHour(LocalTime.now().getHour()));
        heroUsername.setText(repo.getUsername());
        heroMotivation.setText(WorkoutLogic.getMotivation(total, done, streak));
        progressLabel.setText(done + " dari " + total + " latihan selesai");
        progressPercent.setText(pct + "%");
        kpiWeekValue.setText(weekDays + "/" + repo.getWeeklyGoal() + " Hari");
        kpiTotalValue.setText(repo.getTotalLogCount() + " Sesi");

        streakMainValue.setText(streak > 0 ? streak + " Hari Beruntun!" : "0 Hari Aktif");
        streakSubText.setText(streak > 0
                ? "Terbaik: " + bestStreak + " hari • Ketuk kucing untuk flexing!"
                : "Terbaik: " + bestStreak + " hari • Ketuk kucing untuk semangat!");
        burningCatView.setStreakDays(streak);

        List<WorkoutLogic.DayStat> week = WorkoutLogic.getCurrentWeekActivity(logs, today);
        for (int i = 0; i < weekDots.size() && i < week.size(); i++) {
            WorkoutLogic.DayStat s = week.get(i);
            TextView dot = weekDots.get(i);
            dot.setText(s.shortDayLabel);
            int stroke = Math.max(1, Theme.dp(this, 1));
            if (s.count > 0) {
                dot.setTextColor(Theme.TEXT_ON_ACCENT);
                dot.setBackground(Theme.roundedBox(Theme.ACCENT_BRIGHT,
                        Theme.ACCENT_BRIGHT, stroke, Theme.dpf(this, 999)));
            } else {
                dot.setTextColor(s.isToday ? Theme.ACCENT_BRIGHT : Theme.TEXT_MUTED);
                dot.setBackground(Theme.roundedBox(Theme.BG_ELEVATED,
                        s.isToday ? Theme.ACCENT_BRIGHT : Theme.BORDER_DARK, stroke, Theme.dpf(this, 999)));
            }
        }

        progressTrack.post(() -> {
            int fullW = progressTrack.getWidth();
            int targetW = Math.round((fullW * pct) / 100f);
            ViewGroup.LayoutParams lp = progressFill.getLayoutParams();
            lp.width = targetW;
            progressFill.setLayoutParams(lp);
        });
    }

    private void renderDashboard() {
        refreshHeaderAndGreetingOnly();

        for (int i = 0; i < filterChips.size(); i++) {
            styleChip(filterChips.get(i), i == dashboardFilter);
        }

        List<ExerciseItem> all = repo.getExercises();
        boolean canDrag = (dashboardFilter == FILTER_ALL);
        dashboardDragList.setDragEnabled(canDrag);

        List<ExerciseCardView> cards = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            ExerciseItem item = all.get(i);
            WorkoutLog todayLog = repo.getTodayLogForExercise(item.id);
            boolean done = todayLog != null;
            if (dashboardFilter == FILTER_TODO && done) continue;
            if (dashboardFilter == FILTER_DONE && !done) continue;
            if (dashboardFilter > FILTER_DONE && !item.category.equals(FILTER_LABELS[dashboardFilter])) continue;
            cards.add(new ExerciseCardView(
                    this, item, todayLog, i + 1, all.size(),
                    ExerciseCardView.MODE_DASHBOARD, canDrag, cardListener));
        }

        dashboardDragList.setCards(cards);

        if (all.isEmpty()) {
            dashboardHint.setVisibility(View.GONE);
        } else {
            dashboardHint.setVisibility(View.VISIBLE);
            dashboardHint.setText(canDrag
                    ? "Ketuk kartu untuk catat angka aktual, atau seret ⋮⋮ untuk ubah urutan."
                    : "Pilih filter \"Semua\" atau menu Urutan Latihan untuk menyeret urutan.");
        }

        if (cards.isEmpty()) {
            dashboardEmptyBox.setVisibility(View.VISIBLE);
            if (all.isEmpty()) {
                dashboardEmptyText.setText("Belum ada latihan.\nTambahkan latihan pertamamu sekarang!");
                dashboardEmptyBtn.setVisibility(View.VISIBLE);
            } else if (dashboardFilter == FILTER_TODO) {
                dashboardEmptyText.setText("Semua latihan hari ini sudah selesai! Kerja bagus.");
                dashboardEmptyBtn.setVisibility(View.GONE);
            } else if (dashboardFilter == FILTER_DONE) {
                dashboardEmptyText.setText("Belum ada latihan yang selesai hari ini.");
                dashboardEmptyBtn.setVisibility(View.GONE);
            } else {
                dashboardEmptyText.setText("Tidak ada latihan di kategori ini.");
                dashboardEmptyBtn.setVisibility(View.GONE);
            }
        } else {
            dashboardEmptyBox.setVisibility(View.GONE);
        }
    }

    /* ---------- Log workout dialog ---------- */

    private void showLogWorkoutDialog(final ExerciseItem ex) {
        final WorkoutLog existing = repo.getTodayLogForExercise(ex.id);
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Theme.dp(this, 20);
        box.setPadding(p, p, p, p);
        box.setBackground(Theme.roundedBox(Theme.BG_SURFACE, Theme.BORDER_ACCENT,
                Math.max(2, Theme.dp(this, 1.5f)), Theme.dpf(this, 20)));
        scroll.addView(box);

        TextView title = new TextView(this);
        title.setText(ex.name);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Theme.TEXT_PRIMARY);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText((existing != null ? "Ubah catatan hari ini • " : "Catat hasil hari ini • ")
                + "Target: " + ex.getTargetSummary());
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        sub.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = Theme.dp(this, 4);
        sLp.bottomMargin = Theme.dp(this, 14);
        sub.setLayoutParams(sLp);
        box.addView(sub);

        final EditText inSets = makeNumberEditText("0", 2, false);
        final EditText inReps = makeNumberEditText("0", 3, false);
        final EditText inWeight = makeNumberEditText("0", 6, true);
        final EditText inDur = makeNumberEditText("0", 4, false);
        final EditText inDist = makeNumberEditText("0", 6, true);

        if (ex.isSetsReps()) {
            int s = existing != null ? existing.sets : ex.targetSets;
            int r = existing != null ? existing.reps : ex.targetReps;
            double w = existing != null ? existing.weightKg : ex.targetWeightKg;
            inSets.setText(String.valueOf(s));
            inReps.setText(String.valueOf(r));
            if (w > 0) inWeight.setText(WorkoutLogic.formatDecimal(w));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(makeLabeledField("Set", inSets, 0), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(makeLabeledField("Repetisi", inReps, 8), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(row);
            LinearLayout wrap = makeLabeledField("Beban kg (0 = Bodyweight)", inWeight, 0);
            LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wLp.topMargin = Theme.dp(this, 10);
            box.addView(wrap, wLp);
        } else {
            int d = existing != null ? existing.durationMin : ex.targetDurationMin;
            double dist = existing != null ? existing.distanceKm : ex.targetDistanceKm;
            inDur.setText(String.valueOf(d));
            if (dist > 0) inDist.setText(WorkoutLogic.formatDecimal(dist));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(makeLabeledField("Durasi (Menit)", inDur, 0), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(makeLabeledField("Jarak km (Opsional)", inDist, 8), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(row);
        }

        final EditText inNotes = makeEditText("Contoh: terasa ringan", WorkoutLogic.MAX_NOTES_LEN);
        if (existing != null) inNotes.setText(existing.notes);
        LinearLayout notesWrap = makeLabeledField("Catatan (Opsional)", inNotes, 0);
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nLp.topMargin = Theme.dp(this, 10);
        box.addView(notesWrap, nLp);

        final TextView errTv = makeErrorLabel();
        box.addView(errTv);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = Theme.dp(this, 16);
        btnRow.setLayoutParams(brLp);

        TextView cancelBtn = makeSecondaryButton("Batal", false);
        cancelBtn.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f);
        cLp.rightMargin = Theme.dp(this, 8);
        btnRow.addView(cancelBtn, cLp);

        TextView okBtn = makePrimaryButton("Simpan");
        okBtn.setOnClickListener(v -> {
            int sets = 0;
            int reps = 0;
            double weight = 0.0;
            int dur = 0;
            double dist = 0.0;
            if (ex.isSetsReps()) {
                sets = WorkoutLogic.parsePositiveInt(inSets.getText().toString(), 99);
                reps = WorkoutLogic.parsePositiveInt(inReps.getText().toString(), 999);
                weight = WorkoutLogic.parsePositiveDouble(inWeight.getText().toString(), 999);
                if (sets < 1) { showFieldError(errTv, "Set harus berupa angka 1–99."); return; }
                if (reps < 1) { showFieldError(errTv, "Repetisi harus berupa angka 1–999."); return; }
                if (Double.isNaN(weight)) { showFieldError(errTv, "Beban harus berupa angka 0–999 kg."); return; }
            } else {
                dur = WorkoutLogic.parsePositiveInt(inDur.getText().toString(), 1440);
                dist = WorkoutLogic.parsePositiveDouble(inDist.getText().toString(), 999);
                if (dur < 1) { showFieldError(errTv, "Durasi harus berupa angka 1–1440 menit."); return; }
                if (Double.isNaN(dist)) { showFieldError(errTv, "Jarak harus berupa angka 0–999 km."); return; }
            }
            try {
                WorkoutRepository.LogResult res = repo.logWorkoutToday(ex.id, sets, reps, weight,
                        dur, dist, inNotes.getText().toString());
                dlg.dismiss();
                getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                renderActiveScreen();
                showSnackbar(res.isPersonalRecord
                        ? "REKOR BARU! " + ex.name + " tercatat"
                        : "Progres " + ex.name + " tersimpan", null, null);
            } catch (IllegalArgumentException e) {
                showFieldError(errTv, e.getMessage());
            }
        });
        btnRow.addView(okBtn, new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        box.addView(btnRow);

        dlg.setContentView(scroll);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int w = Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f);
            dlg.getWindow().setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dlg.show();
    }

    private void showFieldError(TextView tv, String msg) {
        tv.setText(msg);
        tv.setVisibility(View.VISIBLE);
    }

    /* ==================== SCREEN 2: PROGRES & RIWAYAT ==================== */

    private void buildProgressView() {
        progressView = new ScrollView(this);
        progressView.setFillViewport(true);
        progressView.setVerticalScrollBarEnabled(false);
        int pad = Theme.dp(this, 16);
        progressView.setPadding(pad, pad, pad, Theme.dp(this, 44));
        progressView.setClipToPadding(false);

        progressCol = new LinearLayout(this);
        progressCol.setOrientation(LinearLayout.VERTICAL);
        progressView.addView(progressCol);
    }

    private void renderProgress() {
        progressCol.removeAllViews();
        LocalDate today = LocalDate.now();
        List<WorkoutLog> logs = repo.getLogs();
        int streak = WorkoutLogic.calculateCurrentStreak(logs, today);
        int best = WorkoutLogic.calculateBestStreak(logs);
        int weekDays = WorkoutLogic.countActiveDaysInCurrentWeek(logs, today);
        int goal = repo.getWeeklyGoal();

        progressCol.addView(makeSectionHeading("Progres & Riwayat Latihan",
                "Pantau grafik perkembangan, rekor pribadi, dan riwayat olahragamu."));

        // KPI grid (2 x 2)
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout streakCard = makeKpiCard("Streak Aktif", streak + " Hari", "Terbaik: " + best + " hari");
        row1.addView(streakCard, kpiCellLp(false));

        LinearLayout goalCard = makeKpiCard("Target Mingguan", weekDays + " / " + goal + " Hari",
                weekDays >= goal ? "Target tercapai!" : "Atur target hari/minggu");
        LinearLayout goalBtns = new LinearLayout(this);
        goalBtns.setOrientation(LinearLayout.HORIZONTAL);
        TextView minus = makeGoalButton("−");
        minus.setOnClickListener(v -> {
            repo.setWeeklyGoal(repo.getWeeklyGoal() - 1);
            renderActiveScreen();
        });
        TextView plus = makeGoalButton("+");
        plus.setOnClickListener(v -> {
            repo.setWeeklyGoal(repo.getWeeklyGoal() + 1);
            renderActiveScreen();
        });
        LinearLayout.LayoutParams gbLp = new LinearLayout.LayoutParams(Theme.dp(this, 40), Theme.dp(this, 34));
        goalBtns.addView(minus, gbLp);
        LinearLayout.LayoutParams gbLp2 = new LinearLayout.LayoutParams(Theme.dp(this, 40), Theme.dp(this, 34));
        gbLp2.leftMargin = Theme.dp(this, 8);
        goalBtns.addView(plus, gbLp2);
        LinearLayout.LayoutParams gbRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gbRowLp.topMargin = Theme.dp(this, 8);
        goalCard.addView(goalBtns, gbRowLp);
        row1.addView(goalCard, kpiCellLp(true));
        progressCol.addView(row1, kpiRowLp());

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.addView(makeKpiCard("Total Sesi", logs.size() + " Sesi", "Semua waktu"), kpiCellLp(false));
        row2.addView(makeKpiCard("Latihan Aktif", repo.getTotalExerciseCount() + " Jenis", "Dalam program"), kpiCellLp(true));
        progressCol.addView(row2, kpiRowLp());

        // 7-day line chart
        LinearLayout chartCard = makeSurfaceCard();
        List<WorkoutLogic.DayStat> last7 = WorkoutLogic.getLast7DaysStats(logs, today);
        int sum7 = 0;
        for (WorkoutLogic.DayStat s : last7) sum7 += s.count;

        TextView chartTitle = new TextView(this);
        chartTitle.setText("Grafik Aktivitas 7 Hari Terakhir");
        chartTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        chartTitle.setTypeface(Typeface.DEFAULT_BOLD);
        chartTitle.setTextColor(Theme.TEXT_PRIMARY);
        chartCard.addView(chartTitle);

        TextView chartSub = new TextView(this);
        chartSub.setText(sum7 + " sesi latihan tercatat");
        chartSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        chartSub.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        csLp.topMargin = Theme.dp(this, 2);
        csLp.bottomMargin = Theme.dp(this, 10);
        chartSub.setLayoutParams(csLp);
        chartCard.addView(chartSub);

        WeeklyChartView chart = new WeeklyChartView(this);
        chart.setStats(last7);
        chartCard.addView(chart, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        progressCol.addView(chartCard);

        // Per-exercise progress
        progressCol.addView(makeListHeading("Progres per Latihan"));
        List<ExerciseItem> exercises = repo.getExercises();
        if (exercises.isEmpty()) {
            progressCol.addView(makeEmptyNote("Belum ada latihan di program. Tambahkan lewat menu Kelola Latihan."));
        }
        for (ExerciseItem ex : exercises) {
            progressCol.addView(buildExerciseProgressCard(WorkoutLogic.computeExerciseProgress(ex, logs)));
        }

        // History
        progressCol.addView(makeListHeading("Riwayat Latihan Terbaru"));
        if (logs.isEmpty()) {
            progressCol.addView(makeEmptyNote("Belum ada riwayat. Ketuk kartu latihan di Dashboard untuk mencatat sesi pertamamu."));
        } else {
            int shown = 0;
            for (int i = logs.size() - 1; i >= 0 && shown < 30; i--, shown++) {
                progressCol.addView(buildHistoryRow(logs.get(i), today));
            }
        }
    }

    private LinearLayout.LayoutParams kpiRowLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dp(this, 10);
        return lp;
    }

    private LinearLayout.LayoutParams kpiCellLp(boolean second) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        if (second) lp.leftMargin = Theme.dp(this, 10);
        return lp;
    }

    private LinearLayout makeKpiCard(String title, String value, String sub) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = Theme.dp(this, 14);
        card.setPadding(p, p, p, p);
        card.setBackground(Theme.roundedBox(Theme.BG_SURFACE, Theme.BORDER_DARK,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 16)));

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Theme.TEXT_SECONDARY);
        card.addView(t);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Theme.TEXT_PRIMARY);
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vLp.topMargin = Theme.dp(this, 4);
        card.addView(v, vLp);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        s.setTextColor(Theme.TEXT_MUTED);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = Theme.dp(this, 2);
        card.addView(s, sLp);
        return card;
    }

    private TextView makeGoalButton(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Theme.TEXT_PRIMARY);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(Theme.ghostButton(this));
        tv.setContentDescription(label.equals("+") ? "Tambah target mingguan" : "Kurangi target mingguan");
        return tv;
    }

    private TextView makeListHeading(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Theme.TEXT_PRIMARY);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(this, 8);
        lp.bottomMargin = Theme.dp(this, 10);
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView makeEmptyNote(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tv.setTextColor(Theme.TEXT_SECONDARY);
        int ep = Theme.dp(this, 24);
        tv.setPadding(ep, ep, ep, ep);
        tv.setBackground(Theme.dashedBox(
                Theme.BG_SURFACE, Theme.BORDER_ACCENT,
                Math.max(1, Theme.dp(this, 1)),
                Theme.dpf(this, 6), Theme.dpf(this, 4), Theme.dpf(this, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dp(this, 10);
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView makePill(String text, int textColor, int bgColor, int strokeColor) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(textColor);
        tv.setPadding(Theme.dp(this, 9), Theme.dp(this, 2), Theme.dp(this, 9), Theme.dp(this, 2));
        tv.setBackground(Theme.roundedBox(bgColor, strokeColor,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 999)));
        return tv;
    }

    private View buildExerciseProgressCard(WorkoutLogic.ExerciseProgress pr) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = Theme.dp(this, 14);
        card.setPadding(p, p, p, p);
        card.setBackground(Theme.roundedBox(Theme.BG_SURFACE, Theme.BORDER_DARK,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 16)));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = Theme.dp(this, 10);
        card.setLayoutParams(cardLp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(this);
        name.setText(pr.exerciseName);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(Theme.TEXT_PRIMARY);
        top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sessions = new TextView(this);
        sessions.setText(pr.totalSessions + " sesi");
        sessions.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        sessions.setTextColor(Theme.TEXT_SECONDARY);
        top.addView(sessions);
        card.addView(top);

        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams pillsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillsLp.topMargin = Theme.dp(this, 8);
        pills.setLayoutParams(pillsLp);
        pills.addView(makePill(pr.category, Theme.TEXT_SECONDARY, Theme.BG_ELEVATED, Theme.BORDER_DARK));
        TextView prPill = pr.totalSessions > 0
                ? makePill("REKOR  " + pr.prLabel, Theme.ACCENT_BRIGHT, Theme.BG_ACCENT_SOFT, Theme.ACCENT_BRIGHT)
                : makePill(pr.prLabel, Theme.TEXT_MUTED, Theme.BG_ELEVATED, Theme.BORDER_DARK);
        prPill.setSingleLine(true);
        prPill.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        prLp.leftMargin = Theme.dp(this, 6);
        prLp.rightMargin = Theme.dp(this, 4);
        pills.addView(prPill, prLp);
        card.addView(pills);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = Theme.dp(this, 8);
        bottom.setLayoutParams(bLp);
        TextView last = new TextView(this);
        last.setText("Terakhir: " + pr.lastLabel);
        last.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        last.setTextColor(Theme.TEXT_SECONDARY);
        bottom.addView(last, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView trend;
        if (pr.trendDirection > 0) {
            trend = makePill(pr.trendLabel, Theme.TEXT_ON_ACCENT, Theme.ACCENT_BRIGHT, Theme.ACCENT_BRIGHT);
        } else if (pr.trendDirection < 0) {
            trend = makePill(pr.trendLabel, Theme.TEXT_PRIMARY, Theme.BG_SUBTLE_SOFT, Theme.ACCENT_PRIMARY);
        } else {
            trend = makePill(pr.trendLabel, Theme.TEXT_SECONDARY, Theme.BG_ELEVATED, Theme.BORDER_DARK);
        }
        bottom.addView(trend);
        card.addView(bottom);
        return card;
    }

    private View buildHistoryRow(final WorkoutLog log, LocalDate today) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Theme.dp(this, 12), Theme.dp(this, 10), Theme.dp(this, 4), Theme.dp(this, 10));
        row.setBackground(Theme.roundedBox(Theme.BG_SURFACE, Theme.BORDER_DARK,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 16)));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = Theme.dp(this, 8);
        row.setLayoutParams(rowLp);

        TextView dateBadge = new TextView(this);
        dateBadge.setText(WorkoutLogic.formatShortDateId(log.date, today));
        dateBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        dateBadge.setTypeface(Typeface.DEFAULT_BOLD);
        dateBadge.setGravity(Gravity.CENTER);
        boolean isToday = log.date.equals(WorkoutLogic.getLocalDateKey(today));
        dateBadge.setTextColor(isToday ? Theme.TEXT_ON_ACCENT : Theme.ACCENT_BRIGHT);
        dateBadge.setBackground(Theme.roundedBox(isToday ? Theme.ACCENT_BRIGHT : Theme.BG_SUBTLE_SOFT,
                isToday ? Theme.ACCENT_BRIGHT : Theme.ACCENT_PRIMARY,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 10)));
        dateBadge.setPadding(Theme.dp(this, 6), Theme.dp(this, 5), Theme.dp(this, 6), Theme.dp(this, 5));
        LinearLayout.LayoutParams dbLp = new LinearLayout.LayoutParams(
                Theme.dp(this, 68), ViewGroup.LayoutParams.WRAP_CONTENT);
        row.addView(dateBadge, dbLp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = Theme.dp(this, 12);
        colLp.rightMargin = Theme.dp(this, 4);
        col.setLayoutParams(colLp);

        TextView name = new TextView(this);
        name.setText(log.exerciseName);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(Theme.TEXT_PRIMARY);
        col.addView(name);

        TextView res = new TextView(this);
        res.setText(log.getResultSummary());
        res.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        res.setTextColor(Theme.ACCENT_BRIGHT);
        col.addView(res);

        if (!log.notes.isEmpty()) {
            TextView notes = new TextView(this);
            notes.setText("“" + log.notes + "”");
            notes.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            notes.setTextColor(Theme.TEXT_MUTED);
            col.addView(notes);
        }
        row.addView(col);

        FrameLayout delBtn = new FrameLayout(this);
        int hit = Theme.dp(this, 44);
        delBtn.setBackground(Theme.ripple(0x00000000, 0, 0, Theme.dpf(this, 12), Theme.RIPPLE_ACCENT));
        delBtn.setContentDescription("Hapus riwayat " + log.exerciseName);
        IconView trash = new IconView(this, IconView.ICON_TRASH, Theme.ACCENT_BRIGHT);
        int icSz = Theme.dp(this, 20);
        delBtn.addView(trash, new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));
        delBtn.setOnClickListener(v -> {
            final WorkoutLog removed = repo.deleteLog(log.id);
            if (removed != null) {
                renderActiveScreen();
                showSnackbar("Riwayat dihapus", "URUNGKAN", () -> {
                    repo.restoreSingleLog(removed);
                    renderActiveScreen();
                });
            }
        });
        row.addView(delBtn, new LinearLayout.LayoutParams(hit, hit));
        return row;
    }

    /* ==================== SCREEN 3: KELOLA LATIHAN ==================== */

    private void buildManageView() {
        manageView = new ScrollView(this);
        manageView.setFillViewport(true);
        manageView.setVerticalScrollBarEnabled(false);
        int pad = Theme.dp(this, 16);
        manageView.setPadding(pad, pad, pad, Theme.dp(this, 44));
        manageView.setClipToPadding(false);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        col.addView(makeSectionHeading("Kelola Latihan",
                "Susun program olahragamu: tentukan jenis, target, dan sesi latihan."));

        LinearLayout formCard = makeSurfaceCard();

        formTitle = new TextView(this);
        formTitle.setText("Tambah Latihan Baru");
        formTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        formTitle.setTypeface(Typeface.DEFAULT_BOLD);
        formTitle.setTextColor(Theme.TEXT_PRIMARY);
        LinearLayout.LayoutParams ftLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ftLp.bottomMargin = Theme.dp(this, 12);
        formTitle.setLayoutParams(ftLp);
        formCard.addView(formTitle);

        formCard.addView(makeFieldLabel("Nama Latihan"));
        inputExName = makeEditText("Contoh: Push-Up, Lari Pagi, Bench Press", WorkoutLogic.MAX_NAME_LEN);
        formCard.addView(inputExName);

        exErrorText = makeErrorLabel();
        formCard.addView(exErrorText);
        inputExName.addTextChangedListener(new SimpleWatcher(() -> exErrorText.setVisibility(View.GONE)));

        // Category chips
        formCard.addView(makeSpacedLabel("Kategori"));
        String[] catLabels = WorkoutLogic.CATEGORIES.toArray(new String[0]);
        formCard.addView(makeChipScroll(catLabels, catLabels, categoryChips, val -> {
            selectedCategory = val;
            refreshChipSelection(categoryChips, selectedCategory);
        }));

        // Type chips
        formCard.addView(makeSpacedLabel("Tipe Pengukuran"));
        formCard.addView(makeChipScroll(new String[]{"Set & Rep", "Durasi"},
                new String[]{ExerciseItem.TYPE_SETS_REPS, ExerciseItem.TYPE_DURATION}, typeChips, val -> {
                    selectedType = val;
                    refreshChipSelection(typeChips, selectedType);
                    refreshTypeBoxes();
                }));

        // Metric inputs: sets & reps
        setsRepsBox = new LinearLayout(this);
        setsRepsBox.setOrientation(LinearLayout.HORIZONTAL);
        inputSets = makeNumberEditText("3", 2, false);
        inputReps = makeNumberEditText("12", 3, false);
        inputWeight = makeNumberEditText("0", 6, true);
        setsRepsBox.addView(makeLabeledField("Set", inputSets, 0), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        setsRepsBox.addView(makeLabeledField("Rep", inputReps, 8), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        setsRepsBox.addView(makeLabeledField("Beban kg", inputWeight, 8), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = Theme.dp(this, 14);
        formCard.addView(setsRepsBox, srLp);

        // Metric inputs: duration
        durationBox = new LinearLayout(this);
        durationBox.setOrientation(LinearLayout.HORIZONTAL);
        inputDuration = makeNumberEditText("20", 4, false);
        inputDistance = makeNumberEditText("0", 6, true);
        durationBox.addView(makeLabeledField("Menit", inputDuration, 0), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        durationBox.addView(makeLabeledField("Jarak km (Opsional)", inputDistance, 8), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams duLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        duLp.topMargin = Theme.dp(this, 14);
        formCard.addView(durationBox, duLp);

        // Session chips
        formCard.addView(makeSpacedLabel("Sesi Latihan"));
        formCard.addView(makeChipScroll(new String[]{"Bebas", "Pagi", "Siang", "Sore", "Malam"},
                new String[]{"", "Pagi", "Siang", "Sore", "Malam"}, sessionChips, val -> {
                    selectedSession = val;
                    refreshChipSelection(sessionChips, selectedSession);
                }));

        // Placement selector (add mode only)
        placeLabel = makeSpacedLabel("Posisi Urutan");
        formCard.addView(placeLabel);
        placeRow = new LinearLayout(this);
        placeRow.setOrientation(LinearLayout.HORIZONTAL);
        chipPlaceBottom = makeChip("Urutan Terbawah", true);
        chipPlaceTop = makeChip("Prioritas #1", false);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 38));
        pbLp.rightMargin = Theme.dp(this, 8);
        chipPlaceBottom.setLayoutParams(pbLp);
        chipPlaceTop.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 38)));
        chipPlaceBottom.setOnClickListener(v -> {
            placeAtTop = false;
            styleChip(chipPlaceBottom, true);
            styleChip(chipPlaceTop, false);
        });
        chipPlaceTop.setOnClickListener(v -> {
            placeAtTop = true;
            styleChip(chipPlaceBottom, false);
            styleChip(chipPlaceTop, true);
        });
        placeRow.addView(chipPlaceBottom);
        placeRow.addView(chipPlaceTop);
        formCard.addView(placeRow);

        submitBtn = makePrimaryButton("+ Tambah Latihan");
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 52));
        subLp.topMargin = Theme.dp(this, 18);
        submitBtn.setLayoutParams(subLp);
        submitBtn.setOnClickListener(v -> handleSubmitExercise());
        formCard.addView(submitBtn);

        cancelEditBtn = makeSecondaryButton("Batal Ubah", false);
        LinearLayout.LayoutParams ceLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 48));
        ceLp.topMargin = Theme.dp(this, 10);
        cancelEditBtn.setLayoutParams(ceLp);
        cancelEditBtn.setOnClickListener(v -> resetExerciseForm());
        formCard.addView(cancelEditBtn);

        col.addView(formCard);

        // List heading
        TextView listTitle = makeListHeading("Daftar Latihan Aktif");
        col.addView(listTitle);

        manageListContainer = new LinearLayout(this);
        manageListContainer.setOrientation(LinearLayout.VERTICAL);
        col.addView(manageListContainer);

        manageEmptyText = new TextView(this);
        manageEmptyText.setText("Belum ada latihan terdaftar. Tambahkan melalui form di atas.");
        manageEmptyText.setGravity(Gravity.CENTER);
        manageEmptyText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        manageEmptyText.setTextColor(Theme.TEXT_SECONDARY);
        int ep = Theme.dp(this, 24);
        manageEmptyText.setPadding(ep, ep, ep, ep);
        manageEmptyText.setBackground(Theme.dashedBox(
                Theme.BG_SURFACE, Theme.BORDER_ACCENT,
                Math.max(1, Theme.dp(this, 1)),
                Theme.dpf(this, 6), Theme.dpf(this, 4), Theme.dpf(this, 16)));
        col.addView(manageEmptyText);

        // Bulk actions
        manageBulkBox = new LinearLayout(this);
        manageBulkBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mbLp.topMargin = Theme.dp(this, 22);
        manageBulkBox.setLayoutParams(mbLp);

        TextView btnResetToday = makeSecondaryButton("Reset Sesi Hari Ini", false);
        btnResetToday.setOnClickListener(v -> showConfirmDialog(
                "Reset Sesi Hari Ini?",
                "Catatan latihan untuk hari ini akan dikosongkan. Riwayat hari-hari sebelumnya tetap aman.",
                "Reset",
                () -> {
                    repo.resetTodayLogs();
                    renderActiveScreen();
                    showSnackbar("Sesi hari ini berhasil direset", null, null);
                }));
        manageBulkBox.addView(btnResetToday, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 50)));

        TextView btnDeleteAll = makeSecondaryButton("Hapus Semua Latihan", true);
        LinearLayout.LayoutParams daLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 50));
        daLp.topMargin = Theme.dp(this, 10);
        btnDeleteAll.setLayoutParams(daLp);
        btnDeleteAll.setOnClickListener(v -> showConfirmDialog(
                "Hapus Semua Latihan?",
                "Seluruh " + repo.getTotalExerciseCount()
                        + " latihan akan dihapus dari daftar (riwayat tetap tersimpan).",
                "Hapus Semua",
                () -> {
                    repo.deleteAllExercises();
                    resetExerciseForm();
                    renderActiveScreen();
                    showSnackbar("Semua latihan telah dihapus", null, null);
                }));
        manageBulkBox.addView(btnDeleteAll);
        col.addView(manageBulkBox);

        manageView.addView(col);
        resetExerciseForm();
    }

    private TextView makeSpacedLabel(String text) {
        TextView lbl = makeFieldLabel(text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(this, 14);
        lp.bottomMargin = Theme.dp(this, 6);
        lbl.setLayoutParams(lp);
        return lbl;
    }

    private interface ChipSelect {
        void onSelect(String value);
    }

    private HorizontalScrollView makeChipScroll(String[] labels, String[] values, List<TextView> store,
                                                final ChipSelect onSelect) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        store.clear();
        for (int i = 0; i < labels.length; i++) {
            final String val = values[i];
            TextView chip = makeChip(labels[i], false);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 38));
            if (i < labels.length - 1) cLp.rightMargin = Theme.dp(this, 8);
            chip.setLayoutParams(cLp);
            chip.setTag(val);
            chip.setOnClickListener(v -> onSelect.onSelect(val));
            store.add(chip);
            row.addView(chip);
        }
        scroll.addView(row);
        return scroll;
    }

    private void refreshChipSelection(List<TextView> chips, String selected) {
        for (TextView tv : chips) {
            styleChip(tv, selected.equals(tv.getTag()));
        }
    }

    private void refreshTypeBoxes() {
        boolean sr = ExerciseItem.TYPE_SETS_REPS.equals(selectedType);
        setsRepsBox.setVisibility(sr ? View.VISIBLE : View.GONE);
        durationBox.setVisibility(sr ? View.GONE : View.VISIBLE);
    }

    private void refreshExerciseFormChips() {
        refreshChipSelection(categoryChips, selectedCategory);
        refreshChipSelection(typeChips, selectedType);
        refreshChipSelection(sessionChips, selectedSession);
        refreshTypeBoxes();
        styleChip(chipPlaceBottom, !placeAtTop);
        styleChip(chipPlaceTop, placeAtTop);
    }

    private void resetExerciseForm() {
        editingId = null;
        selectedCategory = WorkoutLogic.CATEGORIES.get(0);
        selectedType = ExerciseItem.TYPE_SETS_REPS;
        selectedSession = "";
        placeAtTop = false;
        inputExName.setText("");
        inputSets.setText("3");
        inputReps.setText("12");
        inputWeight.setText("");
        inputDuration.setText("20");
        inputDistance.setText("");
        exErrorText.setVisibility(View.GONE);
        formTitle.setText("Tambah Latihan Baru");
        submitBtn.setText("+ Tambah Latihan");
        cancelEditBtn.setVisibility(View.GONE);
        placeLabel.setVisibility(View.VISIBLE);
        placeRow.setVisibility(View.VISIBLE);
        refreshExerciseFormChips();
    }

    private void startEditExercise(ExerciseItem ex) {
        editingId = ex.id;
        selectedCategory = ex.category;
        selectedType = ex.type;
        selectedSession = ex.session;
        inputExName.setText(ex.name);
        inputExName.setSelection(inputExName.getText().length());
        if (ex.isSetsReps()) {
            inputSets.setText(String.valueOf(ex.targetSets));
            inputReps.setText(String.valueOf(ex.targetReps));
            inputWeight.setText(ex.targetWeightKg > 0 ? WorkoutLogic.formatDecimal(ex.targetWeightKg) : "");
            inputDuration.setText("20");
            inputDistance.setText("");
        } else {
            inputDuration.setText(String.valueOf(ex.targetDurationMin));
            inputDistance.setText(ex.targetDistanceKm > 0 ? WorkoutLogic.formatDecimal(ex.targetDistanceKm) : "");
            inputSets.setText("3");
            inputReps.setText("12");
            inputWeight.setText("");
        }
        exErrorText.setVisibility(View.GONE);
        formTitle.setText("Ubah Latihan");
        submitBtn.setText("Simpan Perubahan");
        cancelEditBtn.setVisibility(View.VISIBLE);
        placeLabel.setVisibility(View.GONE);
        placeRow.setVisibility(View.GONE);
        refreshExerciseFormChips();
        manageView.post(() -> manageView.scrollTo(0, 0));
    }

    private void handleSubmitExercise() {
        String name = inputExName.getText().toString();
        int sets = 0;
        int reps = 0;
        double weight = 0.0;
        int dur = 0;
        double dist = 0.0;
        if (ExerciseItem.TYPE_SETS_REPS.equals(selectedType)) {
            sets = WorkoutLogic.parsePositiveInt(inputSets.getText().toString(), 99);
            reps = WorkoutLogic.parsePositiveInt(inputReps.getText().toString(), 999);
            weight = WorkoutLogic.parsePositiveDouble(inputWeight.getText().toString(), 999);
            if (sets < 1) { showFieldError(exErrorText, "Set harus berupa angka 1–99."); return; }
            if (reps < 1) { showFieldError(exErrorText, "Rep harus berupa angka 1–999."); return; }
            if (Double.isNaN(weight)) { showFieldError(exErrorText, "Beban harus berupa angka 0–999 kg."); return; }
        } else {
            dur = WorkoutLogic.parsePositiveInt(inputDuration.getText().toString(), 1440);
            dist = WorkoutLogic.parsePositiveDouble(inputDistance.getText().toString(), 999);
            if (dur < 1) { showFieldError(exErrorText, "Durasi harus berupa angka 1–1440 menit."); return; }
            if (Double.isNaN(dist)) { showFieldError(exErrorText, "Jarak harus berupa angka 0–999 km."); return; }
        }
        try {
            boolean wasEditing = editingId != null;
            if (wasEditing) {
                repo.updateExercise(editingId, name, selectedCategory, selectedType, sets, reps, weight,
                        dur, dist, selectedSession);
            } else {
                repo.addExercise(name, selectedCategory, selectedType, sets, reps, weight,
                        dur, dist, selectedSession, placeAtTop);
            }
            hideKeyboard();
            resetExerciseForm();
            renderActiveScreen();
            showSnackbar(wasEditing ? "Latihan berhasil diperbarui" : "Latihan berhasil ditambahkan", null, null);
        } catch (IllegalArgumentException ex) {
            showFieldError(exErrorText, ex.getMessage());
        }
    }

    private void renderManage() {
        manageListContainer.removeAllViews();
        List<ExerciseItem> all = repo.getExercises();
        int gap = Theme.dp(this, 10);
        for (int i = 0; i < all.size(); i++) {
            ExerciseCardView card = new ExerciseCardView(
                    this, all.get(i), null, i + 1, all.size(),
                    ExerciseCardView.MODE_MANAGE, false, cardListener);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < all.size() - 1) lp.bottomMargin = gap;
            manageListContainer.addView(card, lp);
        }
        manageEmptyText.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
        manageBulkBox.setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /* ==================== SCREEN 4: URUTAN LATIHAN ==================== */

    private void buildPriorityView() {
        priorityDragList = new DragReorderListView(this);
        priorityDragList.setDragEnabled(true);
        priorityDragList.setOnReorderListener(orderedIds -> {
            repo.reorderExercises(orderedIds);
            renderPriority();
            showSnackbar("Urutan latihan tersimpan", null, null);
        });

        LinearLayout header = priorityDragList.getHeaderContainer();
        header.addView(makeSectionHeading("Urutan Latihan",
                "Tahan & seret ikon ⋮⋮ ke atas atau bawah untuk menentukan urutan sesi. #1 dikerjakan paling awal."));

        LinearLayout footer = priorityDragList.getFooterContainer();
        priorityEmptyBox = new LinearLayout(this);
        priorityEmptyBox.setOrientation(LinearLayout.VERTICAL);
        priorityEmptyBox.setGravity(Gravity.CENTER);
        int ep = Theme.dp(this, 28);
        priorityEmptyBox.setPadding(ep, ep, ep, ep);
        priorityEmptyBox.setBackground(Theme.dashedBox(
                Theme.BG_SURFACE, Theme.BORDER_ACCENT,
                Math.max(1, Theme.dp(this, 1)),
                Theme.dpf(this, 6), Theme.dpf(this, 4), Theme.dpf(this, 16)));

        TextView emptyTv = new TextView(this);
        emptyTv.setText("Belum ada latihan untuk diurutkan.");
        emptyTv.setGravity(Gravity.CENTER);
        emptyTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        emptyTv.setTextColor(Theme.TEXT_SECONDARY);
        priorityEmptyBox.addView(emptyTv);

        TextView addBtn = makePrimaryButton("+ Tambah Latihan");
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 46));
        abLp.topMargin = Theme.dp(this, 14);
        addBtn.setPadding(Theme.dp(this, 22), 0, Theme.dp(this, 22), 0);
        addBtn.setLayoutParams(abLp);
        addBtn.setOnClickListener(v -> switchNav(SidebarDrawerLayout.NAV_MANAGE));
        priorityEmptyBox.addView(addBtn);

        footer.addView(priorityEmptyBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void renderPriority() {
        List<ExerciseItem> all = repo.getExercises();
        List<ExerciseCardView> cards = new ArrayList<>(all.size());
        for (int i = 0; i < all.size(); i++) {
            cards.add(new ExerciseCardView(
                    this, all.get(i), null, i + 1, all.size(),
                    ExerciseCardView.MODE_PRIORITY, true, cardListener));
        }
        priorityDragList.setCards(cards);
        priorityEmptyBox.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /* ==================== SCREEN 5: PROFIL PENGGUNA (FOTO & USERNAME) ==================== */

    private void buildProfileView() {
        profileView = new ScrollView(this);
        profileView.setFillViewport(true);
        profileView.setVerticalScrollBarEnabled(false);
        int pad = Theme.dp(this, 16);
        profileView.setPadding(pad, pad, pad, Theme.dp(this, 44));
        profileView.setClipToPadding(false);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        col.addView(makeSectionHeading("Profil Pengguna",
                "Atur foto profil dan nama panggilan yang tampil di Dashboard serta Sidebar."));

        // Live Avatar & Greeting Preview Card
        LinearLayout previewCard = new LinearLayout(this);
        previewCard.setOrientation(LinearLayout.VERTICAL);
        previewCard.setGravity(Gravity.CENTER);
        previewCard.setBackground(Theme.heroBackground(this));
        int pp = Theme.dp(this, 22);
        previewCard.setPadding(pp, pp, pp, pp);
        LinearLayout.LayoutParams pvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pvLp.bottomMargin = Theme.dp(this, 16);
        previewCard.setLayoutParams(pvLp);

        profileAvatarView = new AvatarView(this);
        int avSz = Theme.dp(this, 96);
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSz, avSz);
        avLp.bottomMargin = Theme.dp(this, 12);
        profileAvatarView.setLayoutParams(avLp);
        profileAvatarView.setContentDescription("Ketuk untuk memilih foto profil");
        profileAvatarView.setOnClickListener(v -> startPickAvatar());
        previewCard.addView(profileAvatarView);

        TextView pvSub = new TextView(this);
        pvSub.setText("PRATINJAU SAPAAN DASHBOARD");
        pvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        pvSub.setTypeface(Typeface.DEFAULT_BOLD);
        pvSub.setLetterSpacing(0.12f);
        pvSub.setTextColor(Theme.ACCENT_BRIGHT);
        previewCard.addView(pvSub);

        profilePreviewText = new TextView(this);
        profilePreviewText.setGravity(Gravity.CENTER);
        profilePreviewText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        profilePreviewText.setTypeface(Typeface.DEFAULT_BOLD);
        profilePreviewText.setTextColor(Theme.TEXT_PRIMARY);
        LinearLayout.LayoutParams pptLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pptLp.topMargin = Theme.dp(this, 5);
        profilePreviewText.setLayoutParams(pptLp);
        previewCard.addView(profilePreviewText);

        LinearLayout avatarBtnRow = new LinearLayout(this);
        avatarBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        avatarBtnRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams abRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        abRowLp.topMargin = Theme.dp(this, 14);
        avatarBtnRow.setLayoutParams(abRowLp);

        TextView btnPickPhoto = makePrimaryButton("Pilih Foto Profil");
        btnPickPhoto.setPadding(Theme.dp(this, 18), 0, Theme.dp(this, 18), 0);
        btnPickPhoto.setOnClickListener(v -> startPickAvatar());
        avatarBtnRow.addView(btnPickPhoto, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 44)));

        btnRemoveAvatar = makeSecondaryButton("Hapus Foto", true);
        btnRemoveAvatar.setPadding(Theme.dp(this, 16), 0, Theme.dp(this, 16), 0);
        LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 44));
        rmLp.leftMargin = Theme.dp(this, 8);
        btnRemoveAvatar.setLayoutParams(rmLp);
        btnRemoveAvatar.setOnClickListener(v -> {
            repo.clearAvatar();
            renderActiveScreen();
            showSnackbar("Foto profil dihapus", null, null);
        });
        avatarBtnRow.addView(btnRemoveAvatar);

        previewCard.addView(avatarBtnRow);
        col.addView(previewCard);

        // Username Form Card
        LinearLayout formCard = makeSurfaceCard();
        formCard.addView(makeFieldLabel("Username / Nama Panggilan"));

        inputUsername = makeEditText("Masukkan nama panggilan", WorkoutLogic.MAX_USERNAME_LEN);
        inputUsername.setImeOptions(EditorInfo.IME_ACTION_DONE);
        formCard.addView(inputUsername);

        usernameCounter = new TextView(this);
        usernameCounter.setGravity(Gravity.END);
        usernameCounter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        usernameCounter.setTextColor(Theme.TEXT_MUTED);
        LinearLayout.LayoutParams cntLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cntLp.topMargin = Theme.dp(this, 4);
        usernameCounter.setLayoutParams(cntLp);
        formCard.addView(usernameCounter);

        usernameErrorText = makeErrorLabel();
        formCard.addView(usernameErrorText);

        inputUsername.addTextChangedListener(new SimpleWatcher(() -> {
            usernameErrorText.setVisibility(View.GONE);
            updateProfilePreview();
        }));

        TextView saveBtn = makePrimaryButton("Simpan Username");
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 52));
        svLp.topMargin = Theme.dp(this, 14);
        saveBtn.setLayoutParams(svLp);
        saveBtn.setOnClickListener(v -> saveUsername());
        formCard.addView(saveBtn);

        col.addView(formCard);
        profileView.addView(col);
    }

    private void startPickAvatar() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQ_PICK_AVATAR);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak dapat membuka galeri foto.", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateProfilePreview() {
        String raw = inputUsername != null && inputUsername.getText() != null
                ? inputUsername.getText().toString() : "";
        String cleaned = WorkoutLogic.cleanText(raw, WorkoutLogic.MAX_USERNAME_LEN);
        String display = cleaned.isEmpty() ? repo.getUsername() : cleaned;
        if (profileAvatarView != null) {
            profileAvatarView.bind(display, repo.getAvatarBitmap());
        }
        if (btnRemoveAvatar != null) {
            btnRemoveAvatar.setVisibility(repo.hasAvatar() ? View.VISIBLE : View.GONE);
        }
        if (usernameCounter != null) {
            usernameCounter.setText(raw.length() + "/" + WorkoutLogic.MAX_USERNAME_LEN);
        }
        if (profilePreviewText != null) {
            String greet = WorkoutLogic.getGreetingByHour(LocalTime.now().getHour());
            profilePreviewText.setText(greet + ", " + (cleaned.isEmpty() ? "..." : cleaned));
        }
    }

    private void saveUsername() {
        try {
            repo.setUsername(inputUsername.getText().toString());
            hideKeyboard();
            switchNav(SidebarDrawerLayout.NAV_DASHBOARD);
            showSnackbar("Profil berhasil diperbarui", null, null);
        } catch (IllegalArgumentException ex) {
            usernameErrorText.setText(ex.getMessage());
            usernameErrorText.setVisibility(View.VISIBLE);
        }
    }

    /* ==================== SCREEN 6: BACKUP LOKAL ==================== */

    private void buildBackupView() {
        backupView = new ScrollView(this);
        backupView.setFillViewport(true);
        backupView.setVerticalScrollBarEnabled(false);
        int pad = Theme.dp(this, 16);
        backupView.setPadding(pad, pad, pad, Theme.dp(this, 44));
        backupView.setClipToPadding(false);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        col.addView(makeSectionHeading("Penyimpanan & Backup Lokal",
                "Aplikasi ini berjalan 100% offline di HP kamu tanpa koneksi maupun izin internet."));

        LinearLayout statusCard = makeSurfaceCard();
        TextView badge = new TextView(this);
        badge.setText("AKTIF • PENYIMPANAN INTERNAL ANDROID");
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(Theme.ACCENT_BRIGHT);
        badge.setPadding(Theme.dp(this, 12), Theme.dp(this, 5), Theme.dp(this, 12), Theme.dp(this, 5));
        badge.setBackground(Theme.roundedBox(Theme.BG_ACCENT_SOFT, Theme.BORDER_ACCENT,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 999)));
        statusCard.addView(badge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        backupStatsText = new TextView(this);
        backupStatsText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        backupStatsText.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = Theme.dp(this, 12);
        backupStatsText.setLayoutParams(stLp);
        statusCard.addView(backupStatsText);
        col.addView(statusCard);

        LinearLayout actionCard = makeSurfaceCard();
        TextView cardTitle = new TextView(this);
        cardTitle.setText("Cadangkan & Pulihkan Data (.json)");
        cardTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        cardTitle.setTypeface(Typeface.DEFAULT_BOLD);
        cardTitle.setTextColor(Theme.TEXT_PRIMARY);
        actionCard.addView(cardTitle);

        TextView cardDesc = new TextView(this);
        cardDesc.setText("Simpan salinan program latihan, riwayat sesi, target mingguan, foto profil, dan username ke folder Download/Dokumen di HP sebagai cadangan.");
        cardDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        cardDesc.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams cdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cdLp.topMargin = Theme.dp(this, 6);
        cdLp.bottomMargin = Theme.dp(this, 16);
        cardDesc.setLayoutParams(cdLp);
        actionCard.addView(cardDesc);

        TextView btnExport = makePrimaryButton("Simpan Backup (.json)");
        btnExport.setOnClickListener(v -> startExportBackup());
        actionCard.addView(btnExport, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 50)));

        TextView btnImport = makeSecondaryButton("Pulihkan dari File Backup (.json)", false);
        LinearLayout.LayoutParams imLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 50));
        imLp.topMargin = Theme.dp(this, 10);
        btnImport.setLayoutParams(imLp);
        btnImport.setOnClickListener(v -> startImportBackup());
        actionCard.addView(btnImport);

        col.addView(actionCard);
        backupView.addView(col);
    }

    private void startExportBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            String fn = "movin-backup-" + WorkoutLogic.getLocalDateKey(LocalDate.now()) + ".json";
            intent.putExtra(Intent.EXTRA_TITLE, fn);
            startActivityForResult(intent, REQ_EXPORT_JSON);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak dapat membuka pemilih file.", Toast.LENGTH_SHORT).show();
        }
    }

    private void startImportBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT_JSON);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak dapat membuka pemilih file.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_PICK_AVATAR) {
            try {
                repo.setAvatarFromUri(uri);
                renderActiveScreen();
                showSnackbar("Foto profil berhasil diperbarui", null, null);
            } catch (IllegalArgumentException e) {
                showSnackbar(e.getMessage(), null, null);
            }
        } else if (requestCode == REQ_EXPORT_JSON) {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    os.write(repo.exportBackupJson().getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    showSnackbar("File backup berhasil disimpan", null, null);
                }
            } catch (Exception e) {
                showSnackbar("Gagal menyimpan file backup", null, null);
            }
        } else if (requestCode == REQ_IMPORT_JSON) {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return;
                BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                WorkoutRepository.ImportResult res = repo.importBackupJson(sb.toString());
                resetExerciseForm();
                renderActiveScreen();
                showSnackbar("Berhasil memulihkan " + res.exerciseCount + " latihan & "
                        + res.logCount + " riwayat", null, null);
            } catch (Exception e) {
                showSnackbar("File backup tidak valid", null, null);
            }
        }
    }

    /* ==================== DIALOGS ==================== */

    private void showConfirmDialog(String titleText, String messageText, String confirmLabel, Runnable onConfirm) {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Theme.dp(this, 20);
        box.setPadding(p, p, p, p);
        box.setBackground(Theme.roundedBox(Theme.BG_SURFACE, Theme.BORDER_ACCENT,
                Math.max(2, Theme.dp(this, 1.5f)), Theme.dpf(this, 20)));

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Theme.TEXT_PRIMARY);
        box.addView(title);

        TextView msg = new TextView(this);
        msg.setText(messageText);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        msg.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = Theme.dp(this, 8);
        mLp.bottomMargin = Theme.dp(this, 18);
        msg.setLayoutParams(mLp);
        box.addView(msg);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView cancelBtn = makeSecondaryButton("Batal", false);
        cancelBtn.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f);
        cLp.rightMargin = Theme.dp(this, 8);
        btnRow.addView(cancelBtn, cLp);

        TextView okBtn = makePrimaryButton(confirmLabel);
        okBtn.setOnClickListener(v -> {
            dlg.dismiss();
            if (onConfirm != null) onConfirm.run();
        });
        btnRow.addView(okBtn, new LinearLayout.LayoutParams(0, Theme.dp(this, 48), 1f));
        box.addView(btnRow);

        dlg.setContentView(box);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int w = Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f);
            dlg.getWindow().setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dlg.show();
    }

    /* ==================== UI FACTORY HELPERS ==================== */

    private LinearLayout makeSectionHeading(String title, String subtitle) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dp(this, 14);
        wrap.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Theme.TEXT_PRIMARY);
        wrap.addView(t);

        TextView s = new TextView(this);
        s.setText(subtitle);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        s.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = Theme.dp(this, 4);
        s.setLayoutParams(sLp);
        wrap.addView(s);
        return wrap;
    }

    private LinearLayout makeSurfaceCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = Theme.dp(this, 16);
        card.setPadding(p, p, p, p);
        card.setBackground(Theme.roundedBox(Theme.BG_SURFACE, Theme.BORDER_DARK,
                Math.max(1, Theme.dp(this, 1)), Theme.dpf(this, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dp(this, 16);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView makeFieldLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Theme.TEXT_SECONDARY);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Theme.dp(this, 6);
        tv.setLayoutParams(lp);
        return tv;
    }

    private LinearLayout makeLabeledField(String label, EditText input, int leftMarginDp) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        if (leftMarginDp > 0) {
            wrap.setPadding(Theme.dp(this, leftMarginDp), 0, 0, 0);
        }
        wrap.addView(makeFieldLabel(label));
        wrap.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    private EditText makeEditText(String hint, int maxLen) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(Theme.TEXT_MUTED);
        et.setTextColor(Theme.TEXT_PRIMARY);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLen)});
        et.setPadding(Theme.dp(this, 14), Theme.dp(this, 12), Theme.dp(this, 14), Theme.dp(this, 12));
        et.setMinimumHeight(Theme.dp(this, 50));
        et.setBackground(Theme.inputBackground(this));
        return et;
    }

    private EditText makeNumberEditText(String hint, int maxLen, boolean decimal) {
        EditText et = makeEditText(hint, maxLen);
        int type = InputType.TYPE_CLASS_NUMBER;
        if (decimal) type |= InputType.TYPE_NUMBER_FLAG_DECIMAL;
        et.setInputType(type);
        et.setGravity(Gravity.CENTER_VERTICAL);
        return et;
    }

    private TextView makeErrorLabel() {
        TextView tv = new TextView(this);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTextColor(Theme.ACCENT_BRIGHT);
        tv.setVisibility(View.GONE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Theme.dp(this, 5);
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView makeChip(String text, boolean selected) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(Theme.dp(this, 16), 0, Theme.dp(this, 16), 0);
        styleChip(tv, selected);
        return tv;
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setTextColor(selected ? Theme.TEXT_ON_ACCENT : Theme.TEXT_SECONDARY);
        chip.setBackground(Theme.chipDrawable(this, selected));
    }

    private TextView makePrimaryButton(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Theme.TEXT_ON_ACCENT);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(Theme.primaryButton(this));
        return tv;
    }

    private TextView makeSecondaryButton(String label, boolean accentOutline) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(accentOutline ? Theme.ACCENT_BRIGHT : Theme.TEXT_PRIMARY);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(accentOutline ? Theme.dangerButton(this) : Theme.ghostButton(this));
        return tv;
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
            focus.clearFocus();
        }
    }

    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable onChanged;

        SimpleWatcher(Runnable onChanged) {
            this.onChanged = onChanged;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            if (onChanged != null) onChanged.run();
        }

        @Override
        public void afterTextChanged(Editable s) {}
    }
}
