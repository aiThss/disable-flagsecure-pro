package com.oneplus15.flagsecuretest;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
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
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.FileObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class MainActivity extends Activity {
    private static final String TAG = "FlagSecureTestA17";
    private static final String MODULE_PKG = "com.oneplus15.flagsecurepro";
    private static final String ISSUES_URL = "https://github.com/aiThss/disable-flagsecure-pro/issues/new?template=bug_report.yml";

    // Design tokens matching new finance + Liquid Glass
    private static final int BG = Color.parseColor("#101010");
    private static final int SURFACE = Color.parseColor("#1B1B1B");
    private static final int RAISED = Color.parseColor("#282828");
    private static final int LINE = Color.parseColor("#363636");
    private static final int INK = Color.parseColor("#F5F5F5");
    private static final int MUTED = Color.parseColor("#B2B2B2");
    private static final int HERO_TOP = Color.parseColor("#3D4BB3");
    private static final int HERO_BOTTOM = Color.parseColor("#2C378C");
    private static final int HERO_DIM = Color.parseColor("#CFD5FA");
    private static final int FILL_TOP = Color.parseColor("#5768D8");
    private static final int FILL = Color.parseColor("#4656C6");
    private static final int OK = Color.parseColor("#63D67C");
    private static final int OK_SOFT = Color.parseColor("#173321");
    private static final int WARN = Color.parseColor("#FFC56E");
    private static final int WARN_SOFT = Color.parseColor("#3B2D12");
    private static final int DANGER = Color.parseColor("#FF7F78");
    private static final int DANGER_SOFT = Color.parseColor("#451D1B");
    private static final PathInterpolator EASE_OUT = new PathInterpolator(0.16f, 1f, 0.3f, 1f);

    private boolean optFlagSecure = true;
    private boolean optSurfaceSecure = true;
    private boolean optBlockRecents = true;
    private boolean optSensitiveView = true;

    private int screenshotCallbackCount = 0;
    private int recordingCallbackCount = 0;
    private int mediaObserverCount = 0;
    private int fileObserverCount = 0;
    private int lastRecordingState = -1;

    private TextView heroPill;
    private TextView statusView;
    private TextView detectionView;
    private TextView checklistView;
    private FrameLayout surfaceContainer;
    private SecureTestSurfaceView surfaceView;

    private Activity.ScreenCaptureCallback captureCallback;
    private Consumer<Integer> recordingCallback;
    private ContentObserver mediaStoreObserver;
    private FileObserver screenshotFileObserver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureSystemBars();
        readIntentOptions(getIntent());
        applyWindowProtections();
        buildUi();
        registerDetectionCallbacks();
        updateLabels();
        updateChecklist();
        Log.i(TAG, "onCreate done: flagSecure=" + optFlagSecure + " surfaceSecure=" + optSurfaceSecure
                + " blockRecents=" + optBlockRecents + " sensitive=" + optSensitiveView
                + " sdk=" + Build.VERSION.SDK_INT);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readIntentOptions(intent);
        recreate();
    }

    private void configureSystemBars() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
    }

    private void readIntentOptions(Intent intent) {
        if (intent == null) return;
        if (intent.hasExtra("flag_secure")) optFlagSecure = intent.getBooleanExtra("flag_secure", true);
        if (intent.hasExtra("surface_secure")) optSurfaceSecure = intent.getBooleanExtra("surface_secure", true);
        if (intent.hasExtra("block_recents")) optBlockRecents = intent.getBooleanExtra("block_recents", true);
        if (intent.hasExtra("sensitive")) optSensitiveView = intent.getBooleanExtra("sensitive", true);
    }

    private void applyWindowProtections() {
        if (optFlagSecure) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        if (Build.VERSION.SDK_INT >= 33) {
            setRecentsScreenshotEnabled(!optBlockRecents);
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(42), dp(18), dp(32));

        // High-contrast 4-color bar (visible = Window FLAG_SECURE bypassed)
        LinearLayout colorBar = new LinearLayout(this);
        colorBar.setOrientation(LinearLayout.HORIZONTAL);
        int[] colors = {
                Color.rgb(229, 57, 53),
                Color.rgb(67, 160, 71),
                Color.rgb(30, 136, 229),
                Color.rgb(253, 216, 53)
        };
        for (int c : colors) {
            View v = new View(this);
            v.setBackgroundColor(c);
            colorBar.addView(v, new LinearLayout.LayoutParams(0, dp(26), 1f));
        }
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = dp(14);
        root.addView(colorBar, barLp);

        // Indigo Pocket Hero Card
        HeroPocketView hero = new HeroPocketView(this);
        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setOrientation(LinearLayout.HORIZONTAL);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);

        TextView heroTag = new TextView(this);
        heroTag.setText("7-in-1 Capture Verification Suite");
        heroTag.setTextColor(HERO_DIM);
        heroTag.setTextSize(13f);
        heroTag.setTypeface(Typeface.DEFAULT_BOLD);
        heroTop.addView(heroTag, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        heroPill = makePill("STEALTH OK", OK_SOFT, OK);
        heroTop.addView(heroPill);
        hero.addView(heroTop);

        TextView title = new TextView(this);
        title.setText("FlagSecure Test Suite");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(14), 0, dp(2));
        hero.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ") · "
                + Build.MANUFACTURER + " " + Build.MODEL + "\nTake a screenshot or screen recording now to verify bypass.");
        subtitle.setTextColor(HERO_DIM);
        subtitle.setTextSize(12.5f);
        subtitle.setPadding(0, 0, 0, dp(14));
        hero.addView(subtitle);

        LinearLayout heroBtns = new LinearLayout(this);
        heroBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button openModBtn = makeClearGlassBtn("Open Module", v -> openModuleApp());
        LinearLayout.LayoutParams hlp1 = new LinearLayout.LayoutParams(0, dp(46), 1f);
        hlp1.rightMargin = dp(10);
        heroBtns.addView(openModBtn, hlp1);
        heroBtns.addView(makeClearGlassBtn("Copy Report", v -> copyTestReport()), new LinearLayout.LayoutParams(0, dp(46), 1f));
        hero.addView(heroBtns);

        root.addView(hero, panelLp(14));

        // Panel 1: Active Protection Flags + Sensitive OTP View
        LinearLayout statePanel = makePanel();
        statusView = new TextView(this);
        statusView.setTextColor(INK);
        statusView.setTextSize(13f);
        statusView.setTypeface(Typeface.MONOSPACE);
        if (Build.VERSION.SDK_INT >= 35 && optSensitiveView) {
            statusView.setContentSensitivity(View.CONTENT_SENSITIVITY_SENSITIVE);
        }
        statePanel.addView(statusView);

        TextView secretBox = new TextView(this);
        secretBox.setText("SENSITIVE OTP TEST: 849-201 · VISIBLE = PASS");
        secretBox.setTextColor(Color.parseColor("#FEF08A"));
        secretBox.setTextSize(14.5f);
        secretBox.setTypeface(Typeface.DEFAULT_BOLD);
        secretBox.setGravity(Gravity.CENTER);
        GradientDrawable otpBg = new GradientDrawable();
        otpBg.setColor(Color.parseColor("#5B1919"));
        otpBg.setCornerRadius(dp(14));
        otpBg.setStroke(dp(1), Color.argb(60, 255, 127, 120));
        secretBox.setBackground(otpBg);
        secretBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        if (Build.VERSION.SDK_INT >= 35 && optSensitiveView) {
            secretBox.setContentSensitivity(View.CONTENT_SENSITIVITY_SENSITIVE);
        }
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbLp.topMargin = dp(10);
        statePanel.addView(secretBox, sbLp);
        root.addView(statePanel, panelLp(14));

        // Panel 2: Live Detection Telemetry (Tests 5, 6, 7)
        LinearLayout detPanel = makePanel();
        detectionView = new TextView(this);
        detectionView.setTextColor(OK);
        detectionView.setTextSize(12.8f);
        detectionView.setTypeface(Typeface.MONOSPACE);
        detPanel.addView(detectionView);
        root.addView(detPanel, panelLp(14));

        // Panel 3: SurfaceView.setSecure(true) Visual Pattern
        surfaceContainer = new FrameLayout(this);
        LinearLayout.LayoutParams surfLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(156));
        surfLp.bottomMargin = dp(14);
        surfaceView = new SecureTestSurfaceView(this, optSurfaceSecure);
        surfaceContainer.addView(surfaceView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(surfaceContainer, surfLp);

        // Panel 4: Quick Readiness & Missing Requirements Checklist
        LinearLayout checkPanel = makePanel();
        TextView checkTitle = new TextView(this);
        checkTitle.setText("Quick Readiness & Missing Requirements");
        checkTitle.setTextColor(INK);
        checkTitle.setTextSize(15.5f);
        checkTitle.setTypeface(Typeface.DEFAULT_BOLD);
        checkTitle.setPadding(0, 0, 0, dp(8));
        checkPanel.addView(checkTitle);

        checklistView = new TextView(this);
        checklistView.setTextColor(MUTED);
        checklistView.setTextSize(12.2f);
        checklistView.setTypeface(Typeface.MONOSPACE);
        checkPanel.addView(checklistView);
        root.addView(checkPanel, panelLp(14));

        // Panel 5: Quick Preset Controls (uniform 48dp tinted glass pills, 8dp gap)
        LinearLayout ctrlPanel = makePanel();
        TextView ctrlTitle = new TextView(this);
        ctrlTitle.setText("Quick Test Presets");
        ctrlTitle.setTextColor(INK);
        ctrlTitle.setTextSize(15.5f);
        ctrlTitle.setTypeface(Typeface.DEFAULT_BOLD);
        ctrlTitle.setPadding(0, 0, 0, dp(10));
        ctrlPanel.addView(ctrlTitle);

        LinearLayout row1 = makeRow();
        row1.addView(makePrimaryGlassBtn("ALL 7 ON", v -> restartWith(true, true, true, true)), halfBtnLp(true));
        row1.addView(makeSoftGlassBtn("FLAG_SECURE ONLY", v -> restartWith(true, false, false, false)), halfBtnLp(false));
        ctrlPanel.addView(row1);

        LinearLayout row2 = makeRow();
        row2.addView(makeSoftGlassBtn("SURFACE ONLY", v -> restartWith(false, true, false, false)), halfBtnLp(true));
        row2.addView(makeSoftGlassBtn("SENSITIVE ONLY", v -> restartWith(false, false, false, true)), halfBtnLp(false));
        ctrlPanel.addView(row2, topGapLp(8));

        LinearLayout row3 = makeRow();
        row3.addView(makeSoftGlassBtn("CONTROL (OFF)", v -> restartWith(false, false, false, false)), halfBtnLp(true));
        row3.addView(makeSoftGlassBtn("RESET COUNTERS", v -> {
            screenshotCallbackCount = 0;
            recordingCallbackCount = 0;
            mediaObserverCount = 0;
            fileObserverCount = 0;
            updateLabels();
        }), halfBtnLp(false));
        ctrlPanel.addView(row3, topGapLp(8));

        Button issueBtn = makeSoftGlassBtn("Still Blocked? Report Bug on GitHub", v -> {
            copyTestReport();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ISSUES_URL)));
            } catch (Throwable ignored) {}
        });
        ctrlPanel.addView(issueBtn, topGapLp(10));
        root.addView(ctrlPanel, panelLp(8));

        scroll.addView(root);
        setContentView(scroll);
    }

    private void restartWith(boolean fs, boolean ss, boolean rec, boolean sens) {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("flag_secure", fs);
        i.putExtra("surface_secure", ss);
        i.putExtra("block_recents", rec);
        i.putExtra("sensitive", sens);
        startActivity(i);
    }

    private void registerDetectionCallbacks() {
        if (Build.VERSION.SDK_INT >= 34) {
            captureCallback = () -> {
                screenshotCallbackCount++;
                Log.w(TAG, "CALLBACK_FIRED: ScreenCaptureCallback count=" + screenshotCallbackCount);
                runOnUiThread(this::updateLabels);
            };
        }
        if (Build.VERSION.SDK_INT >= 35) {
            recordingCallback = state -> {
                lastRecordingState = state;
                if (state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE) {
                    recordingCallbackCount++;
                }
                Log.w(TAG, "CALLBACK_FIRED: ScreenRecordingCallback state=" + state + " count=" + recordingCallbackCount);
                runOnUiThread(this::updateLabels);
            };
        }
        mediaStoreObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                mediaObserverCount++;
                Log.w(TAG, "MEDIA_OBSERVER_FIRED: uri=" + uri + " count=" + mediaObserverCount);
                runOnUiThread(MainActivity.this::updateLabels);
            }
        };
        File shotDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots");
        screenshotFileObserver = new FileObserver(shotDir, FileObserver.CREATE | FileObserver.MOVED_TO) {
            @Override
            public void onEvent(int event, String path) {
                fileObserverCount++;
                Log.w(TAG, "FILE_OBSERVER_FIRED: path=" + path + " count=" + fileObserverCount);
                runOnUiThread(MainActivity.this::updateLabels);
            }
        };
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (Build.VERSION.SDK_INT >= 34 && captureCallback != null) {
            try {
                registerScreenCaptureCallback(getMainExecutor(), captureCallback);
            } catch (Throwable t) {
                Log.e(TAG, "registerScreenCaptureCallback err", t);
            }
        }
        if (Build.VERSION.SDK_INT >= 35 && recordingCallback != null) {
            try {
                lastRecordingState = getWindowManager().addScreenRecordingCallback(getMainExecutor(), recordingCallback);
                Log.i(TAG, "addScreenRecordingCallback initialState=" + lastRecordingState);
            } catch (Throwable t) {
                Log.e(TAG, "addScreenRecordingCallback err", t);
            }
        }
        try {
            getContentResolver().registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, mediaStoreObserver);
        } catch (Throwable ignored) {}
        try {
            screenshotFileObserver.startWatching();
        } catch (Throwable ignored) {}
        updateLabels();
        updateChecklist();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (Build.VERSION.SDK_INT >= 34 && captureCallback != null) {
            try { unregisterScreenCaptureCallback(captureCallback); } catch (Throwable ignored) {}
        }
        if (Build.VERSION.SDK_INT >= 35 && recordingCallback != null) {
            try { getWindowManager().removeScreenRecordingCallback(recordingCallback); } catch (Throwable ignored) {}
        }
        try { getContentResolver().unregisterContentObserver(mediaStoreObserver); } catch (Throwable ignored) {}
        try { screenshotFileObserver.stopWatching(); } catch (Throwable ignored) {}
    }

    private void updateLabels() {
        int curFlags = getWindow().getAttributes().flags;
        boolean hasFlagSecure = (curFlags & WindowManager.LayoutParams.FLAG_SECURE) != 0;
        String now = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        String status = "1. Window FLAG_SECURE : " + (optFlagSecure ? "ON" : "OFF") + " (actual=" + hasFlagSecure + ")\n"
                + "2. SurfaceView Secure : " + (optSurfaceSecure ? "ON" : "OFF") + "\n"
                + "3. Recents Blocked    : " + (optBlockRecents ? "ON" : "OFF") + "\n"
                + "4. Sensitive View API : " + (optSensitiveView ? "SENSITIVE" : "AUTO") + "  [" + now + "]";
        if (statusView != null) statusView.setText(status);

        String recStr = (lastRecordingState == 1) ? "VISIBLE (DETECTED!)"
                : (lastRecordingState == 0 ? "NOT_VISIBLE (SAFE)" : "N/A");
        String det = "5. Screenshot Callback (API 34+): " + screenshotCallbackCount + " hits\n"
                + "6. Recording Callback  (API 35+): " + recStr + " | hits=" + recordingCallbackCount + "\n"
                + "7. MediaStore / FileObserver    : media=" + mediaObserverCount + " | file=" + fileObserverCount;
        if (detectionView != null) {
            detectionView.setText(det);
            boolean sysDetected = screenshotCallbackCount > 0 || recordingCallbackCount > 0 || lastRecordingState == 1;
            boolean mediaDetected = mediaObserverCount > 0 || fileObserverCount > 0;
            if (sysDetected) {
                detectionView.setTextColor(DANGER);
                updatePill(heroPill, "DETECTED!", DANGER_SOFT, DANGER);
            } else if (mediaDetected) {
                detectionView.setTextColor(WARN);
                updatePill(heroPill, "MEDIA HIT", WARN_SOFT, WARN);
            } else {
                detectionView.setTextColor(OK);
                updatePill(heroPill, "STEALTH OK", OK_SOFT, OK);
            }
        }
    }

    private void updateChecklist() {
        boolean modInstalled = isPkgInstalled(MODULE_PKG);
        boolean hasA17Internal = classExists("android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer");
        boolean hasOplus = classExists("com.oplus.screenshot.OplusScreenCapture$ScreenshotHardwareBuffer");
        boolean permCap = checkSelfPermission("android.permission.DETECT_SCREEN_CAPTURE") == PackageManager.PERMISSION_GRANTED;
        boolean permRec = Build.VERSION.SDK_INT < 35
                || checkSelfPermission("android.permission.DETECT_SCREEN_RECORDING") == PackageManager.PERMISSION_GRANTED;

        List<String> missing = new ArrayList<>();
        if (!modInstalled) missing.add("Install Disable FlagSecure Pro APK");
        if (Build.VERSION.SDK_INT < 34) missing.add("Android 14+ (API 34+) required");

        StringBuilder sb = new StringBuilder();
        sb.append(modInstalled ? "[OK]      " : "[MISSING] ").append("Disable FlagSecure Pro installed\n");
        sb.append(Build.VERSION.SDK_INT >= 34 ? "[OK]      " : "[WARN]    ").append("Android API ").append(Build.VERSION.SDK_INT).append(" supported\n");
        sb.append(permCap && permRec ? "[OK]      " : "[MISSING] ").append("Detection test perms (API 34/35)\n");
        sb.append(hasA17Internal ? "[DETECT]  " : "[LEGACY]  ").append("Android 17 ScreenCaptureInternal\n");
        sb.append(hasOplus ? "[DETECT]  " : "[AOSP]    ").append("ColorOS / OplusScreenCapture\n\n");

        if (!missing.isEmpty()) {
            sb.append("Action needed:\n");
            for (String m : missing) sb.append(" • ").append(m).append("\n");
        } else {
            sb.append("How to verify in 5s:\n");
            sb.append(" 1. Take a screenshot now -> verify 4-color bar, OTP & SurfaceView are visible and #5 stays 0 hits.\n");
            sb.append(" 2. To test #7 (MediaStore/FileObserver stealth), add this Test App in Module -> Browse & Add Apps.");
        }
        checklistView.setText(sb.toString().trim());
    }

    private void copyTestReport() {
        String report = "### FlagSecure Test Suite Report\n"
                + "- Device: " + Build.MANUFACTURER + " " + Build.MODEL + " (`" + Build.DISPLAY + "`)\n"
                + "- Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "- Module Installed: " + isPkgInstalled(MODULE_PKG) + "\n"
                + "- Flags: FLAG_SECURE=" + optFlagSecure + ", SurfaceView=" + optSurfaceSecure
                + ", Recents=" + optBlockRecents + ", Sensitive=" + optSensitiveView + "\n"
                + "- Callbacks: screenshot=" + screenshotCallbackCount
                + ", recording=" + recordingCallbackCount + " (state=" + lastRecordingState + ")"
                + ", mediaObserver=" + mediaObserverCount + ", fileObserver=" + fileObserverCount + "\n";
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("FlagSecure Test Report", report));
            Toast.makeText(this, "Test report copied to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    private void openModuleApp() {
        Intent i = getPackageManager().getLaunchIntentForPackage(MODULE_PKG);
        if (i != null) {
            startActivity(i);
        } else {
            Toast.makeText(this, "Disable FlagSecure Pro not installed", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isPkgInstalled(String pkg) {
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean classExists(String name) {
        try {
            Class.forName(name, false, getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    // --- Minimal shared Liquid Glass / Indigo Pocket helpers ---
    private final class HeroPocketView extends LinearLayout {
        private final Paint stitch = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final Path p = new Path();
        private final float topR, botR, inset, seamY;

        HeroPocketView(Context ctx) {
            super(ctx);
            setOrientation(VERTICAL);
            setWillNotDraw(false);
            topR = dp(16);
            botR = dp(34);
            inset = dp(9);
            seamY = dp(42);
            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{HERO_TOP, HERO_BOTTOM});
            bg.setCornerRadii(new float[]{topR, topR, topR, topR, botR, botR, botR, botR});
            bg.setStroke(dp(1), Color.argb(55, 255, 255, 255));
            setBackground(bg);
            setPadding(dp(20), dp(14), dp(20), dp(20));

            stitch.setStyle(Paint.Style.STROKE);
            stitch.setColor(Color.argb(205, 242, 178, 51));
            stitch.setStrokeWidth(dp(1) * 1.4f);
            stitch.setStrokeCap(Paint.Cap.ROUND);
            stitch.setPathEffect(new DashPathEffect(new float[]{dp(6), dp(5)}, 0f));
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            if (w <= inset * 2 || h <= inset * 2) return;
            r.set(inset, inset, w - inset, h - inset);
            float tr = Math.max(4f, topR - inset * 0.6f);
            float br = Math.max(8f, botR - inset * 0.7f);
            p.reset();
            p.addRoundRect(r, new float[]{tr, tr, tr, tr, br, br, br, br}, Path.Direction.CW);
            c.drawPath(p, stitch);
            if (h > seamY + dp(18)) {
                c.drawLine(inset + dp(4), seamY, w - inset - dp(4), seamY, stitch);
            }
        }
    }

    private LinearLayout makePanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable base = new GradientDrawable();
        base.setColor(SURFACE);
        base.setCornerRadius(dp(22));
        base.setStroke(dp(1), Color.argb(26, 255, 255, 255));
        panel.setBackground(base);
        return panel;
    }

    private TextView makePill(String text, int bgColor, int fgColor) {
        TextView tv = new TextView(this);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(10), dp(4), dp(10), dp(4));
        updatePill(tv, text, bgColor, fgColor);
        return tv;
    }

    private void updatePill(TextView tv, String text, int bgColor, int fgColor) {
        tv.setText(text);
        tv.setTextColor(fgColor);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(999));
        tv.setBackground(bg);
    }

    private Button makeClearGlassBtn(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTextSize(13.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(66, 255, 255, 255), Color.argb(34, 255, 255, 255)});
        g.setCornerRadius(dp(23));
        g.setStroke(dp(1), Color.argb(95, 255, 255, 255));
        b.setBackground(g);
        b.setStateListAnimator(null);
        attachPress(b);
        b.setOnClickListener(l);
        return b;
    }

    private Button makePrimaryGlassBtn(String text, View.OnClickListener l) {
        return makeTintedBtn(text, FILL_TOP, FILL, Color.WHITE, l);
    }

    private Button makeSoftGlassBtn(String text, View.OnClickListener l) {
        return makeTintedBtn(text, Color.parseColor("#323232"), RAISED, INK, l);
    }

    private Button makeTintedBtn(String text, int top, int bot, int fg, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setTextSize(13f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinimumHeight(dp(48));
        b.setMinHeight(dp(48));
        int r = dp(24);
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bot});
        base.setCornerRadius(r);
        base.setStroke(dp(1), Color.argb(46, 255, 255, 255));
        GradientDrawable rim = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.argb(34, 255, 255, 255), Color.TRANSPARENT});
        rim.setCornerRadius(r);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{base, rim});
        ld.setLayerInset(1, dp(1), dp(1), dp(1), dp(22));
        b.setBackground(ld);
        b.setStateListAnimator(null);
        attachPress(b);
        b.setOnClickListener(l);
        return b;
    }

    private void attachPress(View v) {
        v.setOnTouchListener((view, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.975f).scaleY(0.975f).setDuration(110).setInterpolator(EASE_OUT).start();
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(EASE_OUT).start();
            }
            return false;
        });
    }

    private LinearLayout makeRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private LinearLayout.LayoutParams halfBtnLp(boolean left) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        if (left) lp.rightMargin = dp(8);
        return lp;
    }

    private LinearLayout.LayoutParams topGapLp(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    private LinearLayout.LayoutParams panelLp(int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(bottomDp);
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
