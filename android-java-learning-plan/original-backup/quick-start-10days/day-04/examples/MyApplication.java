package com.example.day04;

import android.app.Application;
import android.util.Log;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("MyApplication", "package=" + getPackageName() + ", pid=" + android.os.Process.myPid());
    }
}
