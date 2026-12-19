package com.lite.photoview.bg;

import static com.lite.photoview.bg.AppBootstrap.TAG;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.lite.photoview.ui.util.KsuCliKt;

public class SystemBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        var action = intent.getAction();
        if (!Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"com.lite.photoview.action.START".equals(action)) {
            return;
        }
        if (KsuCliKt.rootAvailable()) return;
        try {
            context.startService(new Intent(context, SyncService.class));
            Log.i(TAG, "Background sync started from boot action: " + action);
        } catch (Throwable e) {

            Log.e(TAG, "Failed to start background sync from boot action: " + action, e);
        }
    }
}
