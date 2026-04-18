package com.example.day10;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;

/**
 * 带自动重连机制的 AIDL 客户端封装类。
 * 当服务端进程意外死亡时，延迟 3 秒后自动重连，最多重试 5 次。
 */
public class RebindableServiceClient {
    private static final int MAX_RETRY = 5;
    private static final long RETRY_DELAY_MS = 3000;

    private final Context context;
    private final Intent serviceIntent;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private IBinder serviceBinder;
    private RemoteFileService service;
    private RemoteFileServiceCallback callback;
    private int retryCount = 0;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            serviceBinder = binder;
            retryCount = 0;
            try {
                service = RemoteFileService.Stub.asInterface(binder);
                if (callback != null) {
                    service.registerCallback(callback);
                }
                binder.linkToDeath(deathRecipient, 0);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
            serviceBinder = null;
        }
    };

    private final IBinder.DeathRecipient deathRecipient = () -> {
        serviceBinder = null;
        service = null;
        scheduleReconnect();
    };

    public RebindableServiceClient(Context context, Intent serviceIntent) {
        this.context = context.getApplicationContext();
        this.serviceIntent = serviceIntent;
    }

    public void bind() {
        context.bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE);
    }

    public void unbind() {
        handler.removeCallbacksAndMessages(null);
        if (serviceBinder != null) {
            try {
                serviceBinder.unlinkToDeath(deathRecipient, 0);
            } catch (RemoteException ignored) {
            }
        }
        context.unbindService(connection);
        serviceBinder = null;
        service = null;
    }

    public void setServiceCallback(RemoteFileServiceCallback cb) {
        this.callback = cb;
        if (service != null) {
            try {
                service.registerCallback(cb);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }

    private void scheduleReconnect() {
        if (retryCount >= MAX_RETRY) return;
        retryCount++;
        handler.postDelayed(this::bind, RETRY_DELAY_MS);
    }

    // 占位回调接口，实际应与 AIDL 回调接口保持一致
    public interface RemoteFileServiceCallback extends android.os.IInterface {
    }
}
