package com.example.day39;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * 极简 AMS Hook 工具：拦截 startActivity，将插件 Intent 替换为 Stub Intent，
 * 以绕过 AndroidManifest 的 Activity 声明校验。
 */
public class AmsHooker {

    private static final String TARGET_INTENT = "target_intent";

    public static void hookStartActivity(String hostPackage, String stubClassName) throws Exception {
        Field singletonField;
        Object rawSingleton;
        if (Build.VERSION.SDK_INT >= 26) {
            singletonField = ActivityManager.class.getDeclaredField("IActivityManagerSingleton");
            singletonField.setAccessible(true);
            rawSingleton = singletonField.get(null);
        } else {
            Class<?> amn = Class.forName("android.app.ActivityManagerNative");
            singletonField = amn.getDeclaredField("gDefault");
            singletonField.setAccessible(true);
            rawSingleton = singletonField.get(null);
        }

        Field mInstanceField = rawSingleton.getClass().getDeclaredField("mInstance");
        mInstanceField.setAccessible(true);
        Object rawAM = mInstanceField.get(rawSingleton);

        Class<?> iActivityManager = Class.forName("android.app.IActivityManager");
        Object proxy = Proxy.newProxyInstance(
                iActivityManager.getClassLoader(),
                new Class<?>[]{iActivityManager},
                new StartActivityHandler(rawAM, hostPackage, stubClassName)
        );
        mInstanceField.set(rawSingleton, proxy);
    }

    private static class StartActivityHandler implements InvocationHandler {
        private final Object rawAM;
        private final String hostPackage;
        private final String stubClassName;

        StartActivityHandler(Object rawAM, String hostPackage, String stubClassName) {
            this.rawAM = rawAM;
            this.hostPackage = hostPackage;
            this.stubClassName = stubClassName;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if ("startActivity".equals(method.getName())) {
                int intentIndex = findIntentIndex(args);
                if (intentIndex >= 0) {
                    Intent rawIntent = (Intent) args[intentIndex];
                    if (rawIntent != null && rawIntent.getComponent() != null
                            && !hostPackage.equals(rawIntent.getComponent().getPackageName())) {
                        Intent stubIntent = new Intent();
                        stubIntent.setComponent(new ComponentName(hostPackage, stubClassName));
                        stubIntent.putExtra(TARGET_INTENT, rawIntent);
                        args[intentIndex] = stubIntent;
                    }
                }
            }
            return method.invoke(rawAM, args);
        }

        private int findIntentIndex(Object[] args) {
            for (int i = 0; i < args.length; i++) {
                if (args[i] instanceof Intent) {
                    return i;
                }
            }
            return -1;
        }
    }
}
