package cloud.aiths.disableflagsecurepro.xposed;

import cloud.aiths.disableflagsecurepro.Prefs;

import java.lang.reflect.Executable;
import java.lang.reflect.Member;
import java.lang.reflect.Method;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class LegacyXposedEntry implements IXposedHookLoadPackage {

    private volatile XSharedPreferences xPrefs;
    private volatile long lastReloadMs = 0L;

    private final HookBridge bridge = new HookBridge() {
        @Override
        public void hook(Member member, MethodInterceptor interceptor) {
            XposedBridge.hookMethod(member, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    final boolean[] proceeded = {false};
                    CallContext ctx = new CallContext() {
                        @Override
                        public Member getMember() {
                            return param.method;
                        }

                        @Override
                        public Object getThisObject() {
                            return param.thisObject;
                        }

                        @Override
                        public Object[] getArgs() {
                            return param.args == null ? new Object[0] : param.args.clone();
                        }

                        @Override
                        public Object proceed() throws Throwable {
                            proceeded[0] = true;
                            return null;
                        }

                        @Override
                        public Object proceed(Object[] newArgs) throws Throwable {
                            proceeded[0] = true;
                            if (newArgs != null && param.args != null) {
                                System.arraycopy(newArgs, 0, param.args, 0, Math.min(newArgs.length, param.args.length));
                            }
                            return null;
                        }
                    };
                    Object res = interceptor.onCall(ctx);
                    if (!proceeded[0]) {
                        param.setResult(res);
                    }
                }
            });
        }

        @Override
        public void hookAfter(Member member, AfterInterceptor interceptor) {
            XposedBridge.hookMethod(member, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    if (param.hasThrowable()) return;
                    Object updated = interceptor.onAfter(param.thisObject, param.args, param.getResult());
                    if (updated != param.getResult()) {
                        param.setResult(updated);
                    }
                }
            });
        }

        @Override
        public void deoptimize(Executable executable) {
            try {
                Method m = XposedBridge.class.getDeclaredMethod("deoptimizeMethod", Member.class);
                m.setAccessible(true);
                m.invoke(null, executable);
            } catch (Throwable ignored) {
            }
        }

        @Override
        public boolean isEnabled(String prefKey, boolean defaultValue) {
            try {
                if (xPrefs == null) {
                    xPrefs = new XSharedPreferences(Prefs.MODULE_PKG, Prefs.PREFS_NAME);
                    xPrefs.makeWorldReadable();
                }
                long now = System.currentTimeMillis();
                if (now - lastReloadMs > 3000L) {
                    lastReloadMs = now;
                    xPrefs.reload();
                }
                return xPrefs.getBoolean(prefKey, defaultValue);
            } catch (Throwable t) {
                return defaultValue;
            }
        }

        @Override
        public void logInfo(String message) {
            XposedBridge.log("[" + Prefs.LOG_TAG + "] " + message);
        }

        @Override
        public void logError(String message, Throwable t) {
            XposedBridge.log("[" + Prefs.LOG_TAG + "] ERROR: " + message);
            if (t != null) XposedBridge.log(t);
        }
    };

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("android".equals(lpparam.packageName)) {
            bridge.logInfo("Loaded via Legacy Xposed API in system_server");
            HookEngine.installSystemServerHooks(bridge, lpparam.classLoader);
            return;
        }
        if (!lpparam.isFirstApplication) return;
        HookEngine.installPackageHooks(bridge, lpparam.packageName, lpparam.classLoader);
    }
}
