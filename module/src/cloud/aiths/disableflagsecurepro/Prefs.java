package cloud.aiths.disableflagsecurepro;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Prefs {
    public static final String MODULE_PKG = "cloud.aiths.disableflagsecurepro";
    public static final String TEST_APP_PKG = "cloud.aiths.flagsecuretest";
    public static final String PREFS_NAME = "flagsecure_a17_prefs";
    public static final String LOG_TAG = "FlagSecureA17";
    public static final String AUTHOR = "aiThs";
    public static final String VERSION_LABEL = "v1.5.0";

    public static final String GITHUB_REPO_URL = "https://github.com/aiThss/disable-flagsecure-pro";
    public static final String GITHUB_ISSUES_URL = "https://github.com/aiThss/disable-flagsecure-pro/issues/new?template=bug_report.yml";

    // Optional user toggles (Core Capture A17, ColorOS Privacy, Sensitive/OTP, VirtualDisplay,
    // and Per-App FLAG_SECURE/SurfaceView hooks are always active automatically).
    public static final String KEY_UNSECURE_SURFACE = "enable_unsecure_surface";
    public static final String KEY_RECENTS_PREVIEW = "enable_recents_preview";
    public static final String KEY_ANTI_DETECTION = "enable_anti_detection";
    public static final String KEY_MEDIA_STEALTH = "enable_media_stealth";
    public static final String KEY_DISABLE_SAFE_VOLUME = "enable_disable_safe_volume";

    public static final List<String> RECOMMENDED_SCOPE = Collections.unmodifiableList(Arrays.asList(
            "system",
            "com.android.systemui",
            "com.oplus.screenshot",
            "com.oplus.screenrecorder",
            "com.oplus.appplatform",
            "com.oplus.securepay"
    ));

    public static final List<String> OPTIONAL_KEYS = Collections.unmodifiableList(Arrays.asList(
            KEY_UNSECURE_SURFACE,
            KEY_RECENTS_PREVIEW,
            KEY_ANTI_DETECTION,
            KEY_MEDIA_STEALTH,
            KEY_DISABLE_SAFE_VOLUME
    ));

    public static boolean defaultValueFor(String key) {
        return !KEY_DISABLE_SAFE_VOLUME.equals(key);
    }

    private Prefs() {}
}
