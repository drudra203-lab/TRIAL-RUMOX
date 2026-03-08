package com.rudra.rumox.service;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        if(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ctx.startForegroundService(new Intent(ctx, RumoxListenService.class));
        }
    }
}
