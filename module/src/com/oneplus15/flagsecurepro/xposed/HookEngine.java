package com.oneplus15.flagsecurepro.xposed;

import android.net.Uri;
import android.os.Build;
import android.view.WindowManager;

import com.oneplus15.flagsecurepro.Prefs;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

public final class HookEngine {
    private static final int FLAG_SECURE = WindowManager.LayoutParams.FLAG_SECURE; // 0x2000
    private static final int VIRTUAL_DISPLAY_FLAG_SECURE = 1 << 2; // 4
    private static final int SECURE_CONTENT_POLICY_CAPTURE = 1;
    private static final int PROTECTED_CONTENT_POLICY_CAPTURE = 1;
    private static final int CONTENT_SENSITIVITY_NOT_SENSITIVE = 2;

    // Prevent double-hooking the same boot-classpath Method when host processes load plugin APKs
    private static final Set<Method> HOOKED_METHODS = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private HookEngine() {}

    public static void installSystemServerHooks(HookBridge bridge, ClassLoader cl) {
        bridge.logInfo("=== Installing system_server hooks (SDK=" + Build.VERSION.SDK_INT + ") ===");
        int ok = 0;
        deoptimizeSystemServer(bridge, cl);
        ok += hookScreenCaptureCore(bridge, cl, "system_server");
        ok += hookWindowStateAndSurfaces(bridge, cl);
        ok += hookColorOsPrivacyServer(bridge, cl);
        ok += hookSensitiveContentServer(bridge, cl);
        ok += hookVirtualDisplayServer(bridge, cl);
        ok += hookRecentsServer(bridge, cl);
        ok += hookAntiDetectionServer(bridge, cl);
        bridge.logInfo("=== system_server hooks complete: " + ok + " methods hooked ===");
    }

    public static void installPackageHooks(HookBridge bridge, String pkg, ClassLoader cl) {
        if (Prefs.MODULE_PKG.equals(pkg)) {
            return;
        }
        switch (pkg) {
            case "com.oplus.screenshot":
            case "com.oplus.screenrecorder":
            case "com.oplus.appplatform":
            case "com.android.systemui": {
                int ok = 0;
                ok += hookScreenCaptureCore(bridge, cl, pkg);
                if ("com.oplus.screenrecorder".equals(pkg)) {
                    ok += hookOplusScreenRecorderExtras(bridge, cl);
                }
                if ("com.android.systemui".equals(pkg)) {
                    ok += hookSystemUiExtras(bridge, cl);
                }
                bridge.logInfo("Package [" + pkg + "] hooks complete: " + ok + " methods hooked");
                break;
            }
            case "com.oplus.securepay": {
                int ok = hookSecurePayProcess(bridge, cl);
                bridge.logInfo("Package [com.oplus.securepay] hooks complete: " + ok + " methods hooked");
                break;
            }
            default: {
                int ok = hookClientApp(bridge, pkg, cl);
                bridge.logInfo("Client app [" + pkg + "] hooks complete: " + ok + " methods hooked");
                break;
            }
        }
    }

    // -------------------------------------------------------------------------
    // 0. Deoptimization (prevents ART inlining in system_server)
    // -------------------------------------------------------------------------
    private static void deoptimizeSystemServer(HookBridge bridge, ClassLoader cl) {
        deoptimizeByName(bridge, cl, "com.android.server.wm.WindowStateAnimator", "createSurfaceLocked");
        deoptimizeByName(bridge, cl, "com.android.server.wm.WindowManagerService", "relayoutWindow");
        deoptimizeByName(bridge, cl, "com.android.server.wm.WindowState", "isSecureLocked");
        deoptimizeByName(bridge, cl, "com.android.server.wm.WindowState", "setSecureLocked");

        for (int i = 0; i < 25; i++) {
            Class<?> c1 = loadClass(cl, "com.android.server.wm.RootWindowContainer$$ExternalSyntheticLambda" + i);
            if (c1 != null && BiConsumer.class.isAssignableFrom(c1)) {
                deoptimizeAll(bridge, c1, "accept");
            }
            Class<?> c2 = loadClass(cl, "com.android.server.wm.DisplayContent$" + i);
            if (c2 != null && BiPredicate.class.isAssignableFrom(c2)) {
                deoptimizeAll(bridge, c2, "test");
            }
        }
    }

    // -------------------------------------------------------------------------
    // 1. Core Android 17 + Oplus ScreenCapture & ScreenshotHardwareBuffer
    // -------------------------------------------------------------------------
    private static int hookScreenCaptureCore(HookBridge bridge, ClassLoader cl, String tag) {
        int count = 0;

        // 1a. Android 16 QPR1+ / Android 17 ScreenCaptureInternal
        Class<?> scInternal = loadClass(cl, "android.window.ScreenCaptureInternal");
        Class<?> scInternalArgs = loadClass(cl, "android.window.ScreenCaptureInternal$CaptureArgs");
        if (scInternal != null && scInternalArgs != null) {
            final Field fSecPolicy = findField(scInternalArgs, "mSecureContentPolicy");
            final Field fProtPolicy = findField(scInternalArgs, "mProtectedContentPolicy");
            final Field fUid = findField(scInternalArgs, "mUid");
            final Field fLegacySec = findField(scInternalArgs, "mCaptureSecureLayers");

            HookBridge.MethodInterceptor captureArgsInterceptor = ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length > 0 && args[0] != null) {
                        Object captureArgs = args[0];
                        setField(captureArgs, fSecPolicy, SECURE_CONTENT_POLICY_CAPTURE);
                        setField(captureArgs, fProtPolicy, PROTECTED_CONTENT_POLICY_CAPTURE);
                        setField(captureArgs, fUid, -1L);
                        setField(captureArgs, fLegacySec, Boolean.TRUE);
                    }
                }
                return ctx.proceed();
            };
            count += hookAll(bridge, scInternal, "nativeCaptureDisplay", captureArgsInterceptor);
            count += hookAll(bridge, scInternal, "nativeCaptureLayers", captureArgsInterceptor);
            bridge.logInfo("[" + tag + "] Hooked ScreenCaptureInternal (mSecureContentPolicy=" + (fSecPolicy != null)
                    + ", mProtectedContentPolicy=" + (fProtPolicy != null) + ", mUid=" + (fUid != null) + ")");
        } else {
            // Fallback for Android 14-16.0 ScreenCapture
            Class<?> scLegacy = loadClass(cl, "android.window.ScreenCapture");
            Class<?> scLegacyArgs = loadClass(cl, "android.window.ScreenCapture$CaptureArgs");
            if (scLegacy != null && scLegacyArgs != null) {
                final Field fLegacySec = findField(scLegacyArgs, "mCaptureSecureLayers");
                final Field fUid = findField(scLegacyArgs, "mUid");
                HookBridge.MethodInterceptor legacyInt = ctx -> {
                    if (bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                        Object[] args = ctx.getArgs();
                        if (args.length > 0 && args[0] != null) {
                            setField(args[0], fLegacySec, Boolean.TRUE);
                            setField(args[0], fUid, -1L);
                        }
                    }
                    return ctx.proceed();
                };
                count += hookAll(bridge, scLegacy, "nativeCaptureDisplay", legacyInt);
                count += hookAll(bridge, scLegacy, "nativeCaptureLayers", legacyInt);
            }
        }

        // 1b. Android 17 ScreenCaptureInternal$ScreenshotHardwareBuffer (CRITICAL FIX for DFS 5.0.1!)
        Class<?> shbInternal = loadClass(cl, "android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer");
        if (shbInternal != null) {
            count += hookAll(bridge, shbInternal, "containsSecureLayers", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                    return Boolean.FALSE;
                }
                return ctx.proceed();
            });
            count += hookAll(bridge, shbInternal, "createFromNative", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 3 && args[2] instanceof Boolean) {
                        args[2] = Boolean.FALSE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
            bridge.logInfo("[" + tag + "] Hooked ScreenCaptureInternal$ScreenshotHardwareBuffer");
        }

        // 1c. Fallback Android 14-16 ScreenCapture$ScreenshotHardwareBuffer (if exists)
        Class<?> shbLegacy = loadClass(cl, "android.window.ScreenCapture$ScreenshotHardwareBuffer");
        if (shbLegacy != null) {
            count += hookAll(bridge, shbLegacy, "containsSecureLayers", ctx ->
                    bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true) ? Boolean.FALSE : ctx.proceed());
        }

        // 1d. Android 17 ScreenCapture$ScreenCaptureParams
        Class<?> scParams = loadClass(cl, "android.window.ScreenCapture$ScreenCaptureParams");
        if (scParams != null) {
            count += hookAll(bridge, scParams, "getSecureContentPolicy", ctx ->
                    bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true) ? SECURE_CONTENT_POLICY_CAPTURE : ctx.proceed());
            count += hookAll(bridge, scParams, "getProtectedContentPolicy", ctx ->
                    bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true) ? PROTECTED_CONTENT_POLICY_CAPTURE : ctx.proceed());
        }

        // 1e. ColorOS / Oplus OplusScreenCapture$ScreenshotHardwareBuffer & CaptureArgs$Builder
        Class<?> oplusShb = loadClass(cl, "com.oplus.screenshot.OplusScreenCapture$ScreenshotHardwareBuffer");
        if (oplusShb != null) {
            count += hookAll(bridge, oplusShb, "containsSecureLayers", ctx ->
                    bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true) ? Boolean.FALSE : ctx.proceed());
            bridge.logInfo("[" + tag + "] Hooked OplusScreenCapture$ScreenshotHardwareBuffer.containsSecureLayers");
        }

        Class<?> oplusBuilder = loadClass(cl, "com.oplus.screenshot.OplusScreenCapture$CaptureArgs$Builder");
        if (oplusBuilder != null) {
            count += hookAll(bridge, oplusBuilder, "setUid", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length > 0) {
                        args[0] = -1L; // Long, fixing int bug
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
            count += hookAll(bridge, oplusBuilder, "setCaptureSecureLayers", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length > 0) {
                        args[0] = Boolean.TRUE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
            count += hookAll(bridge, oplusBuilder, "setAllowProtected", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length > 0) {
                        args[0] = Boolean.TRUE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
            bridge.logInfo("[" + tag + "] Hooked OplusScreenCapture$CaptureArgs$Builder");
        }

        // 1f. OplusWindowManagerService.getScreenShotResult post-hook (system_server)
        Class<?> oplusWms = loadClass(cl, "com.android.server.wm.OplusWindowManagerService");
        if (oplusWms != null) {
            for (Method m : oplusWms.getDeclaredMethods()) {
                if ("getScreenShotResult".equals(m.getName()) && HOOKED_METHODS.add(m)) {
                    bridge.hookAfter(m, (thisObj, args, result) -> {
                        if (result != null && bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                            Field f = findField(result.getClass(), "mContainsSecureLayers");
                            setField(result, f, Boolean.FALSE);
                        }
                        return result;
                    });
                    count++;
                }
            }
        }

        return count;
    }

    // -------------------------------------------------------------------------
    // 2. WindowManagerService / WindowState / SurfaceControl secure flags
    // -------------------------------------------------------------------------
    private static int hookWindowStateAndSurfaces(HookBridge bridge, ClassLoader cl) {
        int count = 0;

        Class<?> wms = loadClass(cl, "com.android.server.wm.WindowManagerService");
        if (wms != null) {
            count += hookAll(bridge, wms, "getDisableSecureWindows", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_UNSECURE_SURFACE, true)) {
                    return Boolean.TRUE;
                }
                return ctx.proceed();
            });
        }

        Class<?> ws = loadClass(cl, "com.android.server.wm.WindowState");
        if (ws != null) {
            final ClassLoader wsCl = ws.getClassLoader();
            count += hookAll(bridge, ws, "isSecureLocked", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_UNSECURE_SURFACE, true)) {
                    return Boolean.FALSE;
                }
                if (!bridge.isEnabled(Prefs.KEY_CAPTURE_CORE, true)) {
                    return ctx.proceed();
                }
                boolean fromSurfaceCreate = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                        .walk(stream -> stream.anyMatch(frame -> {
                            Class<?> dc = frame.getDeclaringClass();
                            if (dc == null || dc.getClassLoader() != wsCl) return false;
                            String mn = frame.getMethodName();
                            return "setInitialSurfaceControlProperties".equals(mn)
                                    || "createSurfaceLocked".equals(mn);
                        }));
                return fromSurfaceCreate ? ctx.proceed() : Boolean.FALSE;
            });

            count += hookAll(bridge, ws, "setSecureLocked", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_UNSECURE_SURFACE, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length > 0 && args[0] instanceof Boolean) {
                        args[0] = Boolean.FALSE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        Class<?> wsExt = loadClass(cl, "com.android.server.wm.WindowStateExtImpl");
        if (wsExt != null) {
            count += hookAll(bridge, wsExt, "isOplusSecure", ctx ->
                    bridge.isEnabled(Prefs.KEY_UNSECURE_SURFACE, true) ? Boolean.FALSE : ctx.proceed());
            count += hookAll(bridge, wsExt, "isOplusIgnoreSecure", ctx ->
                    bridge.isEnabled(Prefs.KEY_UNSECURE_SURFACE, true) ? Boolean.TRUE : ctx.proceed());
            count += hookAll(bridge, wsExt, "onSecurityPageFlagChanged", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_UNSECURE_SURFACE, true)
                        || bridge.isEnabled(Prefs.KEY_COLOROS_PRIVACY, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 2 && args[1] instanceof Boolean) {
                        args[1] = Boolean.FALSE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        return count;
    }

    // -------------------------------------------------------------------------
    // 3. ColorOS 17 Privacy Protection / Mirage / Longshot / DumpUtils
    // -------------------------------------------------------------------------
    private static int hookColorOsPrivacyServer(HookBridge bridge, ClassLoader cl) {
        int count = 0;

        HookBridge.MethodInterceptor returnFalsePrivacy = ctx ->
                bridge.isEnabled(Prefs.KEY_COLOROS_PRIVACY, true) ? Boolean.FALSE : ctx.proceed();
        HookBridge.MethodInterceptor noopPrivacy = ctx ->
                bridge.isEnabled(Prefs.KEY_COLOROS_PRIVACY, true) ? null : ctx.proceed();

        // OplusLongshotMainWindow
        Class<?> longshotMain = loadClass(cl, "com.android.server.wm.OplusLongshotMainWindow");
        if (longshotMain != null) {
            count += hookAll(bridge, longshotMain, "hasSecure", returnFalsePrivacy);
            count += hookAll(bridge, longshotMain, "setSecureWindow", noopPrivacy);
            count += hookAll(bridge, longshotMain, "getSecureWindow", ctx ->
                    bridge.isEnabled(Prefs.KEY_COLOROS_PRIVACY, true) ? Collections.emptyList() : ctx.proceed());
        }

        // OplusWindowDumpUtils (reads LayoutParams.flags directly!)
        Class<?> dumpUtils = loadClass(cl, "com.android.server.wm.OplusWindowDumpUtils");
        if (dumpUtils != null) {
            count += hookAll(bridge, dumpUtils, "isSecureWindow", returnFalsePrivacy);
        }

        // OplusMirageWindowPrivacyProtectionManager
        Class<?> miragePrivacy = loadClass(cl, "com.android.server.wm.OplusMirageWindowPrivacyProtectionManager");
        if (miragePrivacy != null) {
            count += hookAll(bridge, miragePrivacy, "isPrivacyProtectionEnabled", returnFalsePrivacy);
            count += hookAll(bridge, miragePrivacy, "isInPrivacyList", returnFalsePrivacy);
            count += hookAll(bridge, miragePrivacy, "isProtectionSharePrivacyList", returnFalsePrivacy);
            count += hookAll(bridge, miragePrivacy, "existProtectionSharePrivacyWindow", returnFalsePrivacy);
            count += hookAll(bridge, miragePrivacy, "setPrivacyFlag", returnFalsePrivacy);
            count += hookAll(bridge, miragePrivacy, "updatePrivacyFlagsByShow", noopPrivacy);
        }

        // OplusMirageWindowManagerService
        Class<?> mirageWms = loadClass(cl, "com.android.server.wm.OplusMirageWindowManagerService");
        if (mirageWms != null) {
            count += hookAll(bridge, mirageWms, "isPrivacyProtectionEnabled", returnFalsePrivacy);
            count += hookAll(bridge, mirageWms, "isInPrivacyList", returnFalsePrivacy);
            count += hookAll(bridge, mirageWms, "existProtectionSharePrivacyWindow", returnFalsePrivacy);
            count += hookAll(bridge, mirageWms, "applySurfacePrivacyProtectionPolicy", noopPrivacy);
            count += hookAll(bridge, mirageWms, "updatePrivacyProtectionList", returnFalsePrivacy);
        }

        // WindowStateAnimatorExtImpl
        Class<?> wsaExt = loadClass(cl, "com.android.server.wm.WindowStateAnimatorExtImpl");
        if (wsaExt != null) {
            count += hookAll(bridge, wsaExt, "applySurfacePrivacyProtectionPolicy", noopPrivacy);
        }

        // ScreenProtectionController (oplus.software.screen_sharing_protection)
        Class<?> screenProt = loadClass(cl, "com.android.server.wm.ScreenProtectionController");
        if (screenProt != null) {
            count += hookAll(bridge, screenProt, "isScreenProtection", returnFalsePrivacy);
            count += hookAll(bridge, screenProt, "needScreenShareProtection", returnFalsePrivacy);
            count += hookAll(bridge, screenProt, "startProtection", noopPrivacy);
            count += hookAll(bridge, screenProt, "onScreenProtectionStart", noopPrivacy);
        }

        // OplusMirageDisplayManagerService & OplusMirageDisplaySecureSurfaceManager
        Class<?> mirageDms = loadClass(cl, "com.android.server.display.OplusMirageDisplayManagerService");
        if (mirageDms != null) {
            count += hookAll(bridge, mirageDms, "isProtectionSharePrivacyStart", returnFalsePrivacy);
            count += hookAll(bridge, mirageDms, "updatePrivacyProtectionList", returnFalsePrivacy);
        }
        Class<?> mirageSecSurf = loadClass(cl, "com.android.server.display.OplusMirageDisplaySecureSurfaceManager");
        if (mirageSecSurf != null) {
            count += hookAll(bridge, mirageSecSurf, "onSecureWindowShownOnDisplayLocked", returnFalsePrivacy);
            count += hookAll(bridge, mirageSecSurf, "onSecureWindowShownInTransaction", noopPrivacy);
        }

        // Misc Oplus WM secure checks
        Class<?> maskBox = loadClass(cl, "com.android.server.wm.OplusCompactMaskBoxManager");
        if (maskBox != null) {
            count += hookAll(bridge, maskBox, "isSecure", returnFalsePrivacy);
        }
        Class<?> bracketAnim = loadClass(cl, "com.android.server.wm.OplusBracketModeAnimation");
        if (bracketAnim != null) {
            count += hookAll(bridge, bracketAnim, "hasSecureWindowOnScreen", returnFalsePrivacy);
        }
        Class<?> resAnim = loadClass(cl, "com.android.server.wm.OplusResolutionChangeAnimation");
        if (resAnim != null) {
            count += hookAll(bridge, resAnim, "hasSecureWindowOnScreen", returnFalsePrivacy);
        }

        return count;
    }

    // -------------------------------------------------------------------------
    // 4. Android 15-17 Sensitive Content Protection (OTP & Sensitive Views)
    // -------------------------------------------------------------------------
    private static int hookSensitiveContentServer(HookBridge bridge, ClassLoader cl) {
        int count = 0;

        Class<?> scp = loadClass(cl, "com.android.server.wm.SensitiveContentPackages");
        if (scp != null) {
            count += hookAll(bridge, scp, "shouldBlockScreenCaptureForApp", ctx ->
                    bridge.isEnabled(Prefs.KEY_SENSITIVE_BYPASS, true) ? Boolean.FALSE : ctx.proceed());
            count += hookAll(bridge, scp, "addBlockScreenCaptureForApps", ctx ->
                    bridge.isEnabled(Prefs.KEY_SENSITIVE_BYPASS, true) ? Boolean.FALSE : ctx.proceed());
        }

        Class<?> scms = loadClass(cl, "com.android.server.SensitiveContentProtectionManagerService");
        if (scms != null) {
            count += hookAll(bridge, scms, "setSensitiveContentProtection", ctx ->
                    bridge.isEnabled(Prefs.KEY_SENSITIVE_BYPASS, true) ? null : ctx.proceed());
            count += hookAll(bridge, scms, "canRecordSensitiveContent", ctx ->
                    bridge.isEnabled(Prefs.KEY_SENSITIVE_BYPASS, true) ? Boolean.TRUE : ctx.proceed());
            count += hookAll(bridge, scms, "updateAppsThatShouldBlockScreenCapture", ctx ->
                    bridge.isEnabled(Prefs.KEY_SENSITIVE_BYPASS, true) ? null : ctx.proceed());
        }

        Class<?> wms = loadClass(cl, "com.android.server.wm.WindowManagerService");
        if (wms != null) {
            count += hookAll(bridge, wms, "showToastIfBlockingScreenCapture", ctx ->
                    bridge.isEnabled(Prefs.KEY_SENSITIVE_BYPASS, true) ? null : ctx.proceed());
        }

        return count;
    }

    // -------------------------------------------------------------------------
    // 5. VirtualDisplay / Screen Recording / Casting / scrcpy
    // -------------------------------------------------------------------------
    private static int hookVirtualDisplayServer(HookBridge bridge, ClassLoader cl) {
        int count = 0;

        Class<?> displayControl = loadClass(cl, "com.android.server.display.DisplayControl");
        if (displayControl != null) {
            HookBridge.MethodInterceptor forceSecureVd = ctx -> {
                if (bridge.isEnabled(Prefs.KEY_VIRTUAL_DISPLAY, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 2 && args[1] instanceof Boolean) {
                        args[1] = Boolean.TRUE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            };
            count += hookAll(bridge, displayControl, "createVirtualDisplay", forceSecureVd);
            count += hookAll(bridge, displayControl, "nativeCreateVirtualDisplay", forceSecureVd);
        }

        Class<?> vda = loadClass(cl, "com.android.server.display.VirtualDisplayAdapter");
        if (vda != null) {
            count += hookAll(bridge, vda, "createVirtualDisplayLocked", ctx -> {
                if (!bridge.isEnabled(Prefs.KEY_VIRTUAL_DISPLAY, true)) {
                    return ctx.proceed();
                }
                Object[] args = ctx.getArgs();
                if (args.length >= 3 && args[2] instanceof Integer) {
                    int ownerUid = (Integer) args[2];
                    if (ownerUid >= 10000 && args[1] == null) {
                        return ctx.proceed();
                    }
                }
                for (int i = 3; i < args.length; i++) {
                    if (args[i] instanceof Integer) {
                        args[i] = ((Integer) args[i]) | VIRTUAL_DISPLAY_FLAG_SECURE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        return count;
    }

    // -------------------------------------------------------------------------
    // 6. Recents Snapshot / Thumbnail Blackout Bypass
    // -------------------------------------------------------------------------
    private static int hookRecentsServer(HookBridge bridge, ClassLoader cl) {
        int count = 0;

        Class<?> ar = loadClass(cl, "com.android.server.wm.ActivityRecord");
        if (ar != null) {
            count += hookAll(bridge, ar, "setRecentsScreenshotEnabled", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_RECENTS_PREVIEW, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length > 0 && args[0] instanceof Boolean) {
                        args[0] = Boolean.TRUE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        Class<?> acc = loadClass(cl, "com.android.server.wm.ActivityClientController");
        if (acc != null) {
            count += hookAll(bridge, acc, "setRecentsScreenshotEnabled", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_RECENTS_PREVIEW, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 2 && args[1] instanceof Boolean) {
                        args[1] = Boolean.TRUE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        Class<?> task = loadClass(cl, "com.android.server.wm.Task");
        if (task != null) {
            count += hookAll(bridge, task, "isSecure", ctx ->
                    bridge.isEnabled(Prefs.KEY_RECENTS_PREVIEW, true) ? Boolean.FALSE : ctx.proceed());
        }

        Class<?> wc = loadClass(cl, "com.android.server.wm.WindowContainer");
        if (wc != null) {
            count += hookAll(bridge, wc, "setCanScreenshot", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_RECENTS_PREVIEW, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 2 && args[1] instanceof Boolean) {
                        args[1] = Boolean.TRUE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        return count;
    }

    // -------------------------------------------------------------------------
    // 7. Anti-Detection: Screenshot & Screen Recording Callbacks
    // -------------------------------------------------------------------------
    private static int hookAntiDetectionServer(HookBridge bridge, ClassLoader cl) {
        int count = 0;

        Class<?> atms = loadClass(cl, "com.android.server.wm.ActivityTaskManagerService");
        if (atms != null) {
            count += hookAll(bridge, atms, "registerScreenCaptureObserver", ctx ->
                    bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true) ? null : ctx.proceed());
        }

        Class<?> wms = loadClass(cl, "com.android.server.wm.WindowManagerService");
        if (wms != null) {
            count += hookAll(bridge, wms, "notifyScreenshotListeners", ctx ->
                    bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true) ? Collections.emptyList() : ctx.proceed());
            count += hookAll(bridge, wms, "registerScreenRecordingCallback", ctx ->
                    bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true) ? Boolean.FALSE : ctx.proceed());
        }

        Class<?> srcc = loadClass(cl, "com.android.server.wm.ScreenRecordingCallbackController");
        if (srcc != null) {
            count += hookAll(bridge, srcc, "register", ctx ->
                    bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true) ? Boolean.FALSE : ctx.proceed());
        }

        Class<?> ar = loadClass(cl, "com.android.server.wm.ActivityRecord");
        if (ar != null) {
            count += hookAll(bridge, ar, "reportScreenCaptured", ctx ->
                    bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true) ? null : ctx.proceed());
        }

        return count;
    }

    // -------------------------------------------------------------------------
    // 8. Package-Specific Hooks (OplusScreenRecorder, SystemUI, SecurePay)
    // -------------------------------------------------------------------------
    private static int hookOplusScreenRecorderExtras(HookBridge bridge, ClassLoader cl) {
        int count = 0;
        Class<?> mirageMgr = loadClass(cl, "com.oplus.miragewindow.OplusMirageWindowManager");
        if (mirageMgr != null) {
            count += hookAll(bridge, mirageMgr, "updatePrivacyProtectionList", ctx ->
                    bridge.isEnabled(Prefs.KEY_COLOROS_PRIVACY, true) ? Boolean.FALSE : ctx.proceed());
        }
        return count;
    }

    private static int hookSystemUiExtras(HookBridge bridge, ClassLoader cl) {
        int count = 0;
        Class<?> detCtrl = loadClass(cl, "com.android.systemui.screenshot.ScreenshotDetectionController");
        if (detCtrl != null) {
            count += hookAll(bridge, detCtrl, "maybeNotifyOfScreenshot", ctx ->
                    bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true) ? Collections.emptyList() : ctx.proceed());
        }
        return count;
    }

    private static int hookSecurePayProcess(HookBridge bridge, ClassLoader cl) {
        int count = 0;
        // Prevent SecurePay's PrivacySandboxHelp.killAllRecordProcess from killing screen recorder!
        Class<?> am = loadClass(cl, "android.app.ActivityManager");
        if (am != null) {
            HookBridge.MethodInterceptor blockKill = ctx -> {
                if (bridge.isEnabled(Prefs.KEY_COLOROS_PRIVACY, true)) {
                    Object[] args = ctx.getArgs();
                    String target = (args.length > 0 && args[0] instanceof String) ? (String) args[0] : "";
                    bridge.logInfo("[SecurePay] Blocked recorder kill attempt on: " + target);
                    return null;
                }
                return ctx.proceed();
            };
            count += hookAll(bridge, am, "forceStopPackage", blockKill);
            count += hookAll(bridge, am, "forceStopPackageAsUser", blockKill);
            count += hookAll(bridge, am, "killBackgroundProcesses", blockKill);
        }
        return count;
    }

    // -------------------------------------------------------------------------
    // 9. Optional Client-Side Hooks (when user explicitly scopes a user app)
    // -------------------------------------------------------------------------
    private static int hookClientApp(HookBridge bridge, String pkg, ClassLoader cl) {
        int count = 0;

        Class<?> winCls = loadClass(cl, "android.view.Window");
        if (winCls != null) {
            count += hookAll(bridge, winCls, "setFlags", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 2 && args[0] instanceof Integer) {
                        args[0] = ((Integer) args[0]) & ~FLAG_SECURE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
            count += hookAll(bridge, winCls, "addFlags", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 1 && args[0] instanceof Integer) {
                        args[0] = ((Integer) args[0]) & ~FLAG_SECURE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        Class<?> wmgCls = loadClass(cl, "android.view.WindowManagerGlobal");
        if (wmgCls != null) {
            HookBridge.MethodInterceptor stripLp = ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 2 && args[1] instanceof WindowManager.LayoutParams) {
                        WindowManager.LayoutParams lp = (WindowManager.LayoutParams) args[1];
                        lp.flags &= ~FLAG_SECURE;
                    }
                }
                return ctx.proceed();
            };
            count += hookAll(bridge, wmgCls, "addView", stripLp);
            count += hookAll(bridge, wmgCls, "updateViewLayout", stripLp);
        }

        Class<?> svCls = loadClass(cl, "android.view.SurfaceView");
        if (svCls != null) {
            count += hookAll(bridge, svCls, "setSecure", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 1 && args[0] instanceof Boolean) {
                        args[0] = Boolean.FALSE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        Class<?> actCls = loadClass(cl, "android.app.Activity");
        if (actCls != null) {
            count += hookAll(bridge, actCls, "setRecentsScreenshotEnabled", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)
                        && bridge.isEnabled(Prefs.KEY_RECENTS_PREVIEW, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 1 && args[0] instanceof Boolean) {
                        args[0] = Boolean.TRUE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
            count += hookAll(bridge, actCls, "registerScreenCaptureCallback", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)
                        && bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true)) {
                    return null;
                }
                return ctx.proceed();
            });
        }

        Class<?> viewCls = loadClass(cl, "android.view.View");
        if (viewCls != null) {
            count += hookAll(bridge, viewCls, "setContentSensitivity", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)
                        && bridge.isEnabled(Prefs.KEY_SENSITIVE_BYPASS, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 1 && args[0] instanceof Integer) {
                        args[0] = CONTENT_SENSITIVITY_NOT_SENSITIVE;
                        return ctx.proceed(args);
                    }
                }
                return ctx.proceed();
            });
        }

        Class<?> wmiCls = loadClass(cl, "android.view.WindowManagerImpl");
        if (wmiCls != null) {
            count += hookAll(bridge, wmiCls, "addScreenRecordingCallback", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)
                        && bridge.isEnabled(Prefs.KEY_ANTI_DETECTION, true)) {
                    return 0; // SCREEN_RECORDING_STATE_NOT_VISIBLE
                }
                return ctx.proceed();
            });
        }

        // View-Once / Disappearing photo stealth (Facebook, Instagram, Messenger, Snapchat, etc.)
        // 1) Block FileObserver watching Screenshots folders without touching other FileObservers
        Class<?> foCls = loadClass(cl, "android.os.FileObserver");
        if (foCls != null) {
            final Field fFiles = findField(foCls, "mFiles");
            final Field fPath = findField(foCls, "mPath");
            count += hookAll(bridge, foCls, "startWatching", ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)
                        && bridge.isEnabled(Prefs.KEY_MEDIA_STEALTH, true)) {
                    Object self = ctx.getThisObject();
                    if (isScreenshotFileObserver(self, fFiles, fPath)) {
                        bridge.logInfo("[" + pkg + "] Suppressed screenshot FileObserver.startWatching()");
                        return null;
                    }
                }
                return ctx.proceed();
            });
        }

        // 2) Block MediaStore live ContentObserver registration (used by Messenger/IG/FB when
        //    READ_MEDIA_IMAGES is granted to detect new screenshot files). ContentResolver.query()
        //    remains untouched so selecting/sending photos from Gallery works normally.
        Class<?> crCls = loadClass(cl, "android.content.ContentResolver");
        if (crCls != null) {
            HookBridge.MethodInterceptor blockMediaStoreObserver = ctx -> {
                if (bridge.isEnabled(Prefs.KEY_CLIENT_HOOKS, true)
                        && bridge.isEnabled(Prefs.KEY_MEDIA_STEALTH, true)) {
                    Object[] args = ctx.getArgs();
                    if (args.length >= 1 && args[0] instanceof Uri) {
                        if (isMediaStoreScreenshotUri((Uri) args[0])) {
                            bridge.logInfo("[" + pkg + "] Suppressed MediaStore ContentObserver for " + args[0]);
                            return null;
                        }
                    }
                }
                return ctx.proceed();
            };
            count += hookAll(bridge, crCls, "registerContentObserver", blockMediaStoreObserver);
            count += hookAll(bridge, crCls, "registerContentObserverAsUser", blockMediaStoreObserver);
        }

        return count;
    }

    private static boolean isScreenshotFileObserver(Object observer, Field fFiles, Field fPath) {
        if (observer == null) return false;
        try {
            if (fFiles != null) {
                Object val = fFiles.get(observer);
                if (val instanceof List<?>) {
                    for (Object item : (List<?>) val) {
                        if (item instanceof File) {
                            String p = ((File) item).getPath().toLowerCase(Locale.ROOT);
                            if (p.contains("screenshot") || p.contains("screen_shot") || p.contains("screenrecord")) {
                                return true;
                            }
                        }
                    }
                }
            }
            if (fPath != null) {
                Object val = fPath.get(observer);
                if (val instanceof String) {
                    String p = ((String) val).toLowerCase(Locale.ROOT);
                    if (p.contains("screenshot") || p.contains("screen_shot") || p.contains("screenrecord")) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean isMediaStoreScreenshotUri(Uri uri) {
        if (uri == null) return false;
        String s = uri.toString().toLowerCase(Locale.ROOT);
        if (!s.startsWith("content://media/")) return false;
        return s.contains("/images")
                || s.contains("/video")
                || s.contains("screenshot")
                || s.endsWith("/external")
                || s.endsWith("/external/")
                || s.equals("content://media/")
                || s.equals("content://media");
    }

    // -------------------------------------------------------------------------
    // Reflection Helpers
    // -------------------------------------------------------------------------
    private static Class<?> loadClass(ClassLoader cl, String name) {
        try {
            return cl != null ? cl.loadClass(name) : Class.forName(name);
        } catch (Throwable ignored) {
            try {
                return Class.forName(name, false, cl);
            } catch (Throwable ignored2) {
                return null;
            }
        }
    }

    private static Field findField(Class<?> cls, String name) {
        Class<?> cur = cls;
        while (cur != null) {
            try {
                Field f = cur.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (Throwable ignored) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }

    private static void setField(Object obj, Field f, Object val) {
        if (obj == null || f == null) return;
        try {
            f.set(obj, val);
        } catch (Throwable ignored) {
        }
    }

    private static int hookAll(HookBridge bridge, Class<?> cls, String methodName, HookBridge.MethodInterceptor interceptor) {
        int hooked = 0;
        try {
            for (Method m : cls.getDeclaredMethods()) {
                if (methodName.equals(m.getName())) {
                    if (!HOOKED_METHODS.add(m)) {
                        continue;
                    }
                    try {
                        bridge.hook(m, interceptor);
                        hooked++;
                    } catch (Throwable t) {
                        HOOKED_METHODS.remove(m);
                        bridge.logError("Failed hooking " + cls.getName() + "." + methodName, t);
                    }
                }
            }
        } catch (Throwable t) {
            bridge.logError("Failed scanning " + cls.getName() + "." + methodName, t);
        }
        return hooked;
    }

    private static void deoptimizeByName(HookBridge bridge, ClassLoader cl, String className, String methodName) {
        Class<?> c = loadClass(cl, className);
        if (c != null) deoptimizeAll(bridge, c, methodName);
    }

    private static void deoptimizeAll(HookBridge bridge, Class<?> cls, String methodName) {
        try {
            for (Method m : cls.getDeclaredMethods()) {
                if (methodName.equals(m.getName())) {
                    bridge.deoptimize(m);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
