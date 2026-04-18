package com.example.counterservice;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

import com.example.counter.ICounterCallback;
import com.example.counter.ICounterService;

import java.util.concurrent.atomic.AtomicInteger;

public class CounterService extends Service {
    private static final String TAG = "CounterService";
    private static final String PREFS_NAME = "counter_prefs";
    private static final String KEY_COUNT = "count";

    private final AtomicInteger count = new AtomicInteger(0);
    private final RemoteCallbackList<ICounterCallback> callbacks = new RemoteCallbackList<>();

    private HandlerThread workerThread;
    private Handler workerHandler;
    private SharedPreferences prefs;

    private final ICounterService.Stub binder = new ICounterService.Stub() {
        @Override
        public void increment() throws RemoteException {
            int newCount = count.incrementAndGet();
            persistCount(newCount);
            Log.d(TAG, "increment -> " + newCount);
            notifyCountChanged(newCount);
        }

        @Override
        public void decrement() throws RemoteException {
            int newCount = count.decrementAndGet();
            persistCount(newCount);
            Log.d(TAG, "decrement -> " + newCount);
            notifyCountChanged(newCount);
        }

        @Override
        public void reset() throws RemoteException {
            int newCount = count.getAndSet(0);
            persistCount(0);
            Log.d(TAG, "reset -> 0");
            notifyCountChanged(0);
        }

        @Override
        public int getCount() throws RemoteException {
            return count.get();
        }

        @Override
        public void registerCallback(ICounterCallback callback) throws RemoteException {
            callbacks.register(callback);
            Log.d(TAG, "callback registered, total=" + callbacks.getRegisteredCallbackCount());
            try {
                callback.onCountChanged(count.get());
            } catch (RemoteException e) {
                Log.e(TAG, "initial notify failed", e);
            }
        }

        @Override
        public void unregisterCallback(ICounterCallback callback) throws RemoteException {
            callbacks.unregister(callback);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int savedCount = prefs.getInt(KEY_COUNT, 0);
        count.set(savedCount);
        Log.d(TAG, "Service created, PID=" + android.os.Process.myPid() + ", restored count=" + savedCount);

        workerThread = new HandlerThread("CounterWorker");
        workerThread.start();
        workerHandler = new Handler(workerThread.getLooper());
    }

    private void persistCount(int value) {
        prefs.edit().putInt(KEY_COUNT, value).apply();
    }

    private void notifyCountChanged(final int newCount) {
        workerHandler.post(() -> {
            int n = callbacks.beginBroadcast();
            for (int i = 0; i < n; i++) {
                try {
                    callbacks.getBroadcastItem(i).onCountChanged(newCount);
                } catch (RemoteException e) {
                    Log.e(TAG, "notify failed", e);
                }
            }
            callbacks.finishBroadcast();
        });
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.d(TAG, "onBind called");
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        Log.d(TAG, "onUnbind called");
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        persistCount(count.get());
        workerThread.quitSafely();
        Log.d(TAG, "Service destroyed");
        super.onDestroy();
    }
}
