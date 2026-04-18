// RemoteFileService.aidl
package com.example.day10;

import android.os.ParcelFileDescriptor;

interface RemoteFileService {
    /** Returns a read-only ParcelFileDescriptor for the given asset name. */
    ParcelFileDescriptor openAsset(in String assetName);
}
