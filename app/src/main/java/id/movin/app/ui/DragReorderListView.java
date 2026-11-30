package id.movin.app.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;

/**
 * Smooth 120Hz native touch drag-and-drop list container with header/footer scroll support.
 */
public final class DragReorderListView extends FrameLayout {

    public interface OnReorderListener {
        void onReordered(List<String> orderedIds);
    }

    private final ScrollView scrollView;
    private final LinearLayout headerContainer;
    private final LinearLayout itemsContainer;
    private final LinearLayout footerContainer;
    private final ImageView dragShadow;

    private OnReorderListener reorderListener;
    private boolean dragEnabled = true;

    private boolean isDragging = false;
    private ExerciseCardView draggedCard = null;
    private Bitmap shadowBitmap = null;
    private int currentDragIndex = -1;
    private final List<String> initialIds = new ArrayList<>();
    private float grabOffsetY = 0f;
    private float lastRawY = 0f;
    private final int[] tmpLoc = new int[2];
    private final int[] selfLoc = new int[2];

    private final Runnable autoScrollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isDragging || draggedCard == null) return;
            getLocationOnScreen(selfLoc);
            int zone = Theme.dp(getContext(), 76);
            int maxStep = Theme.dp(getContext(), 11);
            float relY = lastRawY - selfLoc[1];
            int dy = 0;
            if (relY < zone) {
                float factor = Math.max(0.15f, Math.min(1f, (zone - relY) / zone));
                dy = -Math.round(maxStep * factor);
            } else if (relY > getHeight() - zone) {
                float factor = Math.max(0.15f, Math.min(1f, (relY - (getHeight() - zone)) / zone));
                dy = Math.round(maxStep * factor);
            }
            if (dy != 0 && scrollView.canScrollVertically(dy)) {
                scrollView.scrollBy(0, dy);
                evaluateSwap(lastRawY);
            }
            postOnAnimation(this);
        }
    };

    public DragReorderListView(Context ctx) {
        super(ctx);
        scrollView = new ScrollView(ctx);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setVerticalScrollBarEnabled(false);
        int padH = Theme.dp(ctx, 16);
        int padTop = Theme.dp(ctx, 16);
        int padBot = Theme.dp(ctx, 44);
        scrollView.setPadding(padH, padTop, padH, padBot);

        LinearLayout column = new LinearLayout(ctx);
        column.setOrientation(LinearLayout.VERTICAL);

        headerContainer = new LinearLayout(ctx);
        headerContainer.setOrientation(LinearLayout.VERTICAL);
        column.addView(headerContainer, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        itemsContainer = new LinearLayout(ctx);
        itemsContainer.setOrientation(LinearLayout.VERTICAL);
        column.addView(itemsContainer, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        footerContainer = new LinearLayout(ctx);
        footerContainer.setOrientation(LinearLayout.VERTICAL);
        column.addView(footerContainer, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        scrollView.addView(column, new ScrollView.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        addView(scrollView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        dragShadow = new ImageView(ctx);
        dragShadow.setVisibility(GONE);
        dragShadow.setScaleType(ImageView.ScaleType.FIT_XY);
        dragShadow.setElevation(Theme.dpf(ctx, 18));
        addView(dragShadow, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
    }

    public LinearLayout getHeaderContainer() {
        return headerContainer;
    }

    public ScrollView getScrollView() {
        return scrollView;
    }

    public LinearLayout getFooterContainer() {
        return footerContainer;
    }

    public void setDragEnabled(boolean enabled) {
        this.dragEnabled = enabled;
    }

    public void setOnReorderListener(OnReorderListener listener) {
        this.reorderListener = listener;
    }

    public void setCards(List<ExerciseCardView> cards) {
        if (isDragging) finishDrag(true);
        itemsContainer.removeAllViews();
        int gap = Theme.dp(getContext(), 10);
        for (int i = 0; i < cards.size(); i++) {
            ExerciseCardView card = cards.get(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            if (i < cards.size() - 1) {
                lp.bottomMargin = gap;
            }
            itemsContainer.addView(card, lp);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (!dragEnabled) return super.onInterceptTouchEvent(ev);
        if (isDragging) return true;

        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float rx = ev.getRawX();
            float ry = ev.getRawY();
            int count = itemsContainer.getChildCount();
            if (count > 1) {
                for (int i = 0; i < count; i++) {
                    View child = itemsContainer.getChildAt(i);
                    if (!(child instanceof ExerciseCardView)) continue;
                    ExerciseCardView card = (ExerciseCardView) child;
                    View handle = card.getDragHandleView();
                    if (handle == null || !handle.isShown()) continue;

                    handle.getLocationOnScreen(tmpLoc);
                    if (rx >= tmpLoc[0] && rx <= tmpLoc[0] + handle.getWidth()
                            && ry >= tmpLoc[1] && ry <= tmpLoc[1] + handle.getHeight()) {
                        beginDrag(card, i, ry);
                        return true;
                    }
                }
            }
        }
        return super.onInterceptTouchEvent(ev);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!isDragging) return super.onTouchEvent(ev);
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            lastRawY = ev.getRawY();
            updateShadowPosition(lastRawY);
            evaluateSwap(lastRawY);
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            finishDrag(action == MotionEvent.ACTION_CANCEL);
            return true;
        }
        return true;
    }

    private void beginDrag(ExerciseCardView card, int index, float rawY) {
        isDragging = true;
        draggedCard = card;
        currentDragIndex = index;
        lastRawY = rawY;
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }

        initialIds.clear();
        for (int i = 0; i < itemsContainer.getChildCount(); i++) {
            View ch = itemsContainer.getChildAt(i);
            if (ch instanceof ExerciseCardView) {
                initialIds.add(((ExerciseCardView) ch).getExerciseId());
            }
        }

        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);

        getLocationOnScreen(selfLoc);
        card.getLocationOnScreen(tmpLoc);
        grabOffsetY = rawY - tmpLoc[1];

        rebuildShadowBitmap(card);

        LayoutParams lp = new LayoutParams(card.getWidth(), card.getHeight());
        lp.leftMargin = tmpLoc[0] - selfLoc[0];
        dragShadow.setLayoutParams(lp);
        dragShadow.setScaleX(1.02f);
        dragShadow.setScaleY(1.02f);
        dragShadow.setVisibility(VISIBLE);
        updateShadowPosition(rawY);

        card.setPlaceholderMode(true);
        postOnAnimation(autoScrollRunnable);
    }

    private void rebuildShadowBitmap(ExerciseCardView card) {
        int w = Math.max(1, card.getWidth());
        int h = Math.max(1, card.getHeight());
        if (shadowBitmap != null && !shadowBitmap.isRecycled()) {
            shadowBitmap.recycle();
        }
        shadowBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(shadowBitmap);
        boolean wasPlaceholder = false;
        // Temporarily ensure visible children when capturing
        for (int i = 0; i < card.getChildCount(); i++) {
            if (card.getChildAt(i).getVisibility() == INVISIBLE) {
                wasPlaceholder = true;
                break;
            }
        }
        if (wasPlaceholder) card.setPlaceholderMode(false);
        card.draw(c);
        if (wasPlaceholder) card.setPlaceholderMode(true);

        // Draw glowing green highlight frame around floating dragged card
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        float sw = Math.max(3f, Theme.dpf(getContext(), 2f));
        borderPaint.setStrokeWidth(sw);
        borderPaint.setColor(Theme.ACCENT_BRIGHT);
        float rad = Theme.dpf(getContext(), 16);
        c.drawRoundRect(new RectF(sw / 2f, sw / 2f, w - sw / 2f, h - sw / 2f), rad, rad, borderPaint);

        dragShadow.setImageBitmap(shadowBitmap);
    }

    private void updateShadowPosition(float rawY) {
        getLocationOnScreen(selfLoc);
        float desiredTop = (rawY - grabOffsetY) - selfLoc[1];
        float minTop = 0f;
        float maxTop = Math.max(0f, getHeight() - (draggedCard != null ? draggedCard.getHeight() : 0));
        float clamped = Math.max(minTop, Math.min(maxTop, desiredTop));
        dragShadow.setTranslationY(clamped);
    }

    private void evaluateSwap(float rawY) {
        if (draggedCard == null) return;
        float dragCenterRawY = (rawY - grabOffsetY) + (draggedCard.getHeight() * 0.5f);
        int count = itemsContainer.getChildCount();
        int gap = Theme.dp(getContext(), 10);

        for (int i = 0; i < count; i++) {
            if (i == currentDragIndex) continue;
            View sibling = itemsContainer.getChildAt(i);
            sibling.getLocationOnScreen(tmpLoc);
            float midY = tmpLoc[1] + sibling.getHeight() * 0.5f;

            boolean shouldMove = (i < currentDragIndex && dragCenterRawY < midY)
                    || (i > currentDragIndex && dragCenterRawY > midY);
            if (shouldMove) {
                itemsContainer.removeViewAt(currentDragIndex);
                itemsContainer.addView(draggedCard, i);
                currentDragIndex = i;

                // Keep bottom margins consistent on all rows
                for (int k = 0; k < count; k++) {
                    View v = itemsContainer.getChildAt(k);
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
                    lp.bottomMargin = (k < count - 1) ? gap : 0;
                    v.setLayoutParams(lp);
                }

                // Refresh live priority badges #1..#N
                for (int k = 0; k < count; k++) {
                    View v = itemsContainer.getChildAt(k);
                    if (v instanceof ExerciseCardView) {
                        ((ExerciseCardView) v).updateRank(k + 1, count);
                    }
                }
                rebuildShadowBitmap(draggedCard);
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                break;
            }
        }
    }

    private void finishDrag(boolean cancelled) {
        removeCallbacks(autoScrollRunnable);
        if (draggedCard == null) {
            isDragging = false;
            dragShadow.setVisibility(GONE);
            return;
        }

        final ExerciseCardView finalCard = draggedCard;
        isDragging = false;
        draggedCard = null;

        getLocationOnScreen(selfLoc);
        finalCard.getLocationOnScreen(tmpLoc);
        float targetY = tmpLoc[1] - selfLoc[1];

        List<String> newIds = new ArrayList<>();
        for (int i = 0; i < itemsContainer.getChildCount(); i++) {
            View ch = itemsContainer.getChildAt(i);
            if (ch instanceof ExerciseCardView) {
                newIds.add(((ExerciseCardView) ch).getExerciseId());
            }
        }
        final boolean orderChanged = !cancelled && !newIds.equals(initialIds);

        dragShadow.animate()
                .translationY(targetY)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(110)
                .setInterpolator(new DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        dragShadow.animate().setListener(null);
                        dragShadow.setVisibility(GONE);
                        dragShadow.setImageBitmap(null);
                        if (shadowBitmap != null && !shadowBitmap.isRecycled()) {
                            shadowBitmap.recycle();
                            shadowBitmap = null;
                        }
                        finalCard.setPlaceholderMode(false);
                        if (orderChanged && reorderListener != null) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                            reorderListener.onReordered(newIds);
                        }
                    }
                })
                .start();
    }
}
