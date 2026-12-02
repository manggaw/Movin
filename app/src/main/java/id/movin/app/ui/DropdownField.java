package id.movin.app.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Compact dark-themed native Dropdown selector backed by a styled PopupWindow.
 */
public final class DropdownField extends LinearLayout {

    public interface OnSelectListener {
        void onSelect(String value);
    }

    private final String[] labels;
    private final String[] values;
    private final LinearLayout trigger;
    private final TextView valueText;
    private final IconView arrowIcon;
    private String currentValue;

    public DropdownField(Context ctx, String fieldLabel, String[] labels, String[] values,
                         OnSelectListener listener) {
        super(ctx);
        this.labels = labels;
        this.values = values;
        this.currentValue = values.length > 0 ? values[0] : "";

        setOrientation(VERTICAL);

        TextView lbl = new TextView(ctx);
        lbl.setText(fieldLabel);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        lbl.setTypeface(Theme.fontBodySemi(ctx));
        lbl.setTextColor(Theme.TEXT_SECONDARY);
        LayoutParams lblLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lblLp.bottomMargin = Theme.dp(ctx, 6);
        addView(lbl, lblLp);

        trigger = new LinearLayout(ctx);
        trigger.setOrientation(HORIZONTAL);
        trigger.setGravity(Gravity.CENTER_VERTICAL);
        trigger.setMinimumHeight(Theme.dp(ctx, 48));
        trigger.setPadding(Theme.dp(ctx, 13), 0, Theme.dp(ctx, 11), 0);
        trigger.setBackground(Theme.dropdownBackground(ctx, false));
        trigger.setContentDescription(fieldLabel);

        valueText = new TextView(ctx);
        valueText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        valueText.setTypeface(Theme.fontBodySemi(ctx));
        valueText.setTextColor(Theme.TEXT_PRIMARY);
        valueText.setSingleLine(true);
        valueText.setEllipsize(TextUtils.TruncateAt.END);
        trigger.addView(valueText, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        arrowIcon = new IconView(ctx, IconView.ICON_DOWN, Theme.TEXT_SECONDARY);
        int icSz = Theme.dp(ctx, 18);
        LayoutParams icLp = new LayoutParams(icSz, icSz);
        icLp.leftMargin = Theme.dp(ctx, 6);
        trigger.addView(arrowIcon, icLp);

        trigger.setOnClickListener(v -> showPopup(listener));
        addView(trigger, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        setValue(this.currentValue);
    }

    public void setValue(String value) {
        this.currentValue = value != null ? value : "";
        String matchedLabel = labels.length > 0 ? labels[0] : "";
        for (int i = 0; i < values.length && i < labels.length; i++) {
            if (this.currentValue.equals(values[i])) {
                matchedLabel = labels[i];
                break;
            }
        }
        valueText.setText(matchedLabel);
    }

    public String getValue() {
        return currentValue;
    }

    private void hideSoftKeyboard() {
        Context ctx = getContext();
        if (ctx instanceof Activity) {
            View focus = ((Activity) ctx).getCurrentFocus();
            if (focus != null) {
                InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
                }
                focus.clearFocus();
            }
        }
    }

    private void showPopup(final OnSelectListener listener) {
        hideSoftKeyboard();
        final Context ctx = getContext();

        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(Theme.popupMenuBackground(ctx));
        int p = Theme.dp(ctx, 6);
        scroll.setPadding(p, p, p, p);

        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int popupW = Math.max(trigger.getWidth(), Theme.dp(ctx, 172));
        final PopupWindow popup = new PopupWindow(
                scroll, popupW, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setElevation(Theme.dpf(ctx, 18));

        for (int i = 0; i < labels.length && i < values.length; i++) {
            final String optLabel = labels[i];
            final String optVal = values[i];
            boolean selected = optVal.equals(currentValue);

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(Theme.dp(ctx, 44));
            row.setPadding(Theme.dp(ctx, 12), Theme.dp(ctx, 8), Theme.dp(ctx, 12), Theme.dp(ctx, 8));
            row.setBackground(Theme.ripple(
                    selected ? Theme.BG_ACCENT_SOFT : 0x00000000,
                    0, 0, Theme.dpf(ctx, 10), Theme.RIPPLE_ACCENT));

            TextView tv = new TextView(ctx);
            tv.setText(optLabel);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            tv.setTypeface(selected ? Theme.fontBodyBold(ctx) : Theme.fontBody(ctx));
            tv.setTextColor(selected ? Theme.ACCENT_BRIGHT : Theme.TEXT_PRIMARY);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(tv, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

            if (selected) {
                IconView check = new IconView(ctx, IconView.ICON_CHECK, Theme.ACCENT_BRIGHT);
                int cSz = Theme.dp(ctx, 16);
                LayoutParams cLp = new LayoutParams(cSz, cSz);
                cLp.leftMargin = Theme.dp(ctx, 8);
                row.addView(check, cLp);
            }

            row.setOnClickListener(v -> {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                setValue(optVal);
                popup.dismiss();
                if (listener != null) listener.onSelect(optVal);
            });

            LayoutParams rLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            if (i < labels.length - 1) {
                rLp.bottomMargin = Theme.dp(ctx, 2);
            }
            list.addView(row, rLp);
        }

        trigger.setBackground(Theme.dropdownBackground(ctx, true));
        arrowIcon.setColor(Theme.ACCENT_BRIGHT);
        arrowIcon.animate().rotation(180f).setDuration(150).start();

        popup.setOnDismissListener(() -> {
            trigger.setBackground(Theme.dropdownBackground(ctx, false));
            arrowIcon.setColor(Theme.TEXT_SECONDARY);
            arrowIcon.animate().rotation(0f).setDuration(150).start();
        });

        popup.showAsDropDown(trigger, 0, Theme.dp(ctx, 4));
    }
}
