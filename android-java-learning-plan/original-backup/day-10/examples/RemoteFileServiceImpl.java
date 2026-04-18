package com.example.day10;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * 在独立进程 (:remote) 中运行的 Service，暴露返回 ParcelFileDescriptor 的 Binder 接口。
 * 用于演示 Binder IPC 与文件描述符跨进程传递。
 */
public class RemoteFileServiceImpl extends Service {

    private static final String TAG = "RemoteFileService";

    private final RemoteFileService.Stub binder = new RemoteFileService.Stub() {
        @Override
        public ParcelFileDescriptor openAsset(String assetName) throws RemoteException {
            try {
                File tmp = new File(getCacheDir(), assetName);
                try (FileOutputStream fos = new FileOutputStream(tmp)) {
                    fos.write(("Hello from remote process: " + assetName).getBytes());
                }
                return ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY);
            } catch (IOException e) {
                Log.e(TAG, "Failed to open asset", e);
                throw new RemoteException("IO error: " + e.getMessage());
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Service created in pid=" + android.os.Process.myPid());
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.d(TAG, "onBind called");
        return binder;
    }
}
