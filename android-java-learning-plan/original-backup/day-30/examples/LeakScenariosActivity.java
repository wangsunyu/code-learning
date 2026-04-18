package com.example.day30;

import android.app.Activity;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

/**
 * 演示：常见内存泄漏场景及其安全写法，配合 LeakCanary 观察泄漏。
 */
public class LeakScenariosActivity extends Activity {

    private TextView mStatusText;
    private LocationManager mLocationManager;

    // 泄漏场景 1：静态引用持有 Activity
    private static LeakScenariosActivity sInstance;

    // 泄漏场景 2：匿名内部 Runnable 被长生命周期 Handler 持有
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());

    // 安全写法：static Runnable + WeakReference
    private final SafeRunnable mSafeRunnable = new SafeRunnable(this);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mStatusText = new TextView(this);
        setContentView(mStatusText);

        // 1. 静态引用泄漏
        sInstance = this;

        // 2. 匿名内部类泄漏
        mMainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                mStatusText.setText("Delayed update");
            }
        }, 60_000);

        // 3. 未注销的监听器泄漏
        mLocationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        try {
            mLocationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    0, 0,
                    mLocationListener);
        } catch (SecurityException ignored) {
        }

        // 安全写法示例
        mMainHandler.postDelayed(mSafeRunnable, 30_000);
    }

    private final LocationListener mLocationListener = new android.location.LocationListener() {
        @Override
        public void onLocationChanged(android.location.Location location) {
            mStatusText.setText(location.toString());
        }
    };

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 修复 1：清理静态引用
        if (sInstance == this) {
            sInstance = null;
        }

        // 修复 3：注销监听器
        if (mLocationManager != null) {
            mLocationManager.removeUpdates(mLocationListener);
        }

        // 修复 2：移除安全 Runnable
        mMainHandler.removeCallbacks(mSafeRunnable);
    }

    private static class SafeRunnable implements Runnable {
        private final WeakReference<LeakScenariosActivity> mActivityRef;

        SafeRunnable(LeakScenariosActivity activity) {
            this.mActivityRef = new WeakReference<>(activity);
        }

        @Override
        public void run() {
            LeakScenariosActivity activity = mActivityRef.get();
            if (activity == null || activity.isFinishing()) {
                return;
            }
            activity.mStatusText.setText("Safe delayed update");
        }
    }
}
