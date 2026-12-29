package cloud.aiths.disableflagsecurepro.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.text.TextUtils;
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
 * Native Android Liquid Glass + Liquid Prism design system.
 * Clean neutral dark surfaces (#101010 / #1B1B1B), refractive Liquid Prism hero card,
 * uniform 48dp single-line glass pills, and subtle local 0.975 spring press feedback
 * (strictly zero full-screen wave/ripple).
 */
public final class LiquidGlassUi {

    public static final int BG = Color.parseColor("#101010");
    public static final int SURFACE = Color.parseColor("#1B1B1B");
    public static final int RAISED = Color.parseColor("#282828");
    public static final int LINE = Color.parseColor("#343434");
    public static final int EDGE = Color.parseColor("#555555");
    public static final int INK = Color.parseColor("#F5F5F5");
    public static final int MUTED = Color.parseColor("#B0B0B0");

    public static final int FILL = Color.parseColor("#4656C6");
    public static final int FILL_TOP = Color.parseColor("#5B6CE0");
    public static final int ACCENT = Color.parseColor("#A9BCFF");
    public static final int ACCENT_SOFT = Color.parseColor("#2B3675");
    public static final int ON_ACCENT_SOFT = Color.parseColor("#DCE3FF");

    public static final int OK = Color.parseColor("#63D67C");
    public static final int OK_SOFT = Color.parseColor("#163622");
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
     * Concept #2 — Liquid Prism Refractive Glass Hero Card:
     * Frosted translucent dark glass sitting over two soft radial chromatic orbs
     * (Cobalt Indigo top-left + Emerald Teal / Amber bottom-right) with top-weighted specular glass rim.
     */
    public static final class LiquidPrismHeroLayout extends LinearLayout {
        private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint orb1Paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint orb2Paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint frostPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint topSheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();
        private final RectF borderRect = new RectF();
        private final Path clipPath = new Path();
        private final float radius;
        private final float strokeW;

        private boolean activeTone = true;
        private int lastW = -1;
        private int lastH = -1;

        public LiquidPrismHeroLayout(Context ctx) {
            super(ctx);
            setOrientation(VERTICAL);
            setWillNotDraw(false);
            radius = dp(ctx, 28);
            strokeW = Math.max(2f, dp(ctx, 1) * 1.15f);

            basePaint.setColor(Color.parseColor("#141720"));
            frostPaint.setColor(Color.argb(18, 255, 255, 255));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(strokeW);

            setPadding(dp(ctx, 20), dp(ctx, 18), dp(ctx, 20), dp(ctx, 20));
            setElevation(dp(ctx, 6));
        }

        public void setActiveTone(boolean active) {
            if (this.activeTone != active) {
                this.activeTone = active;
                lastW = -1; // Force shader rebuild
                invalidate();
            }
        }

        private void rebuildShaders(int w, int h) {
            lastW = w;
            lastH = h;
            bounds.set(0f, 0f, w, h);
            float half = strokeW * 0.5f;
            borderRect.set(half, half, w - half, h - half);
            clipPath.reset();
            clipPath.addRoundRect(bounds, radius, radius, Path.Direction.CW);

            // Top-left Cobalt Indigo orb
            float r1 = Math.max(w * 0.62f, h * 0.95f);
            orb1Paint.setShader(new RadialGradient(
                    w * 0.14f, h * 0.08f, r1,
                    new int[]{Color.argb(185, 78, 102, 232), Color.argb(72, 78, 102, 232), Color.TRANSPARENT},
                    new float[]{0f, 0.48f, 1f},
                    Shader.TileMode.CLAMP));

            // Bottom-right Emerald Teal (when active) or Warm Amber (when inactive) orb
            int orb2Center = activeTone ? Color.argb(145, 35, 196, 146) : Color.argb(135, 235, 168, 56);
            int orb2Mid = activeTone ? Color.argb(52, 35, 196, 146) : Color.argb(46, 235, 168, 56);
            float r2 = Math.max(w * 0.58f, h * 0.90f);
            orb2Paint.setShader(new RadialGradient(
                    w * 0.88f, h * 0.96f, r2,
                    new int[]{orb2Center, orb2Mid, Color.TRANSPARENT},
                    new float[]{0f, 0.50f, 1f},
                    Shader.TileMode.CLAMP));

            // Top glass specular sheen
            topSheenPaint.setShader(new LinearGradient(
                    0f, 0f, 0f, h * 0.42f,
                    Color.argb(38, 255, 255, 255), Color.TRANSPARENT,
                    Shader.TileMode.CLAMP));

            // Top-weighted bright glass rim stroke
            borderPaint.setShader(new LinearGradient(
                    0f, 0f, 0f, h,
                    new int[]{Color.argb(105, 255, 255, 255), Color.argb(42, 255, 255, 255), Color.argb(30, 255, 255, 255)},
                    new float[]{0f, 0.45f, 1f},
                    Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                super.onDraw(canvas);
                return;
            }
            if (w != lastW || h != lastH) {
                rebuildShaders(w, h);
            }
            int save = canvas.save();
            canvas.clipPath(clipPath);
            canvas.drawRect(bounds, basePaint);
            canvas.drawRect(bounds, orb1Paint);
            canvas.drawRect(bounds, orb2Paint);
            canvas.drawRect(bounds, frostPaint);
            canvas.drawRect(bounds, topSheenPaint);
            canvas.restoreToCount(save);

            canvas.drawRoundRect(borderRect, radius, radius, borderPaint);
            super.onDraw(canvas);
        }
    }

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

    /** Clear frosted Liquid Glass pill button (for placement over chromatic Liquid Prism hero). */
    public static Button makeClearGlassButton(Context ctx, String text, View.OnClickListener listener) {
        Button btn = createBaseGlassButton(ctx, text, Color.WHITE, listener);
        int r = dp(ctx, 24);
        GradientDrawable glass = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(66, 255, 255, 255), Color.argb(28, 255, 255, 255)});
        glass.setCornerRadius(r);
        glass.setStroke(dp(ctx, 1), Color.argb(95, 255, 255, 255));
        btn.setBackground(glass);
        return btn;
    }

    /** Tinted Liquid Glass pill button (for placement over flat #1B1B1B panels). */
    public static Button makeTintedGlassButton(Context ctx, String text, int topColor, int bottomColor, int textColor, View.OnClickListener listener) {
        Button btn = createBaseGlassButton(ctx, text, textColor, listener);
        int r = dp(ctx, 24);
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{topColor, bottomColor});
        base.setCornerRadius(r);
        base.setStroke(dp(ctx, 1), Color.argb(46, 255, 255, 255));

        GradientDrawable topRim = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(34, 255, 255, 255), Color.TRANSPARENT});
        topRim.setCornerRadius(r);

        LayerDrawable layer = new LayerDrawable(new Drawable[]{base, topRim});
        layer.setLayerInset(1, dp(ctx, 1), dp(ctx, 1), dp(ctx, 1), dp(ctx, 22));
        btn.setBackground(layer);
        return btn;
    }

    private static Button createBaseGlassButton(Context ctx, String text, int textColor, View.OnClickListener listener) {
        Button btn = new Button(ctx);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setAllCaps(false);
        btn.setTextSize(13.5f);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setSingleLine(true);
        btn.setEllipsize(TextUtils.TruncateAt.END);
        btn.setMinimumHeight(dp(ctx, 48));
        btn.setMinHeight(dp(ctx, 48));
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0);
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
