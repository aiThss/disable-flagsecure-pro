package cloud.aiths.disableflagsecurepro.xposed;

import java.lang.reflect.Executable;
import java.lang.reflect.Member;

public interface HookBridge {
    interface CallContext {
        Member getMember();
        Object getThisObject();
        Object[] getArgs();
        Object proceed() throws Throwable;
        Object proceed(Object[] newArgs) throws Throwable;
    }

    interface MethodInterceptor {
        Object onCall(CallContext ctx) throws Throwable;
    }

    interface AfterInterceptor {
        Object onAfter(Object thisObject, Object[] args, Object result) throws Throwable;
    }

    void hook(Member member, MethodInterceptor interceptor);

    void hookAfter(Member member, AfterInterceptor interceptor);

    void deoptimize(Executable executable);

    boolean isEnabled(String prefKey, boolean defaultValue);

    void logInfo(String message);

    void logError(String message, Throwable t);
}
