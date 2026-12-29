package cloud.aiths.disableflagsecurepro.ui;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import cloud.aiths.disableflagsecurepro.Prefs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import io.github.libxposed.service.XposedService;

/**
 * Generates structured, machine-readable JSON diagnostics (device/ROM props, Xposed API & scope,
 * reflected framework/OEM capture class signatures, OEM package versions, and recent module logcat)
 * and exports it to Downloads via MediaStore (zero storage permissions needed on Android 14-17).
 */
public final class DiagnosticsExporter {

    public static final class ExportResult {
        public final Uri uri;
        public final String fileName;
        public final String json;
        public final String error;

        public ExportResult(Uri uri, String fileName, String json, String error) {
            this.uri = uri;
            this.fileName = fileName;
            this.json = json;
            this.error = error;
        }
    }

    private static final String[] PROBE_CLASSES = {
            "android.window.ScreenCaptureInternal",
            "android.window.ScreenCaptureInternal$CaptureArgs",
            "android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer",
            "android.window.ScreenCapture",
            "android.window.ScreenCapture$CaptureArgs",
            "android.window.ScreenCapture$ScreenshotHardwareBuffer",
            "android.window.ScreenCapture$ScreenCaptureParams",
            "com.oplus.screenshot.OplusScreenCapture",
            "com.oplus.screenshot.OplusScreenCapture$ScreenshotHardwareBuffer",
            "com.oplus.screenshot.OplusScreenCapture$CaptureArgs$Builder",
            "com.oplus.miragewindow.OplusMirageWindowManager",
            "android.view.WindowManager",
            "android.media.ISoundDose",
            "android.media.ISoundDoseCallback",
            "android.media.IVolumeController",
            "com.oplus.media.OplusAudioManager"
    };

    private static final String[] OEM_PACKAGES = {
            "com.oplus.screenshot",
            "com.oplus.screenrecorder",
            "com.oplus.appplatform",
            "com.oplus.securepay",
            "com.miui.screenrecorder",
            "com.samsung.android.app.smartcapture",
            "com.vivo.smartshot",
            "com.hihonor.screenshot",
            Prefs.TEST_APP_PKG
    };

    private DiagnosticsExporter() {}

    public static String buildJsonReport(Context ctx, XposedService svc, SharedPreferences prefs) {
        try {
            JSONObject root = new JSONObject();
            root.put("schema_version", 1);
            root.put("generated_at", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date()));

            // Module info
            JSONObject mod = new JSONObject();
            mod.put("package", Prefs.MODULE_PKG);
            mod.put("author", Prefs.AUTHOR);
            mod.put("version_label", Prefs.VERSION_LABEL);
            try {
                PackageInfo pi = ctx.getPackageManager().getPackageInfo(Prefs.MODULE_PKG, 0);
                mod.put("version_name", pi.versionName);
                mod.put("version_code", pi.getLongVersionCode());
            } catch (Throwable ignored) {}
            root.put("module", mod);

            // Device & ROM info
            JSONObject dev = new JSONObject();
            dev.put("manufacturer", Build.MANUFACTURER);
            dev.put("brand", Build.BRAND);
            dev.put("model", Build.MODEL);
            dev.put("device", Build.DEVICE);
            dev.put("product", Build.PRODUCT);
            dev.put("android_release", Build.VERSION.RELEASE);
            dev.put("sdk_int", Build.VERSION.SDK_INT);
            dev.put("security_patch", Build.VERSION.SECURITY_PATCH);
            dev.put("build_display", Build.DISPLAY);
            dev.put("build_fingerprint", Build.FINGERPRINT);
            dev.put("abis", new JSONArray(Arrays.asList(Build.SUPPORTED_ABIS)));
            dev.put("oplus_rom_version", getSystemProperty("ro.build.version.oplusrom"));
            dev.put("miui_version", getSystemProperty("ro.miui.ui.version.name"));
            dev.put("oneui_version", getSystemProperty("ro.build.version.oneui"));
            dev.put("audio_safemedia_bypass", getSystemProperty("audio.safemedia.bypass"));
            dev.put("audio_safemedia_force", getSystemProperty("audio.safemedia.force"));
            dev.put("audio_safemedia_csd_force", getSystemProperty("audio.safemedia.csd.force"));
            root.put("device", dev);

            // Xposed runtime state
            JSONObject xp = new JSONObject();
            if (svc != null) {
                xp.put("bound", true);
                xp.put("framework_name", svc.getFrameworkName());
                xp.put("framework_version", svc.getFrameworkVersion());
                xp.put("framework_version_code", svc.getFrameworkVersionCode());
                xp.put("libxposed_api", svc.getApiVersion());
                xp.put("remote_prefs_supported", (svc.getFrameworkProperties() & XposedService.PROP_CAP_REMOTE) != 0);

                List<String> scope = svc.getScope();
                JSONArray activeScopeArr = new JSONArray();
                if (scope != null) {
                    for (String s : scope) activeScopeArr.put(s);
                }
                xp.put("active_scope", activeScopeArr);

                JSONArray missingCore = new JSONArray();
                int okCore = 0;
                for (String req : Prefs.RECOMMENDED_SCOPE) {
                    boolean ok = scope != null && (scope.contains(req) || ("system".equals(req) && scope.contains("android")));
                    if (ok) okCore++;
                    else missingCore.put(req);
                }
                xp.put("core_scope_ok", okCore);
                xp.put("core_scope_total", Prefs.RECOMMENDED_SCOPE.size());
                xp.put("missing_core_scope", missingCore);
            } else {
                xp.put("bound", false);
            }
            root.put("xposed", xp);

            // Live preferences + always-on core modules
            JSONObject prefObj = new JSONObject();
            JSONArray alwaysOn = new JSONArray();
            alwaysOn.put("capture_core_a17_oplus");
            alwaysOn.put("coloros_privacy_mirage_securepay");
            alwaysOn.put("sensitive_content_otp_a15_a17");
            alwaysOn.put("virtual_display_screen_recording");
            alwaysOn.put("per_app_flag_secure_surfaceview");
            prefObj.put("always_on_core", alwaysOn);
            for (String key : Prefs.OPTIONAL_KEYS) {
                boolean def = Prefs.defaultValueFor(key);
                prefObj.put(key, prefs == null ? def : prefs.getBoolean(key, def));
            }
            root.put("preferences", prefObj);

            // Deep ROM class & signature probe (enables instant diagnosis of new Android/OEM updates)
            JSONObject probeObj = new JSONObject();
            ClassLoader cl = ctx.getClassLoader();
            for (String clsName : PROBE_CLASSES) {
                JSONObject cInfo = new JSONObject();
                Class<?> cls = tryLoad(cl, clsName);
                cInfo.put("present", cls != null);
                if (cls != null) {
                    Set<String> methods = new TreeSet<>();
                    try {
                        for (Method m : cls.getDeclaredMethods()) {
                            String name = m.getName();
                            if ("android.view.WindowManager".equals(clsName)
                                    && !name.toLowerCase(Locale.ROOT).contains("screen")
                                    && !name.toLowerCase(Locale.ROOT).contains("secure")) {
                                continue;
                            }
                            if ("com.oplus.media.OplusAudioManager".equals(clsName)
                                    && !name.toLowerCase(Locale.ROOT).contains("safe")
                                    && !name.toLowerCase(Locale.ROOT).contains("volume")
                                    && !name.toLowerCase(Locale.ROOT).contains("csd")) {
                                continue;
                            }
                            methods.add(name + "(" + m.getParameterCount() + ")");
                        }
                    } catch (Throwable ignored) {}
                    cInfo.put("methods", new JSONArray(methods));

                    if (clsName.contains("CaptureArgs") || clsName.contains("ScreenshotHardwareBuffer")) {
                        Set<String> fields = new TreeSet<>();
                        try {
                            for (Field f : cls.getDeclaredFields()) {
                                fields.add(f.getName() + ":" + f.getType().getSimpleName());
                            }
                        } catch (Throwable ignored) {}
                        cInfo.put("fields", new JSONArray(fields));
                    }
                }
                probeObj.put(clsName, cInfo);
            }
            root.put("rom_class_probe", probeObj);

            // OEM packages detected
            JSONObject oemObj = new JSONObject();
            PackageManager pm = ctx.getPackageManager();
            for (String pkg : OEM_PACKAGES) {
                JSONObject pObj = new JSONObject();
                try {
                    PackageInfo pi = pm.getPackageInfo(pkg, 0);
                    pObj.put("installed", true);
                    pObj.put("version_name", pi.versionName);
                    pObj.put("version_code", pi.getLongVersionCode());
                } catch (Throwable t) {
                    pObj.put("installed", false);
                }
                oemObj.put(pkg, pObj);
            }
            root.put("oem_packages", oemObj);

            // Recent module/process logcat lines
            root.put("recent_logcat", collectRecentLogcat());

            return root.toString(2);
        } catch (Throwable t) {
            return "{\"error\":\"" + String.valueOf(t.getMessage()).replace("\"", "'") + "\"}";
        }
    }

    public static ExportResult exportToDownloads(Context ctx, String prefix, String jsonContent) {
        String ts = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        String fileName = prefix + "-" + ts + ".json";
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            cv.put(MediaStore.Downloads.MIME_TYPE, "application/json");
            cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

            Uri uri = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) {
                return new ExportResult(null, fileName, jsonContent, "MediaStore returned null URI");
            }
            try (OutputStream os = ctx.getContentResolver().openOutputStream(uri)) {
                if (os == null) {
                    return new ExportResult(null, fileName, jsonContent, "Cannot open output stream");
                }
                os.write(jsonContent.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
            return new ExportResult(uri, fileName, jsonContent, null);
        } catch (Throwable t) {
            return new ExportResult(null, fileName, jsonContent, t.getMessage());
        }
    }

    public static void shareExportedJson(Context ctx, ExportResult res) {
        if (res == null || res.uri == null) return;
        try {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/json");
            share.putExtra(Intent.EXTRA_STREAM, res.uri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Disable FlagSecure Pro Diagnostics (" + res.fileName + ")");
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent.createChooser(share, "Share JSON Diagnostic Report"));
        } catch (Throwable ignored) {}
    }

    private static JSONArray collectRecentLogcat() {
        JSONArray arr = new JSONArray();
        Process proc = null;
        try {
            proc = new ProcessBuilder("logcat", "-d", "-t", "50", "-s", Prefs.LOG_TAG + ":*", "FlagSecureTestA17:*", "AndroidRuntime:E")
                    .redirectErrorStream(true)
                    .start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                int count = 0;
                while ((line = br.readLine()) != null && count < 60) {
                    if (!line.startsWith("--------- beginning of")) {
                        arr.put(line);
                        count++;
                    }
                }
            }
            proc.destroy();
        } catch (Throwable ignored) {
            if (proc != null) proc.destroy();
        }
        return arr;
    }

    private static Class<?> tryLoad(ClassLoader cl, String name) {
        try {
            return Class.forName(name, false, cl);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String getSystemProperty(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method get = sp.getMethod("get", String.class, String.class);
            Object v = get.invoke(null, key, "");
            return v instanceof String ? (String) v : "";
        } catch (Throwable ignored) {
            return "";
        }
    }
}
