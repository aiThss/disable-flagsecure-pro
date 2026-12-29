package com.oneplus15.flagsecurepro;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Prefs {
    public static final String MODULE_PKG = "com.oneplus15.flagsecurepro";
    public static final String TEST_APP_PKG = "com.oneplus15.flagsecuretest";
    public static final String PREFS_NAME = "flagsecure_a17_prefs";
    public static final String LOG_TAG = "FlagSecureA17";
    public static final String VERSION_LABEL = "v1.2.0";

    public static final String GITHUB_REPO_URL = "https://github.com/aiThss/disable-flagsecure-pro";
    public static final String GITHUB_ISSUES_URL = "https://github.com/aiThss/disable-flagsecure-pro/issues/new?template=bug_report.yml";

    public static final String KEY_CAPTURE_CORE = "enable_capture_core";
    public static final String KEY_UNSECURE_SURFACE = "enable_unsecure_surface";
    public static final String KEY_COLOROS_PRIVACY = "enable_coloros_privacy";
    public static final String KEY_SENSITIVE_BYPASS = "enable_sensitive_bypass";
    public static final String KEY_VIRTUAL_DISPLAY = "enable_virtual_display";
    public static final String KEY_RECENTS_PREVIEW = "enable_recents_preview";
    public static final String KEY_ANTI_DETECTION = "enable_anti_detection";
    public static final String KEY_CLIENT_HOOKS = "enable_client_hooks";
    public static final String KEY_MEDIA_STEALTH = "enable_media_stealth";

    public static final List<String> RECOMMENDED_SCOPE = Collections.unmodifiableList(Arrays.asList(
            "system",
            "com.android.systemui",
            "com.oplus.screenshot",
            "com.oplus.screenrecorder",
            "com.oplus.appplatform",
            "com.oplus.securepay"
    ));

    public static final List<String> ALL_KEYS = Collections.unmodifiableList(Arrays.asList(
            KEY_CAPTURE_CORE,
            KEY_UNSECURE_SURFACE,
            KEY_COLOROS_PRIVACY,
            KEY_SENSITIVE_BYPASS,
            KEY_VIRTUAL_DISPLAY,
            KEY_RECENTS_PREVIEW,
            KEY_ANTI_DETECTION,
            KEY_CLIENT_HOOKS,
            KEY_MEDIA_STEALTH
    ));

    private Prefs() {}
}
