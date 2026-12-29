package cloud.aiths.disableflagsecurepro.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import cloud.aiths.disableflagsecurepro.Prefs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

public class MainActivity extends Activity {

    private volatile XposedService xposedService;
    private SharedPreferences activePrefs;

    // Liquid Prism Hero views
    private LiquidGlassUi.LiquidPrismHeroLayout heroCard;
    private TextView heroStatusPill;
    private TextView heroHeadline;
    private TextView heroSubtitle;
    private Button heroAddAppBtn;

    // Metrics & Scope views
    private TextView metricSysCount;
    private TextView metricAppCount;
    private TextView metricFrameworkLine;
    private LinearLayout coreScopeContainer;
    private LinearLayout userScopeContainer;
    private Button requestCoreScopeBtn;
    private Button browseAppsBtn;
    private TextView probeSummaryView;
    private TextView lastExportView;

    private final Map<String, Switch> toggleSwitches = new LinkedHashMap<>();

    private final XposedServiceHelper.OnServiceListener serviceListener = new XposedServiceHelper.OnServiceListener() {
        @Override
        public void onServiceBind(XposedService service) {
            xposedService = service;
            runOnUiThread(() -> {
                try {
                    activePrefs = service.getRemotePreferences(Prefs.PREFS_NAME);
                } catch (Throwable t) {
                    activePrefs = getSharedPreferences(Prefs.PREFS_NAME, MODE_PRIVATE);
                }
                syncSwitchesFromPrefs();
                refreshStatusUi();
            });
        }

        @Override
        public void onServiceDied(XposedService service) {
            xposedService = null;
            runOnUiThread(() -> {
                activePrefs = getSharedPreferences(Prefs.PREFS_NAME, MODE_PRIVATE);
                refreshStatusUi();
            });
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureSystemBars();
        activePrefs = getSharedPreferences(Prefs.PREFS_NAME, MODE_PRIVATE);
        buildUi();
        syncSwitchesFromPrefs();
        refreshStatusUi();
        runRomProbe();
        try {
            XposedServiceHelper.registerListener(serviceListener);
        } catch (Throwable t) {
            heroSubtitle.setText("XposedService listener error: " + t.getMessage());
        }
    }

    private void configureSystemBars() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(LiquidGlassUi.BG);
        w.setNavigationBarColor(LiquidGlassUi.BG);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(LiquidGlassUi.BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(42), dp(18), dp(36));

        // Top Bar (with crisp Prism Shutter Unlock app icon badge)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(2), 0, dp(2), dp(14));

        ImageView brandIcon = new ImageView(this);
        try {
            brandIcon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        } catch (Throwable ignored) {}
        brandIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        iconLp.rightMargin = dp(12);
        topBar.addView(brandIcon, iconLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView appTitle = new TextView(this);
        appTitle.setText("Disable FlagSecure Pro");
        appTitle.setTextColor(LiquidGlassUi.INK);
        appTitle.setTextSize(21.5f);
        appTitle.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(appTitle);

        TextView deviceLine = new TextView(this);
        deviceLine.setText("by " + Prefs.AUTHOR + " · Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        deviceLine.setTextColor(LiquidGlassUi.MUTED);
        deviceLine.setTextSize(12.2f);
        titleCol.addView(deviceLine);

        topBar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(LiquidGlassUi.makePillBadge(this, Prefs.VERSION_LABEL, LiquidGlassUi.ACCENT_SOFT, LiquidGlassUi.ON_ACCENT_SOFT));
        root.addView(topBar);

        // ---------------------------------------------------------------------
        // 1. Liquid Prism Refractive Glass Hero Card (Concept #2)
        // ---------------------------------------------------------------------
        heroCard = new LiquidGlassUi.LiquidPrismHeroLayout(this);

        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setOrientation(LinearLayout.HORIZONTAL);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView heroLabel = new TextView(this);
        heroLabel.setText("Protection Engine");
        heroLabel.setTextColor(Color.argb(215, 255, 255, 255));
        heroLabel.setTextSize(13f);
        heroLabel.setTypeface(Typeface.DEFAULT_BOLD);
        heroTop.addView(heroLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        heroStatusPill = LiquidGlassUi.makePillBadge(this, "WAITING", LiquidGlassUi.WARN_SOFT, LiquidGlassUi.WARN);
        heroTop.addView(heroStatusPill);
        heroCard.addView(heroTop);

        heroHeadline = new TextView(this);
        heroHeadline.setTextColor(Color.WHITE);
        heroHeadline.setTextSize(26f);
        heroHeadline.setTypeface(Typeface.DEFAULT_BOLD);
        heroHeadline.setPadding(0, dp(12), 0, dp(4));
        heroCard.addView(heroHeadline);

        heroSubtitle = new TextView(this);
        heroSubtitle.setTextColor(Color.argb(200, 240, 244, 255));
        heroSubtitle.setTextSize(12.8f);
        heroSubtitle.setPadding(0, 0, 0, dp(18));
        heroCard.addView(heroSubtitle);

        LinearLayout heroActions = new LinearLayout(this);
        heroActions.setOrientation(LinearLayout.HORIZONTAL);
        heroAddAppBtn = LiquidGlassUi.makeClearGlassButton(this, "+ Add App", v -> openAppPickerDialog());
        LinearLayout.LayoutParams hlp1 = new LinearLayout.LayoutParams(0, dp(48), 1f);
        hlp1.rightMargin = dp(10);
        heroActions.addView(heroAddAppBtn, hlp1);
        heroActions.addView(LiquidGlassUi.makeClearGlassButton(this, "Quick Test", v -> launchTestApp()),
                new LinearLayout.LayoutParams(0, dp(48), 1f));
        heroCard.addView(heroActions);

        root.addView(heroCard, LiquidGlassUi.panelLp(this, 16));

        // ---------------------------------------------------------------------
        // 2. Runtime Overview Panel (Always-On Core Summary + Scope Counters)
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "Runtime Overview", "Export JSON", v -> exportJsonDiagnostics(true)));

        LinearLayout overviewPanel = LiquidGlassUi.makePanel(this);
        LinearLayout metricsRow = new LinearLayout(this);
        metricsRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout col1 = new LinearLayout(this);
        col1.setOrientation(LinearLayout.VERTICAL);
        TextView m1Lbl = new TextView(this);
        m1Lbl.setText("Core System Scope");
        m1Lbl.setTextColor(LiquidGlassUi.MUTED);
        m1Lbl.setTextSize(12.5f);
        metricSysCount = new TextView(this);
        metricSysCount.setText("0 / 6");
        metricSysCount.setTextColor(LiquidGlassUi.OK);
        metricSysCount.setTextSize(20f);
        metricSysCount.setTypeface(Typeface.DEFAULT_BOLD);
        col1.addView(m1Lbl);
        col1.addView(metricSysCount);

        LinearLayout col2 = new LinearLayout(this);
        col2.setOrientation(LinearLayout.VERTICAL);
        TextView m2Lbl = new TextView(this);
        m2Lbl.setText("User Apps Scoped");
        m2Lbl.setTextColor(LiquidGlassUi.MUTED);
        m2Lbl.setTextSize(12.5f);
        metricAppCount = new TextView(this);
        metricAppCount.setText("0 apps");
        metricAppCount.setTextColor(LiquidGlassUi.ACCENT);
        metricAppCount.setTextSize(20f);
        metricAppCount.setTypeface(Typeface.DEFAULT_BOLD);
        col2.addView(m2Lbl);
        col2.addView(metricAppCount);

        metricsRow.addView(col1, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        metricsRow.addView(col2, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        overviewPanel.addView(metricsRow);

        overviewPanel.addView(LiquidGlassUi.makeDivider(this));

        metricFrameworkLine = new TextView(this);
        metricFrameworkLine.setTextColor(LiquidGlassUi.INK);
        metricFrameworkLine.setTextSize(13f);
        overviewPanel.addView(metricFrameworkLine);

        TextView alwaysOnInfo = new TextView(this);
        alwaysOnInfo.setText("Always-on core: Android 17 ScreenCaptureInternal, ColorOS 17 Privacy/Mirage, Sensitive OTP, VirtualDisplay & Per-App FLAG_SECURE.\nRecommended stack: Zygisk Next + JingMatrix Vector v2.2+ (API 101/102).");
        alwaysOnInfo.setTextColor(LiquidGlassUi.MUTED);
        alwaysOnInfo.setTextSize(12f);
        alwaysOnInfo.setPadding(0, dp(6), 0, 0);
        overviewPanel.addView(alwaysOnInfo);

        root.addView(overviewPanel, LiquidGlassUi.panelLp(this, 16));

        // ---------------------------------------------------------------------
        // 3. Scope Manager Panel (Core System + Dynamic User App List)
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "Scope Manager", "Refresh", v -> refreshStatusUi()));

        LinearLayout scopePanel = LiquidGlassUi.makePanel(this);

        TextView coreSub = new TextView(this);
        coreSub.setText("CORE SYSTEM & OEM TARGETS");
        coreSub.setTextColor(LiquidGlassUi.MUTED);
        coreSub.setTextSize(11f);
        coreSub.setTypeface(Typeface.DEFAULT_BOLD);
        coreSub.setPadding(0, 0, 0, dp(6));
        scopePanel.addView(coreSub);

        coreScopeContainer = new LinearLayout(this);
        coreScopeContainer.setOrientation(LinearLayout.VERTICAL);
        scopePanel.addView(coreScopeContainer);

        requestCoreScopeBtn = LiquidGlassUi.makePrimaryGlassButton(this, "Request All 6 Core System Scopes", v -> requestRecommendedScope());
        LinearLayout.LayoutParams reqLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        reqLp.topMargin = dp(10);
        scopePanel.addView(requestCoreScopeBtn, reqLp);

        scopePanel.addView(LiquidGlassUi.makeDivider(this));

        TextView userSub = new TextView(this);
        userSub.setText("OPTIONAL PER-APP SCOPE (MEDIASTORE & CLIENT STEALTH)");
        userSub.setTextColor(LiquidGlassUi.MUTED);
        userSub.setTextSize(11f);
        userSub.setTypeface(Typeface.DEFAULT_BOLD);
        userSub.setPadding(0, dp(2), 0, dp(6));
        scopePanel.addView(userSub);

        userScopeContainer = new LinearLayout(this);
        userScopeContainer.setOrientation(LinearLayout.VERTICAL);
        scopePanel.addView(userScopeContainer);

        browseAppsBtn = LiquidGlassUi.makeSoftGlassButton(this, "+ Browse & Add Apps to Scope", v -> openAppPickerDialog());
        LinearLayout.LayoutParams browseLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        browseLp.topMargin = dp(12);
        scopePanel.addView(browseAppsBtn, browseLp);

        root.addView(scopePanel, LiquidGlassUi.panelLp(this, 16));

        // ---------------------------------------------------------------------
        // 4. Optional Live Preferences (Only 4 meaningful user choices!)
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "Optional Controls (Live)", "Reset Defaults", v -> resetOptionalToggles()));

        LinearLayout togglePanel = LiquidGlassUi.makePanel(this);
        TextView liveHint = new TextView(this);
        liveHint.setText("Essential Android 17 & OEM bypasses run automatically. Toggle only behavior trade-offs below:");
        liveHint.setTextColor(LiquidGlassUi.MUTED);
        liveHint.setTextSize(12f);
        liveHint.setPadding(0, 0, 0, dp(8));
        togglePanel.addView(liveHint);

        addToggleRow(togglePanel, "01", Prefs.KEY_UNSECURE_SURFACE,
                "Root-Level Unsecure Surfaces",
                "Clears SurfaceFlinger secure flag for adb screencap, scrcpy & 3rd-party recorders. Turn off only if a DRM player complains.");
        addToggleRow(togglePanel, "02", Prefs.KEY_RECENTS_PREVIEW,
                "Unblock Recents Thumbnails",
                "Shows app content in multitasking overview instead of blacking out private screens.");
        addToggleRow(togglePanel, "03", Prefs.KEY_ANTI_DETECTION,
                "Block Capture Callbacks (API 34/35+)",
                "Suppresses system screenshot & screen-recording detection callbacks in system_server and SystemUI.");
        addToggleRow(togglePanel, "04", Prefs.KEY_MEDIA_STEALTH,
                "MediaStore & FileObserver Stealth",
                "Blocks screenshot folder FileObserver & live MediaStore observers in user-scoped apps (gallery photo picker stays intact).");
        addToggleRow(togglePanel, "05", Prefs.KEY_DISABLE_SAFE_VOLUME,
                "Disable Safe Volume Warnings",
                "Blocks headphone Safe Media Volume, CSD hearing-dose popups, and automatic volume lowering on wired & Bluetooth audio (default OFF).");

        root.addView(togglePanel, LiquidGlassUi.panelLp(this, 16));

        // ---------------------------------------------------------------------
        // 5. Diagnostics Export (.json) & Bug Reporting (Fixed clean layout!)
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "Diagnostics & Bug Reports", null, null));

        LinearLayout diagPanel = LiquidGlassUi.makePanel(this);
        probeSummaryView = new TextView(this);
        probeSummaryView.setTextColor(LiquidGlassUi.MUTED);
        probeSummaryView.setTextSize(12f);
        probeSummaryView.setTypeface(Typeface.MONOSPACE);
        probeSummaryView.setPadding(0, 0, 0, dp(10));
        diagPanel.addView(probeSummaryView);

        lastExportView = new TextView(this);
        lastExportView.setTextColor(LiquidGlassUi.OK);
        lastExportView.setTextSize(11.8f);
        lastExportView.setTypeface(Typeface.MONOSPACE);
        lastExportView.setVisibility(View.GONE);
        lastExportView.setPadding(0, 0, 0, dp(10));
        diagPanel.addView(lastExportView);

        // Full-width primary action: Export JSON diagnostic file to Downloads + Share
        Button exportJsonBtn = LiquidGlassUi.makePrimaryGlassButton(this, "Export Diagnostic Log (.json)", v -> exportJsonDiagnostics(true));
        LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        expLp.bottomMargin = dp(10);
        diagPanel.addView(exportJsonBtn, expLp);

        // Clean 2-column secondary row with concise single-line labels (ZERO wrapping/clipping!)
        LinearLayout supportRow = new LinearLayout(this);
        supportRow.setOrientation(LinearLayout.HORIZONTAL);

        Button issueBtn = LiquidGlassUi.makeSoftGlassButton(this, "Report Issue", v -> openGitHubIssue());
        LinearLayout.LayoutParams issueLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        issueLp.rightMargin = dp(10);
        supportRow.addView(issueBtn, issueLp);

        Button repoBtn = LiquidGlassUi.makeSoftGlassButton(this, "GitHub Repo", v -> openUrl(Prefs.GITHUB_REPO_URL));
        supportRow.addView(repoBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));
        diagPanel.addView(supportRow);

        TextView footer = new TextView(this);
        footer.setText("Disable FlagSecure Pro " + Prefs.VERSION_LABEL + " by " + Prefs.AUTHOR + " · GPL-3.0 License\nStill blocked on a screen? Export the .json file and attach it to a GitHub Issue.");
        footer.setTextColor(LiquidGlassUi.MUTED);
        footer.setTextSize(11.5f);
        footer.setPadding(0, dp(12), 0, 0);
        diagPanel.addView(footer);

        root.addView(diagPanel, LiquidGlassUi.panelLp(this, 8));

        scroll.addView(root);
        setContentView(scroll);
    }

    private void addToggleRow(LinearLayout parent, String badgeNum, String key, String title, String desc) {
        if (parent.getChildCount() > 1) {
            parent.addView(LiquidGlassUi.makeDivider(this));
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView tile = LiquidGlassUi.makeGlyphTile(this, badgeNum, LiquidGlassUi.RAISED, LiquidGlassUi.ACCENT);
        LinearLayout.LayoutParams tileLp = (LinearLayout.LayoutParams) tile.getLayoutParams();
        tileLp.rightMargin = dp(12);
        row.addView(tile, tileLp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(LiquidGlassUi.INK);
        tvTitle.setTextSize(14f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextColor(LiquidGlassUi.MUTED);
        tvDesc.setTextSize(11.8f);
        tvDesc.setPadding(0, dp(2), 0, 0);
        textCol.addView(tvDesc);

        Switch sw = LiquidGlassUi.makeStyledSwitch(this);
        sw.setChecked(Prefs.defaultValueFor(key));
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (activePrefs != null) {
                activePrefs.edit().putBoolean(key, isChecked).apply();
            }
            updateHeroSummary();
        });
        toggleSwitches.put(key, sw);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swLp.leftMargin = dp(8);
        row.addView(sw, swLp);
        parent.addView(row);
    }

    private void resetOptionalToggles() {
        if (activePrefs != null) {
            SharedPreferences.Editor ed = activePrefs.edit();
            for (String k : Prefs.OPTIONAL_KEYS) ed.putBoolean(k, Prefs.defaultValueFor(k));
            ed.apply();
        }
        syncSwitchesFromPrefs();
        updateHeroSummary();
        Toast.makeText(this, "Restored all optional controls to defaults", Toast.LENGTH_SHORT).show();
    }

    private void syncSwitchesFromPrefs() {
        if (activePrefs == null) return;
        for (Map.Entry<String, Switch> e : toggleSwitches.entrySet()) {
            e.getValue().setChecked(activePrefs.getBoolean(e.getKey(), Prefs.defaultValueFor(e.getKey())));
        }
    }

    private void updateHeroSummary() {
        if (xposedService != null) {
            int optOn = 0;
            for (Switch sw : toggleSwitches.values()) {
                if (sw.isChecked()) optOn++;
            }
            heroHeadline.setText("Core Active · " + optOn + "/" + Prefs.OPTIONAL_KEYS.size() + " Extra");
        } else {
            heroHeadline.setText("Module Not Bound");
        }
    }

    private void refreshStatusUi() {
        XposedService svc = xposedService;
        coreScopeContainer.removeAllViews();
        userScopeContainer.removeAllViews();

        if (svc != null) {
            heroCard.setActiveTone(true);
            boolean hasRemote = (svc.getFrameworkProperties() & XposedService.PROP_CAP_REMOTE) != 0;
            updatePill(heroStatusPill, "● ACTIVE", Color.argb(185, 20, 60, 38), LiquidGlassUi.OK);
            updateHeroSummary();
            heroSubtitle.setText(svc.getFrameworkName() + " " + svc.getFrameworkVersion()
                    + " · LibXposed API " + svc.getApiVersion()
                    + " · RemotePrefs " + (hasRemote ? "OK" : "Fallback"));

            metricFrameworkLine.setText("Connected: " + svc.getFrameworkName() + " " + svc.getFrameworkVersion()
                    + " (build " + svc.getFrameworkVersionCode() + ", API " + svc.getApiVersion() + ")");

            List<String> curScope = svc.getScope();
            int okCore = 0;
            for (String p : Prefs.RECOMMENDED_SCOPE) {
                boolean active = curScope != null && (curScope.contains(p) || ("system".equals(p) && curScope.contains("android")));
                if (active) okCore++;
                coreScopeContainer.addView(makeScopeRow(p, null, active));
            }
            metricSysCount.setText(okCore + " / " + Prefs.RECOMMENDED_SCOPE.size());
            metricSysCount.setTextColor(okCore == Prefs.RECOMMENDED_SCOPE.size() ? LiquidGlassUi.OK : LiquidGlassUi.WARN);
            requestCoreScopeBtn.setVisibility(okCore < Prefs.RECOMMENDED_SCOPE.size() ? View.VISIBLE : View.GONE);

            List<String> userApps = new ArrayList<>();
            if (curScope != null) {
                for (String s : curScope) {
                    if (!Prefs.RECOMMENDED_SCOPE.contains(s) && !"android".equals(s)) {
                        userApps.add(s);
                    }
                }
            }
            Collections.sort(userApps);
            metricAppCount.setText(userApps.size() + (userApps.size() == 1 ? " app" : " apps"));

            if (userApps.isEmpty()) {
                TextView empty = new TextView(this);
                empty.setText("No extra user apps scoped. Core system hooks already cover most apps; add specific apps only if they run MediaStore/FileObserver screenshot alerts.");
                empty.setTextColor(LiquidGlassUi.MUTED);
                empty.setTextSize(12.2f);
                empty.setPadding(0, dp(4), 0, dp(4));
                userScopeContainer.addView(empty);
            } else {
                PackageManager pm = getPackageManager();
                for (String pkg : userApps) {
                    userScopeContainer.addView(makeScopeRow(resolveAppLabel(pm, pkg), pkg, true));
                }
            }
            heroAddAppBtn.setEnabled(true);
            browseAppsBtn.setEnabled(true);
        } else {
            heroCard.setActiveTone(false);
            updatePill(heroStatusPill, "○ INACTIVE", LiquidGlassUi.WARN_SOFT, LiquidGlassUi.WARN);
            heroHeadline.setText("Module Not Bound");
            heroSubtitle.setText("Enable in Vector / LSPosed Manager, select the 6 System scopes, and reboot. After a soft reboot, swipe-close and reopen this app.");

            metricSysCount.setText("— / 6");
            metricSysCount.setTextColor(LiquidGlassUi.WARN);
            metricAppCount.setText("—");
            metricFrameworkLine.setText("XposedService not connected yet (recommended: Zygisk Next + Vector v2.2+).");

            for (String p : Prefs.RECOMMENDED_SCOPE) {
                coreScopeContainer.addView(makeScopeRow(p, null, false));
            }
            requestCoreScopeBtn.setVisibility(View.GONE);

            TextView hint = new TextView(this);
            hint.setText("Activate this module in your Xposed manager first to browse and add user apps to Scope.");
            hint.setTextColor(LiquidGlassUi.MUTED);
            hint.setTextSize(12.2f);
            userScopeContainer.addView(hint);
            heroAddAppBtn.setEnabled(false);
            browseAppsBtn.setEnabled(false);
        }
    }

    private LinearLayout makeScopeRow(String primary, String secondary, boolean active) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(5), 0, dp(5));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tv1 = new TextView(this);
        tv1.setText(primary);
        tv1.setTextColor(LiquidGlassUi.INK);
        tv1.setTextSize(secondary == null ? 13f : 13.5f);
        tv1.setTypeface(secondary == null ? Typeface.MONOSPACE : Typeface.DEFAULT_BOLD);
        textCol.addView(tv1);

        if (secondary != null) {
            TextView tv2 = new TextView(this);
            tv2.setText(secondary);
            tv2.setTextColor(LiquidGlassUi.MUTED);
            tv2.setTextSize(11.5f);
            tv2.setTypeface(Typeface.MONOSPACE);
            textCol.addView(tv2);
        }

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(LiquidGlassUi.makePillBadge(
                this,
                active ? "SCOPED" : "MISSING",
                active ? LiquidGlassUi.OK_SOFT : LiquidGlassUi.WARN_SOFT,
                active ? LiquidGlassUi.OK : LiquidGlassUi.WARN));
        return row;
    }

    private void updatePill(TextView pill, String text, int bgColor, int fgColor) {
        pill.setText(text);
        pill.setTextColor(fgColor);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(999));
        pill.setBackground(bg);
    }

    // -------------------------------------------------------------------------
    // Export Structured JSON Diagnostics (.json in Downloads + Share Sheet)
    // -------------------------------------------------------------------------
    private void exportJsonDiagnostics(boolean openShare) {
        Toast.makeText(this, "Collecting ROM & hook diagnostics...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String json = DiagnosticsExporter.buildJsonReport(MainActivity.this, xposedService, activePrefs);
            DiagnosticsExporter.ExportResult res = DiagnosticsExporter.exportToDownloads(
                    MainActivity.this, "flagsecure-pro-report", json);
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("FlagSecurePro JSON", json));
                }
                if (res.uri != null) {
                    lastExportView.setText("Saved: Download/" + res.fileName + " (JSON also copied)");
                    lastExportView.setVisibility(View.VISIBLE);
                    Toast.makeText(MainActivity.this, "Saved to Download/" + res.fileName, Toast.LENGTH_LONG).show();
                    if (openShare) {
                        DiagnosticsExporter.shareExportedJson(MainActivity.this, res);
                    }
                } else {
                    lastExportView.setText("JSON copied to clipboard (file export note: " + res.error + ")");
                    lastExportView.setVisibility(View.VISIBLE);
                    Toast.makeText(MainActivity.this, "JSON copied to clipboard", Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    private void openGitHubIssue() {
        exportJsonDiagnostics(false);
        openUrl(Prefs.GITHUB_ISSUES_URL);
    }

    // -------------------------------------------------------------------------
    // Generic Searchable Installed App Picker Dialog (Lazy Icon Loading)
    // -------------------------------------------------------------------------
    private static final class AppEntry {
        final String label;
        final String pkg;
        Drawable icon;
        final boolean isSystem;
        final boolean alreadyScoped;

        AppEntry(String label, String pkg, Drawable icon, boolean isSystem, boolean alreadyScoped) {
            this.label = label;
            this.pkg = pkg;
            this.icon = icon;
            this.isSystem = isSystem;
            this.alreadyScoped = alreadyScoped;
        }
    }

    private void openAppPickerDialog() {
        XposedService svc = xposedService;
        if (svc == null) {
            Toast.makeText(this, "Activate module in Vector / LSPosed first", Toast.LENGTH_SHORT).show();
            return;
        }

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackground(LiquidGlassUi.makePanelDrawable(this, LiquidGlassUi.SURFACE, 22));
        container.setPadding(dp(18), dp(18), dp(18), dp(16));

        TextView dTitle = new TextView(this);
        dTitle.setText("Add Apps to Scope");
        dTitle.setTextColor(LiquidGlassUi.INK);
        dTitle.setTextSize(18f);
        dTitle.setTypeface(Typeface.DEFAULT_BOLD);
        container.addView(dTitle);

        TextView dSub = new TextView(this);
        dSub.setText("Select apps needing client-side FLAG_SECURE or MediaStore/FileObserver stealth. Avoid scoping banking apps unless needed.");
        dSub.setTextColor(LiquidGlassUi.MUTED);
        dSub.setTextSize(12f);
        dSub.setPadding(0, dp(4), 0, dp(12));
        container.addView(dSub);

        EditText searchInput = new EditText(this);
        searchInput.setHint("Search app name or package...");
        searchInput.setHintTextColor(LiquidGlassUi.MUTED);
        searchInput.setTextColor(LiquidGlassUi.INK);
        searchInput.setTextSize(14.5f);
        searchInput.setSingleLine(true);
        searchInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setColor(LiquidGlassUi.RAISED);
        inputBg.setCornerRadius(dp(14));
        inputBg.setStroke(dp(1), LiquidGlassUi.EDGE);
        searchInput.setBackground(inputBg);
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        searchLp.bottomMargin = dp(8);
        container.addView(searchInput, searchLp);

        CheckBox showSysCheck = new CheckBox(this);
        showSysCheck.setText("Include system apps");
        showSysCheck.setTextColor(LiquidGlassUi.MUTED);
        showSysCheck.setTextSize(12.5f);
        container.addView(showSysCheck);

        ScrollView listScroll = new ScrollView(this);
        LinearLayout listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(listContainer);

        TextView loadingTv = new TextView(this);
        loadingTv.setText("Loading installed apps...");
        loadingTv.setTextColor(LiquidGlassUi.MUTED);
        loadingTv.setGravity(Gravity.CENTER);
        loadingTv.setPadding(0, dp(24), 0, dp(24));
        listContainer.addView(loadingTv);

        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(340));
        scrollLp.topMargin = dp(6);
        scrollLp.bottomMargin = dp(12);
        container.addView(listScroll, scrollLp);

        final Set<String> selectedPkgs = new HashSet<>();
        final List<AppEntry> allApps = new ArrayList<>();

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);

        Button cancelBtn = LiquidGlassUi.makeSoftGlassButton(this, "Cancel", v -> dialog.dismiss());
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        cancelLp.rightMargin = dp(10);
        footer.addView(cancelBtn, cancelLp);

        Button applyBtn = LiquidGlassUi.makePrimaryGlassButton(this, "Add (0)", v -> {
            if (selectedPkgs.isEmpty()) {
                Toast.makeText(this, "Select at least one app first", Toast.LENGTH_SHORT).show();
                return;
            }
            List<String> reqList = new ArrayList<>(selectedPkgs);
            dialog.dismiss();
            requestAppScope(reqList);
        });
        footer.addView(applyBtn, new LinearLayout.LayoutParams(0, dp(48), 1.3f));
        container.addView(footer);

        Runnable renderList = () -> {
            String query = searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
            boolean includeSys = showSysCheck.isChecked();
            listContainer.removeAllViews();
            int shown = 0;
            for (AppEntry entry : allApps) {
                if (!includeSys && entry.isSystem && !entry.alreadyScoped) continue;
                if (!query.isEmpty()
                        && !entry.label.toLowerCase(Locale.ROOT).contains(query)
                        && !entry.pkg.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4), dp(8), dp(4), dp(8));

                ImageView iv = new ImageView(this);
                Drawable cachedIcon = entry.icon;
                if (cachedIcon == null) {
                    try {
                        cachedIcon = getPackageManager().getApplicationIcon(entry.pkg);
                        entry.icon = cachedIcon;
                    } catch (Throwable ignored) {}
                }
                if (cachedIcon != null) iv.setImageDrawable(cachedIcon);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(34), dp(34));
                ivLp.rightMargin = dp(10);
                row.addView(iv, ivLp);

                LinearLayout info = new LinearLayout(this);
                info.setOrientation(LinearLayout.VERTICAL);
                TextView nameTv = new TextView(this);
                nameTv.setText(entry.label);
                nameTv.setTextColor(LiquidGlassUi.INK);
                nameTv.setTextSize(13.5f);
                nameTv.setTypeface(Typeface.DEFAULT_BOLD);
                info.addView(nameTv);

                TextView pkgTv = new TextView(this);
                pkgTv.setText(entry.pkg);
                pkgTv.setTextColor(LiquidGlassUi.MUTED);
                pkgTv.setTextSize(11f);
                pkgTv.setTypeface(Typeface.MONOSPACE);
                info.addView(pkgTv);
                row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (entry.alreadyScoped) {
                    row.addView(LiquidGlassUi.makePillBadge(this, "SCOPED", LiquidGlassUi.OK_SOFT, LiquidGlassUi.OK));
                } else {
                    CheckBox cb = new CheckBox(this);
                    cb.setChecked(selectedPkgs.contains(entry.pkg));
                    cb.setOnCheckedChangeListener((b, checked) -> {
                        if (checked) selectedPkgs.add(entry.pkg);
                        else selectedPkgs.remove(entry.pkg);
                        applyBtn.setText("Add (" + selectedPkgs.size() + ")");
                    });
                    row.setOnClickListener(v -> cb.setChecked(!cb.isChecked()));
                    row.addView(cb);
                }

                listContainer.addView(row);
                shown++;
                if (shown >= 120) break;
            }
            if (shown == 0) {
                TextView empty = new TextView(this);
                empty.setText("No matching apps found.");
                empty.setTextColor(LiquidGlassUi.MUTED);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, dp(24), 0, dp(24));
                listContainer.addView(empty);
            }
        };

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderList.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        showSysCheck.setOnCheckedChangeListener((b, checked) -> renderList.run());

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.92f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();

        new Thread(() -> {
            PackageManager pm = getPackageManager();
            List<String> curScope = svc.getScope();
            Set<String> scopeSet = curScope != null ? new HashSet<>(curScope) : Collections.emptySet();
            List<ApplicationInfo> infos = pm.getInstalledApplications(0);
            List<AppEntry> loaded = new ArrayList<>();
            for (ApplicationInfo ai : infos) {
                if (Prefs.MODULE_PKG.equals(ai.packageName)) continue;
                if (Prefs.RECOMMENDED_SCOPE.contains(ai.packageName)) continue;
                boolean isSys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                        && (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0;
                String label;
                try {
                    CharSequence cs = pm.getApplicationLabel(ai);
                    label = cs != null ? cs.toString() : ai.packageName;
                } catch (Throwable t) {
                    label = ai.packageName;
                }
                loaded.add(new AppEntry(label, ai.packageName, null, isSys, scopeSet.contains(ai.packageName)));
            }
            Collections.sort(loaded, Comparator
                    .comparing((AppEntry e) -> !e.alreadyScoped)
                    .thenComparing(e -> e.label.toLowerCase(Locale.ROOT)));
            runOnUiThread(() -> {
                allApps.clear();
                allApps.addAll(loaded);
                renderList.run();
            });
        }).start();
    }

    private void requestRecommendedScope() {
        XposedService svc = xposedService;
        if (svc == null) return;
        try {
            svc.requestScope(Prefs.RECOMMENDED_SCOPE, new XposedService.OnScopeEventListener() {
                @Override
                public void onScopeRequestApproved(List<String> approved) {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "Core system scope approved! Reboot once to activate system_server hooks.", Toast.LENGTH_LONG).show();
                        refreshStatusUi();
                    });
                }

                @Override
                public void onScopeRequestFailed(String message) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Scope request declined: " + message, Toast.LENGTH_LONG).show());
                }
            });
        } catch (Throwable t) {
            Toast.makeText(this, "requestScope error: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void requestAppScope(List<String> pkgs) {
        XposedService svc = xposedService;
        if (svc == null) return;
        try {
            svc.requestScope(pkgs, new XposedService.OnScopeEventListener() {
                @Override
                public void onScopeRequestApproved(List<String> approved) {
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "Added to Scope! Force-stop and reopen the selected app(s) (no reboot needed).", Toast.LENGTH_LONG).show();
                        refreshStatusUi();
                    });
                }

                @Override
                public void onScopeRequestFailed(String message) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Scope request failed: " + message, Toast.LENGTH_LONG).show());
                }
            });
        } catch (Throwable t) {
            Toast.makeText(this, "requestScope error: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void runRomProbe() {
        String[][] checks = {
                {"android.window.ScreenCaptureInternal", "A17 ScreenCaptureInternal"},
                {"android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer", "A17 ScreenshotHardwareBuffer"},
                {"android.window.ScreenCapture$ScreenshotHardwareBuffer", "A14-16 Legacy ScreenshotBuffer"},
                {"android.window.ScreenCapture$ScreenCaptureParams", "A17 ScreenCaptureParams"},
                {"com.oplus.screenshot.OplusScreenCapture$ScreenshotHardwareBuffer", "ColorOS OplusScreenCapture Buffer"},
                {"com.oplus.screenshot.OplusScreenCapture$CaptureArgs$Builder", "ColorOS OplusScreenCapture Builder"},
        };
        StringBuilder sb = new StringBuilder();
        for (String[] row : checks) {
            boolean exists = classExists(row[0]);
            sb.append(exists ? "[FOUND]  " : "[ABSENT] ").append(row[1]).append("\n");
        }
        probeSummaryView.setText(sb.toString().trim());
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot open browser: " + url, Toast.LENGTH_SHORT).show();
        }
    }

    private String resolveAppLabel(PackageManager pm, String pkg) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence cs = pm.getApplicationLabel(ai);
            return cs != null ? cs.toString() : pkg;
        } catch (Throwable t) {
            return pkg;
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

    private void launchTestApp() {
        Intent i = getPackageManager().getLaunchIntentForPackage(Prefs.TEST_APP_PKG);
        if (i != null) {
            startActivity(i);
        } else {
            Toast.makeText(this, "Install FlagSecureTestSuite APK first (" + Prefs.TEST_APP_PKG + ")", Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int v) {
        return LiquidGlassUi.dp(this, v);
    }
}
