package cloud.aiths.disableflagsecurepro.xposed;

import android.content.SharedPreferences;
import android.util.Log;

import cloud.aiths.disableflagsecurepro.Prefs;

import java.lang.reflect.Executable;
import java.lang.reflect.Member;
import java.util.List;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

public final class ModernXposedEntry extends XposedModule {

    private volatile SharedPreferences remotePrefs;
    private volatile boolean remotePrefsAttempted = false;

    private final HookBridge bridge = new HookBridge() {
        @Override
        public void hook(Member member, MethodInterceptor interceptor) {
            if (!(member instanceof Executable)) {
                logError("Member is not Executable: " + member, null);
                return;
            }
            ModernXposedEntry.this.hook((Executable) member).intercept(new XposedInterface.Hooker() {
                @Override
                public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    CallContext ctx = new CallContext() {
                        @Override
                        public Member getMember() {
                            return chain.getExecutable();
                        }

                        @Override
                        public Object getThisObject() {
                            return chain.getThisObject();
                        }

                        @Override
                        public Object[] getArgs() {
                            List<Object> list = chain.getArgs();
                            return list == null ? new Object[0] : list.toArray();
                        }

                        @Override
                        public Object proceed() throws Throwable {
                            return chain.proceed();
                        }

                        @Override
                        public Object proceed(Object[] newArgs) throws Throwable {
                            return chain.proceed(newArgs);
                        }
                    };
                    return interceptor.onCall(ctx);
                }
            });
        }

        @Override
        public void hookAfter(Member member, AfterInterceptor interceptor) {
            if (!(member instanceof Executable)) return;
            ModernXposedEntry.this.hook((Executable) member).intercept(new XposedInterface.Hooker() {
                @Override
                public Object intercept(XposedInterface.Chain chain) throws Throwable {
                    Object res = chain.proceed();
                    List<Object> list = chain.getArgs();
                    Object[] args = list == null ? new Object[0] : list.toArray();
                    return interceptor.onAfter(chain.getThisObject(), args, res);
                }
            });
        }

        @Override
        public void deoptimize(Executable executable) {
            try {
                ModernXposedEntry.this.deoptimize(executable);
            } catch (Throwable ignored) {
            }
        }

        @Override
        public boolean isEnabled(String prefKey, boolean defaultValue) {
            SharedPreferences prefs = getOrInitRemotePrefs();
            if (prefs == null) {
                return defaultValue;
            }
            try {
                return prefs.getBoolean(prefKey, defaultValue);
            } catch (Throwable t) {
                return defaultValue;
            }
        }

        @Override
        public void logInfo(String message) {
            ModernXposedEntry.this.log(Log.INFO, Prefs.LOG_TAG, message);
        }

        @Override
        public void logError(String message, Throwable t) {
            if (t != null) {
                ModernXposedEntry.this.log(Log.ERROR, Prefs.LOG_TAG, message, t);
            } else {
                ModernXposedEntry.this.log(Log.ERROR, Prefs.LOG_TAG, message);
            }
        }
    };

    private SharedPreferences getOrInitRemotePrefs() {
        if (remotePrefs != null) return remotePrefs;
        if (remotePrefsAttempted) return null;
        remotePrefsAttempted = true;
        try {
            remotePrefs = getRemotePreferences(Prefs.PREFS_NAME);
        } catch (Throwable t) {
            log(Log.WARN, Prefs.LOG_TAG, "RemotePreferences unavailable (defaulting enabled): " + t.getMessage());
        }
        return remotePrefs;
    }

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        log(Log.INFO, Prefs.LOG_TAG, "Loaded via libxposed API " + getApiVersion()
                + " (" + getFrameworkName() + " " + getFrameworkVersion() + ")"
                + " proc=" + param.getProcessName() + " sys=" + param.isSystemServer());
        getOrInitRemotePrefs();
    }

    @Override
    public void onSystemServerStarting(SystemServerStartingParam param) {
        HookEngine.installSystemServerHooks(bridge, param.getClassLoader());
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!param.isFirstPackage()) return;
        HookEngine.installPackageHooks(bridge, param.getPackageName(), param.getClassLoader());
    }
}
