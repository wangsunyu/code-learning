package com.example.counterclient;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.counter.ICounterCallback;
import com.example.counter.ICounterService;

public class MainActivity extends Activity {
    private static final String TAG = "CounterClient";
    private static final String SERVICE_PKG = "com.example.counterservice";
    private static final String SERVICE_ACTION = "com.example.counterservice.ACTION_COUNTER";

    private ICounterService counterService;
    private boolean bound = false;
    private TextView tvCount;
    private TextView tvStatus;
    private Button btnBind;
    private Button btnIncrement;
    private Button btnDecrement;
    private Button btnReset;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ICounterCallback.Stub callback = new ICounterCallback.Stub() {
        @Override
        public void onCountChanged(int count) {
            mainHandler.post(() -> tvCount.setText(String.valueOf(count)));
        }

        @Override
        public void onServiceStopped() {
            mainHandler.post(() -> {
                tvStatus.setText("Service 已停止");
                resetUIState();
            });
        }
    };

    private final IBinder.DeathRecipient deathRecipient = () -> {
        Log.w(TAG, "Service 死亡！");
        mainHandler.post(() -> {
            tvStatus.setText("Service 断开，尝试重连...");
            counterService = null;
            bound = false;
            mainHandler.postDelayed(this::bindService, 3000);
        });
    };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.d(TAG, "onServiceConnected");
            counterService = ICounterService.Stub.asInterface(service);
            bound = true;

            try {
                service.linkToDeath(deathRecipient, 0);
                counterService.registerCallback(callback);
            } catch (RemoteException e) {
                Log.e(TAG, "setup failed", e);
            }

            tvStatus.setText("已连接");
            updateButtonState(true);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            Log.d(TAG, "onServiceDisconnected");
            counterService = null;
            bound = false;
            tvStatus.setText("Service 异常断开");
            updateButtonState(false);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        tvStatus = new TextView(this);
        tvStatus.setText("未连接");
        tvStatus.setTextSize(16);

        tvCount = new TextView(this);
        tvCount.setText("0");
        tvCount.setTextSize(64);
        tvCount.setPadding(0, 40, 0, 40);

        btnBind = new Button(this);
        btnBind.setText("绑定 Service");
        btnBind.setOnClickListener(v -> bindService());

        btnIncrement = new Button(this);
        btnIncrement.setText("+1");
        btnIncrement.setEnabled(false);
        btnIncrement.setOnClickListener(v -> {
            if (bound) {
                try {
                    counterService.increment();
                } catch (RemoteException e) {
                    Toast.makeText(this, "调用失败", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnDecrement = new Button(this);
        btnDecrement.setText("-1");
        btnDecrement.setEnabled(false);
        btnDecrement.setOnClickListener(v -> {
            if (bound) {
                try {
                    counterService.decrement();
                } catch (RemoteException e) {
                    Toast.makeText(this, "调用失败", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnReset = new Button(this);
        btnReset.setText("重置");
        btnReset.setEnabled(false);
        btnReset.setOnClickListener(v -> {
            if (bound) {
                try {
                    counterService.reset();
                } catch (RemoteException e) {
                    Toast.makeText(this, "调用失败", Toast.LENGTH_SHORT).show();
                }
            }
        });

        layout.addView(tvStatus);
        layout.addView(tvCount);
        layout.addView(btnBind);
        layout.addView(btnIncrement);
        layout.addView(btnDecrement);
        layout.addView(btnReset);
        setContentView(layout);
    }

    private void bindService() {
        if (bound) return;
        Intent intent = new Intent(SERVICE_ACTION);
        intent.setPackage(SERVICE_PKG);
        boolean success = bindService(intent, connection, Context.BIND_AUTO_CREATE);
        Log.d(TAG, "bindService success=" + success);
        if (!success) {
            tvStatus.setText("绑定失败，请确认 Service APK 已安装");
        }
    }

    private void updateButtonState(boolean connected) {
        btnBind.setEnabled(!connected);
        btnIncrement.setEnabled(connected);
        btnDecrement.setEnabled(connected);
        btnReset.setEnabled(connected);
    }

    private void resetUIState() {
        updateButtonState(false);
        tvCount.setText("0");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bound && counterService != null) {
            try {
                counterService.unregisterCallback(callback);
            } catch (RemoteException ignored) {}
            unbindService(connection);
            bound = false;
        }
        mainHandler.removeCallbacksAndMessages(null);
    }
}
