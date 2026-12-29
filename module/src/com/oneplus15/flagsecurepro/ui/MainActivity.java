package com.oneplus15.flagsecurepro.ui;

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

import com.oneplus15.flagsecurepro.Prefs;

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

    // Hero Pocket views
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

        // Top Bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(2), 0, dp(2), dp(14));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView appTitle = new TextView(this);
        appTitle.setText("Disable FlagSecure Pro");
        appTitle.setTextColor(LiquidGlassUi.INK);
        appTitle.setTextSize(24f);
        appTitle.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(appTitle);

        TextView deviceLine = new TextView(this);
        deviceLine.setText("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ") · "
                + Build.MANUFACTURER + " " + Build.MODEL);
        deviceLine.setTextColor(LiquidGlassUi.MUTED);
        deviceLine.setTextSize(12.5f);
        titleCol.addView(deviceLine);

        topBar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(LiquidGlassUi.makePillBadge(this, Prefs.VERSION_LABEL, LiquidGlassUi.ACCENT_SOFT, LiquidGlassUi.ON_ACCENT_SOFT));
        root.addView(topBar);

        // ---------------------------------------------------------------------
        // 1. Indigo Pocket Hero Card (new finance inspired + clear liquid glass buttons)
        // ---------------------------------------------------------------------
        LiquidGlassUi.HeroPocketLayout hero = new LiquidGlassUi.HeroPocketLayout(this);

        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setOrientation(LinearLayout.HORIZONTAL);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView heroLabel = new TextView(this);
        heroLabel.setText("Xposed Protection Engine");
        heroLabel.setTextColor(LiquidGlassUi.HERO_DIM);
        heroLabel.setTextSize(13.5f);
        heroLabel.setTypeface(Typeface.DEFAULT_BOLD);
        heroTop.addView(heroLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        heroStatusPill = LiquidGlassUi.makePillBadge(this, "WAITING", LiquidGlassUi.WARN_SOFT, LiquidGlassUi.WARN);
        heroTop.addView(heroStatusPill);
        hero.addView(heroTop);

        heroHeadline = new TextView(this);
        heroHeadline.setTextColor(Color.WHITE);
        heroHeadline.setTextSize(28f);
        heroHeadline.setTypeface(Typeface.DEFAULT_BOLD);
        heroHeadline.setPadding(0, dp(16), 0, dp(4));
        hero.addView(heroHeadline);

        heroSubtitle = new TextView(this);
        heroSubtitle.setTextColor(LiquidGlassUi.HERO_DIM);
        heroSubtitle.setTextSize(13f);
        heroSubtitle.setPadding(0, 0, 0, dp(18));
        hero.addView(heroSubtitle);

        // Clear glass action row (uniform 48dp height, 10dp gap, over Indigo background)
        LinearLayout heroActions = new LinearLayout(this);
        heroActions.setOrientation(LinearLayout.HORIZONTAL);

        heroAddAppBtn = LiquidGlassUi.makeClearGlassButton(this, "+ Add App", v -> openAppPickerDialog());
        LinearLayout.LayoutParams btn1Lp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        btn1Lp.rightMargin = dp(10);
        heroActions.addView(heroAddAppBtn, btn1Lp);

        Button heroTestBtn = LiquidGlassUi.makeClearGlassButton(this, "Quick Test", v -> launchTestApp());
        heroActions.addView(heroTestBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));
        hero.addView(heroActions);

        root.addView(hero, LiquidGlassUi.panelLp(this, 16));

        // ---------------------------------------------------------------------
        // 2. Runtime Overview Panel (2-col summary + Recommended Stack)
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "Runtime Overview", "Copy Report", v -> copyDiagnosticsToClipboard(true)));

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

        TextView recStack = new TextView(this);
        recStack.setText("Recommended Android 17 stack: Zygisk Next + JingMatrix Vector v2.2+ (libxposed API 101/102). Legacy Xposed API 82 fallback is bundled.");
        recStack.setTextColor(LiquidGlassUi.MUTED);
        recStack.setTextSize(12f);
        recStack.setPadding(0, dp(6), 0, 0);
        overviewPanel.addView(recStack);

        root.addView(overviewPanel, LiquidGlassUi.panelLp(this, 16));

        // ---------------------------------------------------------------------
        // 3. Scope Manager Panel (Core System + Dynamic User App List)
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "Scope Manager", "Refresh", v -> refreshStatusUi()));

        LinearLayout scopePanel = LiquidGlassUi.makePanel(this);

        TextView coreSub = new TextView(this);
        coreSub.setText("SYSTEM & OEM HOOK TARGETS");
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
        userSub.setText("OPTIONAL PER-APP SCOPE (CLIENT STEALTH & MEDIASTORE)");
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
        // 4. 9 Live Protection Layers Panel
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "Protection Layers (Live)", "Enable All", v -> resetAllToggles()));

        LinearLayout togglePanel = LiquidGlassUi.makePanel(this);
        TextView liveHint = new TextView(this);
        liveHint.setText("Applied immediately via RemotePreferences without rebooting once the module is active in system_server.");
        liveHint.setTextColor(LiquidGlassUi.MUTED);
        liveHint.setTextSize(12f);
        liveHint.setPadding(0, 0, 0, dp(8));
        togglePanel.addView(liveHint);

        addToggleRow(togglePanel, "01", Prefs.KEY_CAPTURE_CORE,
                "Android 17 & Oplus Capture Core",
                "Hooks ScreenCaptureInternal$ScreenshotHardwareBuffer, CaptureArgs policies & OplusScreenCapture.");
        addToggleRow(togglePanel, "02", Prefs.KEY_UNSECURE_SURFACE,
                "Root-Level Unsecure Surfaces",
                "Enables getDisableSecureWindows and clears isSecureLocked/setSecureLocked for screencap & casting.");
        addToggleRow(togglePanel, "03", Prefs.KEY_COLOROS_PRIVACY,
                "ColorOS / OxygenOS 17 Privacy Stack",
                "Bypasses OplusMirage Privacy, ScreenProtectionController, OplusWindowDumpUtils & SecurePay kill guard.");
        addToggleRow(togglePanel, "04", Prefs.KEY_SENSITIVE_BYPASS,
                "Sensitive Content & OTP Protection",
                "Bypasses Android 15–17 SensitiveContentProtectionManagerService and SensitiveContentPackages.");
        addToggleRow(togglePanel, "05", Prefs.KEY_VIRTUAL_DISPLAY,
                "Screen Recording & VirtualDisplay",
                "Forces secure capture flag on DisplayControl (2-arg & 6-arg + native) and VirtualDisplayAdapter.");
        addToggleRow(togglePanel, "06", Prefs.KEY_RECENTS_PREVIEW,
                "Recents Thumbnail Unblock",
                "Prevents task overview blackout via ActivityRecord, ActivityClientController & Task.isSecure.");
        addToggleRow(togglePanel, "07", Prefs.KEY_ANTI_DETECTION,
                "Anti-Detection (API 34+ & 35+)",
                "Blocks ScreenCaptureObserver and ScreenRecordingCallback directly in system_server & SystemUI.");
        addToggleRow(togglePanel, "08", Prefs.KEY_CLIENT_HOOKS,
                "Per-App Client Hooks",
                "Safe client-side FLAG_SECURE & SurfaceView.setSecure strip for apps explicitly added to Scope.");
        addToggleRow(togglePanel, "09", Prefs.KEY_MEDIA_STEALTH,
                "MediaStore & FileObserver Stealth",
                "Suppresses screenshot folder FileObserver & MediaStore ContentObserver in scoped apps without breaking gallery picker.");

        root.addView(togglePanel, LiquidGlassUi.panelLp(this, 16));

        // ---------------------------------------------------------------------
        // 5. ROM Diagnostics & Community Support Panel
        // ---------------------------------------------------------------------
        root.addView(LiquidGlassUi.makeSectionHeader(this, "ROM Probe & Issue Reporting", null, null));

        LinearLayout diagPanel = LiquidGlassUi.makePanel(this);
        probeSummaryView = new TextView(this);
        probeSummaryView.setTextColor(LiquidGlassUi.MUTED);
        probeSummaryView.setTextSize(12f);
        probeSummaryView.setTypeface(Typeface.MONOSPACE);
        probeSummaryView.setPadding(0, 0, 0, dp(14));
        diagPanel.addView(probeSummaryView);

        LinearLayout supportRow = new LinearLayout(this);
        supportRow.setOrientation(LinearLayout.HORIZONTAL);

        Button issueBtn = LiquidGlassUi.makePrimaryGlassButton(this, "Report Bug / Issue", v -> openGitHubIssue());
        LinearLayout.LayoutParams issueLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        issueLp.rightMargin = dp(10);
        supportRow.addView(issueBtn, issueLp);

        Button repoBtn = LiquidGlassUi.makeSoftGlassButton(this, "GitHub Repo", v -> openUrl(Prefs.GITHUB_REPO_URL));
        supportRow.addView(repoBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));
        diagPanel.addView(supportRow);

        TextView footer = new TextView(this);
        footer.setText("Disable FlagSecure Pro " + Prefs.VERSION_LABEL + " · GPL-3.0 License · github.com/aiThss/disable-flagsecure-pro\nFound a screen still blocked on your ROM? Tap 'Report Bug / Issue' — diagnostics are copied automatically.");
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
        sw.setChecked(true);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (activePrefs != null) {
                activePrefs.edit().putBoolean(key, isChecked).apply();
            }
            updateHeroEnabledCount();
        });
        toggleSwitches.put(key, sw);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swLp.leftMargin = dp(8);
        row.addView(sw, swLp);
        parent.addView(row);
    }

    private void resetAllToggles() {
        if (activePrefs != null) {
            SharedPreferences.Editor ed = activePrefs.edit();
            for (String k : Prefs.ALL_KEYS) ed.putBoolean(k, true);
            ed.apply();
        }
        syncSwitchesFromPrefs();
        updateHeroEnabledCount();
        Toast.makeText(this, "Enabled all 9 protection layers", Toast.LENGTH_SHORT).show();
    }

    private void syncSwitchesFromPrefs() {
        if (activePrefs == null) return;
        for (Map.Entry<String, Switch> e : toggleSwitches.entrySet()) {
            e.getValue().setChecked(activePrefs.getBoolean(e.getKey(), true));
        }
    }

    private void updateHeroEnabledCount() {
        int enabled = 0;
        for (Switch sw : toggleSwitches.values()) {
            if (sw.isChecked()) enabled++;
        }
        if (xposedService != null) {
            heroHeadline.setText(enabled + " / " + Prefs.ALL_KEYS.size() + " Layers Active");
        } else {
            heroHeadline.setText("Module Not Bound");
        }
    }

    private void refreshStatusUi() {
        XposedService svc = xposedService;
        coreScopeContainer.removeAllViews();
        userScopeContainer.removeAllViews();

        if (svc != null) {
            boolean hasRemote = (svc.getFrameworkProperties() & XposedService.PROP_CAP_REMOTE) != 0;
            updatePill(heroStatusPill, "● ACTIVE", LiquidGlassUi.OK_SOFT, LiquidGlassUi.OK);
            updateHeroEnabledCount();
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
                empty.setText("No extra user apps scoped. System hooks already unblock most screens; add specific apps below only if they run client-side MediaStore/FileObserver screenshot detection.");
                empty.setTextColor(LiquidGlassUi.MUTED);
                empty.setTextSize(12.2f);
                empty.setPadding(0, dp(4), 0, dp(4));
                userScopeContainer.addView(empty);
            } else {
                PackageManager pm = getPackageManager();
                for (String pkg : userApps) {
                    String appLabel = resolveAppLabel(pm, pkg);
                    userScopeContainer.addView(makeScopeRow(appLabel, pkg, true));
                }
            }
            heroAddAppBtn.setEnabled(true);
            browseAppsBtn.setEnabled(true);
        } else {
            updatePill(heroStatusPill, "○ INACTIVE", LiquidGlassUi.WARN_SOFT, LiquidGlassUi.WARN);
            heroHeadline.setText("Module Not Bound");
            heroSubtitle.setText("Enable in Vector / LSPosed Manager, select the 6 System scopes, and reboot. If you just soft-rebooted, swipe-close and reopen this app.");

            metricSysCount.setText("— / 6");
            metricSysCount.setTextColor(LiquidGlassUi.WARN);
            metricAppCount.setText("—");
            metricFrameworkLine.setText("XposedService not connected yet (requires Vector v2.1+ / LSPosed API 101+).");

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
    // Generic Searchable Installed App Picker Dialog (Add Any App to Scope)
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
        dSub.setText("Select apps that need client-side FLAG_SECURE or MediaStore/FileObserver screenshot stealth. Avoid scoping banking apps unless needed.");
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

        Button applyBtn = LiquidGlassUi.makePrimaryGlassButton(this, "Add Selected (0)", v -> {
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
                        applyBtn.setText("Add Selected (" + selectedPkgs.size() + ")");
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

        // Load installed packages asynchronously (lazy-load icons on render for <150ms open!)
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
        probeSummaryView.setText(buildRomProbeText());
    }

    private String buildRomProbeText() {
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
        return sb.toString().trim();
    }

    private String buildFullDiagnosticsReport() {
        XposedService svc = xposedService;
        StringBuilder sb = new StringBuilder();
        sb.append("### Disable FlagSecure Pro Diagnostics\n");
        sb.append("- Module: ").append(Prefs.VERSION_LABEL).append(" (`").append(Prefs.MODULE_PKG).append("`)\n");
        sb.append("- Device: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL)
                .append(" (`").append(Build.DEVICE).append("`)\n");
        sb.append("- Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("- Build: `").append(Build.DISPLAY).append("`\n");
        if (svc != null) {
            sb.append("- Framework: ").append(svc.getFrameworkName()).append(" ").append(svc.getFrameworkVersion())
                    .append(" (code ").append(svc.getFrameworkVersionCode()).append(", API ").append(svc.getApiVersion()).append(")\n");
            List<String> sc = svc.getScope();
            sb.append("- Active Scope (").append(sc != null ? sc.size() : 0).append("): ").append(sc).append("\n");
        } else {
            sb.append("- Framework: Not bound\n");
        }
        sb.append("- ROM Class Probe:\n```\n").append(buildRomProbeText()).append("\n```\n");
        return sb.toString();
    }

    private void copyDiagnosticsToClipboard(boolean showToast) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("FlagSecurePro Diagnostics", buildFullDiagnosticsReport()));
            if (showToast) {
                Toast.makeText(this, "Diagnostics copied to clipboard", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void openGitHubIssue() {
        copyDiagnosticsToClipboard(false);
        Toast.makeText(this, "Diagnostics copied — paste into your GitHub Issue!", Toast.LENGTH_LONG).show();
        openUrl(Prefs.GITHUB_ISSUES_URL);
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
        } catch (Throwable t) {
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
