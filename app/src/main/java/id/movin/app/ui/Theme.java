package id.movin.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import id.movin.app.R;

/**
 * Movin' v2 Color Palette (#0D0A0B, #454955, #F3EFF5, #72B01D, #3F7D20)
 * & Typography System (Barlow Condensed + Plus Jakarta Sans).
 */
public final class Theme {
    // Core 5 template swatches
    public static final int BG_VOID = 0xFF0D0A0B;
    public static final int SLATE = 0xFF454955;
    public static final int LIGHT = 0xFFF3EFF5;
    public static final int ACCENT_BRIGHT = 0xFF72B01D;
    public static final int ACCENT_PRIMARY = 0xFF3F7D20;

    // Tonal translucent glass surfaces so the unbounded animated gradient breathes underneath
    public static final int BG_TOPBAR = 0x6E0D0A0B;
    public static final int BG_SURFACE = 0xC817181E;
    public static final int BG_ELEVATED = 0xD824262F;
    public static final int BG_POPUP = 0xF51D1F27;
    public static final int BG_CARD_DONE = 0xB8111216;
    public static final int BG_ACCENT_SOFT = 0x2E72B01D;
    public static final int BG_SUBTLE_SOFT = 0x3D3F7D20;

    public static final int HERO_START = 0xD813151B;
    public static final int HERO_MID = 0xDC172515;
    public static final int HERO_END = 0xE01E3517;

    public static final int BORDER_DARK = 0xFF454955;
    public static final int BORDER_DONE = 0xFF2A2C34;
    public static final int BORDER_ACCENT = 0xAA72B01D;
    // Deep forest dark green outline specifically for Dashboard's two hero/streak containers
    public static final int BORDER_DARK_GREEN = 0xFF2B5E18;

    public static final int RIPPLE_ACCENT = 0x4472B01D;
    public static final int RIPPLE_DARK = 0x330D0A0B;

    // Typography hierarchy derived from #F3EFF5 and #454955
    public static final int TEXT_PRIMARY = 0xFFF3EFF5;
    public static final int TEXT_SECONDARY = 0xFFB5B4BE;
    public static final int TEXT_MUTED = 0xFF7D808D;
    public static final int TEXT_ON_ACCENT = 0xFF0D0A0B;

    // Cached custom Typefaces loaded once per process
    private static Typeface tfHeadingItalic;
    private static Typeface tfStat;
    private static Typeface tfHeading;
    private static Typeface tfBody;
    private static Typeface tfBodySemi;
    private static Typeface tfBodyBold;

    private Theme() {}

    /** Barlow Condensed ExtraBold Italic — dynamic forward-leaning titles & headings. */
    public static Typeface fontHeadingItalic(Context ctx) {
        if (tfHeadingItalic == null) {
            tfHeadingItalic = loadFontSafe(ctx, R.font.barlow_condensed_extrabold_italic,
                    Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC));
        }
        return tfHeadingItalic;
    }

    /** Barlow Condensed ExtraBold — punchy KPI statistics, numbers, percentages & badges. */
    public static Typeface fontStat(Context ctx) {
        if (tfStat == null) {
            tfStat = loadFontSafe(ctx, R.font.barlow_condensed_extrabold, Typeface.DEFAULT_BOLD);
        }
        return tfStat;
    }

    /** Barlow Condensed Bold — sub-headings, section tags & compact uppercase badges. */
    public static Typeface fontHeading(Context ctx) {
        if (tfHeading == null) {
            tfHeading = loadFontSafe(ctx, R.font.barlow_condensed_bold, Typeface.DEFAULT_BOLD);
        }
        return tfHeading;
    }

    /** Plus Jakarta Sans Medium — clean, legible body copy, inputs & descriptions. */
    public static Typeface fontBody(Context ctx) {
        if (tfBody == null) {
            tfBody = loadFontSafe(ctx, R.font.plus_jakarta_sans_medium, Typeface.DEFAULT);
        }
        return tfBody;
    }

    /** Plus Jakarta Sans SemiBold — form labels, dropdown values & secondary metadata. */
    public static Typeface fontBodySemi(Context ctx) {
        if (tfBodySemi == null) {
            tfBodySemi = loadFontSafe(ctx, R.font.plus_jakarta_sans_semibold, Typeface.DEFAULT_BOLD);
        }
        return tfBodySemi;
    }

    /** Plus Jakarta Sans Bold — buttons, chips, card item names & navigation titles. */
    public static Typeface fontBodyBold(Context ctx) {
        if (tfBodyBold == null) {
            tfBodyBold = loadFontSafe(ctx, R.font.plus_jakarta_sans_bold, Typeface.DEFAULT_BOLD);
        }
        return tfBodyBold;
    }

    private static Typeface loadFontSafe(Context ctx, int fontResId, Typeface fallback) {
        try {
            Typeface tf = ctx.getResources().getFont(fontResId);
            return tf != null ? tf : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    public static float dpf(Context ctx, float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }

    public static GradientDrawable roundedBox(int fillColor, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    public static GradientDrawable dashedBox(int fillColor, int strokeColor, int strokePx,
                                             float dashW, float dashGap, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        gd.setStroke(strokePx, strokeColor, dashW, dashGap);
        return gd;
    }

    public static GradientDrawable heroBackground(Context ctx) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{HERO_START, HERO_MID, HERO_END}
        );
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dpf(ctx, 20));
        gd.setStroke(Math.max(2, dp(ctx, 1.6f)), BORDER_DARK_GREEN);
        return gd;
    }

    public static GradientDrawable streakBackground(Context ctx) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xD814161C, 0xDC182715, 0xE01F3717}
        );
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dpf(ctx, 20));
        gd.setStroke(Math.max(2, dp(ctx, 1.6f)), BORDER_DARK_GREEN);
        return gd;
    }

    public static GradientDrawable sidebarHeaderBackground() {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF284919, BG_SURFACE}
        );
        gd.setShape(GradientDrawable.RECTANGLE);
        return gd;
    }

    public static Drawable ripple(int fillColor, int strokeColor, int strokePx, float radiusPx, int rippleColor) {
        GradientDrawable content = roundedBox(fillColor, strokeColor, strokePx, radiusPx);
        GradientDrawable mask = roundedBox(0xFFFFFFFF, 0, 0, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    public static Drawable primaryButton(Context ctx) {
        return ripple(ACCENT_BRIGHT, 0, 0, dpf(ctx, 14), RIPPLE_DARK);
    }

    public static Drawable ghostButton(Context ctx) {
        return ripple(BG_ELEVATED, BORDER_DARK, Math.max(1, dp(ctx, 1)), dpf(ctx, 14), RIPPLE_ACCENT);
    }

    public static Drawable dangerButton(Context ctx) {
        return ripple(BG_SUBTLE_SOFT, ACCENT_PRIMARY, Math.max(1, dp(ctx, 1)), dpf(ctx, 14), RIPPLE_ACCENT);
    }

    public static Drawable dropdownBackground(Context ctx, boolean activeOpen) {
        int stroke = activeOpen ? ACCENT_BRIGHT : BORDER_DARK;
        int strokePx = activeOpen ? Math.max(2, dp(ctx, 1.6f)) : Math.max(1, dp(ctx, 1.2f));
        return ripple(BG_ELEVATED, stroke, strokePx, dpf(ctx, 14), RIPPLE_ACCENT);
    }

    public static GradientDrawable popupMenuBackground(Context ctx) {
        return roundedBox(BG_POPUP, BORDER_DARK, Math.max(1, dp(ctx, 1.2f)), dpf(ctx, 14));
    }

    public static Drawable chipDrawable(Context ctx, boolean selected) {
        if (selected) {
            return ripple(ACCENT_BRIGHT, ACCENT_BRIGHT, Math.max(1, dp(ctx, 1)), dpf(ctx, 999), RIPPLE_DARK);
        }
        return ripple(BG_SURFACE, BORDER_DARK, Math.max(1, dp(ctx, 1)), dpf(ctx, 999), RIPPLE_ACCENT);
    }

    public static Drawable inputBackground(Context ctx) {
        float r = dpf(ctx, 14);
        GradientDrawable focused = roundedBox(BG_ELEVATED, ACCENT_BRIGHT, Math.max(2, dp(ctx, 1.8f)), r);
        GradientDrawable normal = roundedBox(BG_ELEVATED, BORDER_DARK, Math.max(1, dp(ctx, 1.2f)), r);
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_focused}, focused);
        sld.addState(new int[]{}, normal);
        return sld;
    }
}
