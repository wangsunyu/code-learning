package com.example.day36;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

/**
 * 客户端 Activity，演示跨进程绑定服务、注册死亡通知以及异常处理。
 */
public class CalculatorClientActivity extends Activity {

    private static final String TAG = "CalculatorClient";
    private ICalculator calculator;

    private final IBinder.DeathRecipient deathRecipient = new IBinder.DeathRecipient() {
        @Override
        public void binderDied() {
            Log.w(TAG, "Binder died; service process likely killed.");
            calculator = null;
        }
    };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            calculator = ICalculator.Stub.asInterface(service);
            try {
                service.linkToDeath(deathRecipient, 0);
                int sum = calculator.add(3, 5);
                int quotient = calculator.divide(10, 2);
                Log.d(TAG, "add=" + sum + ", divide=" + quotient);
            } catch (RemoteException e) {
                Log.e(TAG, "Remote call failed", e);
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            calculator = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = new Intent(this, CalculatorService.class);
        bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (calculator != null) {
            try {
                calculator.asBinder().unlinkToDeath(deathRecipient, 0);
            } catch (Exception ignored) {
            }
        }
        unbindService(connection);
    }
}
