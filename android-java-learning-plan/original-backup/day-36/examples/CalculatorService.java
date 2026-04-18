package com.example.day36;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.RemoteException;

/**
 * 远程计算器服务，运行在独立进程中。
 * 演示 AIDL 生成的 Stub 实现、异常传播以及服务端 Binder 生命周期。
 */
public class CalculatorService extends Service {

    private final ICalculator.Stub binder = new ICalculator.Stub() {
        @Override
        public int add(int a, int b) throws RemoteException {
            return a + b;
        }

        @Override
        public int divide(int a, int b) throws RemoteException {
            if (b == 0) {
                throw new IllegalArgumentException("divide by zero");
            }
            return a / b;
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
