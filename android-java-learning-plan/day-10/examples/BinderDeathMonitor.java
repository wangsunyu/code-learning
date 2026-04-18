package com.example.day10;

import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

/**
 * Utility that demonstrates IBinder.linkToDeath() to detect remote process death.
 * Attach this to any Binder proxy returned from a Service binding.
 */
public class BinderDeathMonitor implements IBinder.DeathRecipient {

    private static final String TAG = "BinderDeathMonitor";
    private final IBinder target;

    public BinderDeathMonitor(IBinder target) {
        this.target = target;
        try {
            target.linkToDeath(this, 0);
            Log.d(TAG, "linkToDeath registered");
        } catch (RemoteException e) {
            Log.w(TAG, "linkToDeath failed — binder already dead?", e);
        }
    }

    @Override
    public void binderDied() {
        Log.w(TAG, "Remote binder died!");
        // Cleanup: unlink to avoid leaking the death recipient.
        target.unlinkToDeath(this, 0);
    }
}
