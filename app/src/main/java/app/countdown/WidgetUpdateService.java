package app.countdown;

import android.app.Service;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/**
 * WidgetUpdateService
 *
 * Android's minimum widget update interval is 30 minutes.
 * This service runs a Handler that fires every 60 seconds so the widget
 * stays current without draining the battery excessively.
 *
 * It is started by CountdownWidget.onUpdate() and stopped when the last
 * widget is removed (CountdownWidget.onDisabled()).
 */
public class WidgetUpdateService extends Service {

    private static final long UPDATE_INTERVAL_MS = 60_000L; // 1 minute

    private Handler  handler;
    private Runnable updateRunnable;

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());

        updateRunnable = new Runnable() {
            @Override
            public void run() {
                refreshAllWidgets();
                // Schedule the next tick
                handler.postDelayed(this, UPDATE_INTERVAL_MS);
            }
        };
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Kick off the first update immediately, then every 60 s
        handler.post(updateRunnable);

        // START_STICKY: if the system kills the service, restart it automatically
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Clean up — no more scheduled ticks
        handler.removeCallbacks(updateRunnable);
    }

    // Push fresh data to every widget instance on the home screen
    private void refreshAllWidgets() {
        AppWidgetManager manager    = AppWidgetManager.getInstance(this);
        ComponentName    component  = new ComponentName(this, CountdownWidget.class);
        int[]            widgetIds  = manager.getAppWidgetIds(component);

        for (int id : widgetIds) {
            CountdownWidget.updateWidget(this, manager, id);
        }
    }

    // Widgets don't bind to services, so we return null here
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
