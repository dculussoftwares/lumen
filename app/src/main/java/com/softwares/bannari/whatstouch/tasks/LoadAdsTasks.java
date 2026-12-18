package com.softwares.bannari.whatstouch.tasks;

import android.app.Activity;
import android.content.Context;

/**
 * Previously loaded a native ad on a background thread (AdLoader must be used on the main thread)
 * and never rendered it (template view is disabled), which created invalid impressions and
 * leaked ads. Kept as a no-op shim so existing call sites (execute/cancel) keep working.
 */
public class LoadAdsTasks {

    public LoadAdsTasks(Context context, Activity activity) {
    }

    public void execute() {
    }

    public boolean cancel(boolean mayInterruptIfRunning) {
        return true;
    }
}
