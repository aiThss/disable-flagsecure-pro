package com.oneplus15.flagsecurepro.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Native Android translation of the "Indigo Pocket" (new finance) + Liquid Glass UI design system.
 * Strictly honors subtle local tactile feedback (no full-screen waves or viewport distortion).
 */
public final class LiquidGlassUi {

    // Palette tokens matching new finance (.dark)
    public static final int BG = Color.parseColor("#101010");
    public static final int SURFACE = Color.parseColor("#1B1B1B");
    public static final int RAISED = Color.parseColor("#282828");
    public static final int LINE = Color.parseColor("#363636");
    public static final int EDGE = Color.parseColor("#5A5A5A");
    public static final int INK = Color.parseColor("#F5F5F5");
    public static final int MUTED = Color.parseColor("#B2B2B2");

    public static final int HERO_TOP = Color.parseColor("#3D4BB3");
    public static final int HERO_BOTTOM = Color.parseColor("#2C378C");
    public static final int HERO_DIM = Color.parseColor("#CFD5FA");
    public static final int THREAD = Color.parseColor("#F2B233");

    public static final int FILL = Color.parseColor("#4656C6");
    public static final int FILL_TOP = Color.parseColor("#5768D8");
    public static final int ACCENT = Color.parseColor("#A9BCFF");
    public static final int ACCENT_SOFT = Color.parseColor("#2F3B82");
    public static final int ON_ACCENT_SOFT = Color.parseColor("#DBE2FF");

    public static final int OK = Color.parseColor("#63D67C");
    public static final int OK_SOFT = Color.parseColor("#173321");
    public static final int WARN = Color.parseColor("#FFC56E");
    public static final int WARN_SOFT = Color.parseColor("#3B2D12");
    public static final int DANGER = Color.parseColor("#FF7F78");
    public static final int DANGER_SOFT = Color.parseColor("#451D1B");

    private static final PathInterpolator EASE_OUT = new PathInterpolator(0.16f, 1f, 0.3f, 1f);

    private LiquidGlassUi() {}

    public static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    /**
     * Signature Indigo Pocket Hero container: square-ish top corners (16dp), deep rounded bottom (38dp),
     * and stitched saffron-gold inset outline + mouth seam line.
     */
    public static final class HeroPocketLayout extends LinearLayout {
        private final Paint stitchPaint;
        private final RectF rect = new RectF();
        private final Path borderPath = new Path();
        private final float topR;
        private final float botR;
        private final float inset;
        private final float seamY;

        public HeroPocketLayout(Context ctx) {
            super(ctx);
            setOrientation(VERTICAL);
            setWillNotDraw(false);
            topR = dp(ctx, 16);
            botR = dp(ctx, 36);
            inset = dp(ctx, 9);
            seamY = dp(ctx, 46);

            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{HERO_TOP, HERO_BOTTOM});
            bg.setCornerRadii(new float[]{topR, topR, topR, topR, botR, botR, botR, botR});
            bg.setStroke(dp(ctx, 1), Color.argb(55, 255, 255, 255));
            setBackground(bg);
            setElevation(dp(ctx, 8));
            setPadding(dp(ctx, 22), dp(ctx, 16), dp(ctx, 22), dp(ctx, 24));

            stitchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            stitchPaint.setStyle(Paint.Style.STROKE);
            stitchPaint.setColor(Color.argb(210, 242, 178, 51)); // #F2B233
            stitchPaint.setStrokeWidth(dp(ctx, 1) * 1.4f);
            stitchPaint.setStrokeCap(Paint.Cap.ROUND);
            stitchPaint.setPathEffect(new DashPathEffect(new float[]{dp(ctx, 6), dp(ctx, 5)}, 0f));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= inset * 2 || h <= inset * 2) return;

            rect.set(inset, inset, w - inset, h - inset);
            float tr = Math.max(4f, topR - inset * 0.6f);
            float br = Math.max(8f, botR - inset * 0.7f);
            borderPath.reset();
            borderPath.addRoundRect(rect, new float[]{tr, tr, tr, tr, br, br, br, br}, Path.Direction.CW);
            canvas.drawPath(borderPath, stitchPaint);

            // Subtle horizontal pocket seam under header row
            if (h > seamY + dp(getContext(), 20)) {
                canvas.drawLine(inset + dp(getContext(), 4), seamY, w - inset - dp(getContext(), 4), seamY, stitchPaint);
            }
        }
    }

    /** Elevated dark panel (22dp radius, subtle inner specular top border). */
    public static LinearLayout makePanel(Context ctx) {
        LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(ctx, 18), dp(ctx, 16), dp(ctx, 18), dp(ctx, 16));
        panel.setBackground(makePanelDrawable(ctx, SURFACE, 22));
        panel.setElevation(dp(ctx, 3));
        return panel;
    }

    public static Drawable makePanelDrawable(Context ctx, int fillColor, int radiusDp) {
        int r = dp(ctx, radiusDp);
        GradientDrawable base = new GradientDrawable();
        base.setColor(fillColor);
        base.setCornerRadius(r);
        base.setStroke(dp(ctx, 1), Color.argb(26, 255, 255, 255));

        GradientDrawable sheen = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(18, 255, 255, 255), Color.TRANSPARENT});
        sheen.setCornerRadius(r);

        LayerDrawable layer = new LayerDrawable(new Drawable[]{base, sheen});
        layer.setLayerInset(1, dp(ctx, 1), dp(ctx, 1), dp(ctx, 1), 0);
        return layer;
    }

    /**
     * Liquid Glass Pill Button — uniform 48dp height, 24dp pill corners, specular top rim,
     * and local 0.975 spring press animation (no full-screen wave).
     */
    public static Button makeClearGlassButton(Context ctx, String text, View.OnClickListener listener) {
        Button btn = new Button(ctx);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setAllCaps(false);
        btn.setTextSize(14f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setMinimumHeight(dp(ctx, 48));
        btn.setMinHeight(dp(ctx, 48));
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 18), dp(ctx, 10), dp(ctx, 18), dp(ctx, 10));

        int r = dp(ctx, 24);
        GradientDrawable glass = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(66, 255, 255, 255), Color.argb(34, 255, 255, 255)});
        glass.setCornerRadius(r);
        glass.setStroke(dp(ctx, 1), Color.argb(95, 255, 255, 255));
        btn.setBackground(glass);
        btn.setStateListAnimator(null);
        attachPressMotion(btn);
        btn.setOnClickListener(listener);
        return btn;
    }

    public static Button makeTintedGlassButton(Context ctx, String text, int topColor, int bottomColor, int textColor, View.OnClickListener listener) {
        Button btn = new Button(ctx);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setAllCaps(false);
        btn.setTextSize(14f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setMinimumHeight(dp(ctx, 48));
        btn.setMinHeight(dp(ctx, 48));
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 18), dp(ctx, 10), dp(ctx, 18), dp(ctx, 10));

        int r = dp(ctx, 24);
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{topColor, bottomColor});
        base.setCornerRadius(r);
        base.setStroke(dp(ctx, 1), Color.argb(46, 255, 255, 255));

        GradientDrawable topRim = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(36, 255, 255, 255), Color.TRANSPARENT});
        topRim.setCornerRadius(r);

        LayerDrawable layer = new LayerDrawable(new Drawable[]{base, topRim});
        layer.setLayerInset(1, dp(ctx, 1), dp(ctx, 1), dp(ctx, 1), dp(ctx, 22));
        btn.setBackground(layer);
        btn.setStateListAnimator(null);
        attachPressMotion(btn);
        btn.setOnClickListener(listener);
        return btn;
    }

    public static Button makePrimaryGlassButton(Context ctx, String text, View.OnClickListener listener) {
        return makeTintedGlassButton(ctx, text, FILL_TOP, FILL, Color.WHITE, listener);
    }

    public static Button makeSoftGlassButton(Context ctx, String text, View.OnClickListener listener) {
        return makeTintedGlassButton(ctx, text, Color.parseColor("#323232"), RAISED, INK, listener);
    }

    public static void attachPressMotion(View v) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.975f).scaleY(0.975f).setDuration(110).setInterpolator(EASE_OUT).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(EASE_OUT).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    /** 14dp rounded badge tile matching new finance's .tile aesthetic. */
    public static TextView makeGlyphTile(Context ctx, String glyph, int bgColor, int fgColor) {
        TextView tv = new TextView(ctx);
        tv.setText(glyph);
        tv.setTextColor(fgColor);
        tv.setTextSize(13f);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        int size = dp(ctx, 38);
        tv.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(ctx, 13));
        bg.setStroke(dp(ctx, 1), Color.argb(24, 255, 255, 255));
        tv.setBackground(bg);
        return tv;
    }

    /** Compact status pill badge. */
    public static TextView makePillBadge(Context ctx, String text, int bgColor, int fgColor) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fgColor);
        tv.setTextSize(11.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 10), dp(ctx, 4));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(ctx, 999));
        tv.setBackground(bg);
        return tv;
    }

    /** Section header row with optional trailing text action button. */
    public static LinearLayout makeSectionHeader(Context ctx, String title, String actionLabel, View.OnClickListener action) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 4), dp(ctx, 6), dp(ctx, 4), dp(ctx, 8));

        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(INK);
        tv.setTextSize(16.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (actionLabel != null && action != null) {
            TextView btn = new TextView(ctx);
            btn.setText(actionLabel);
            btn.setTextColor(ACCENT);
            btn.setTextSize(13.5f);
            btn.setTypeface(Typeface.DEFAULT_BOLD);
            btn.setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 6), dp(ctx, 6));
            attachPressMotion(btn);
            btn.setOnClickListener(action);
            row.addView(btn);
        }
        return row;
    }

    public static View makeDivider(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1));
        lp.topMargin = dp(ctx, 8);
        lp.bottomMargin = dp(ctx, 8);
        v.setLayoutParams(lp);
        return v;
    }

    public static Switch makeStyledSwitch(Context ctx) {
        Switch sw = new Switch(ctx);
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };
        sw.setThumbTintList(new ColorStateList(states, new int[]{Color.WHITE, Color.parseColor("#CCCCCC")}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{FILL, Color.parseColor("#3F3F3F")}));
        return sw;
    }

    public static LinearLayout.LayoutParams panelLp(Context ctx, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, bottomDp);
        return lp;
    }
}
