package app.countdown;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import java.util.concurrent.TimeUnit;

import app.countdown.R;
//import app.src.main.java.app.countdown.MainActivity;

/**
 * CountdownWidget — AppWidgetProvider
 *
 * Android calls onUpdate() on a schedule defined in countdown_widget_info.xml
 * (every 30 minutes is the minimum Android allows for widgets).
 *
 * For finer updates (every minute) we start WidgetUpdateService from onUpdate().
 */
public class CountdownWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context,
                         AppWidgetManager appWidgetManager,
                         int[] appWidgetIds) {

        // Update every widget instance placed on the home screen
        for (int widgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId);
        }

        // Start the background service so the widget refreshes every ~60 seconds
        Intent serviceIntent = new Intent(context, WidgetUpdateService.class);
        context.startService(serviceIntent);
    }

    @Override
    public void onDisabled(Context context) {
        // Last widget removed — stop the background service to save battery
        Intent serviceIntent = new Intent(context, WidgetUpdateService.class);
        context.stopService(serviceIntent);
    }

    /**
     * Reads saved prefs, computes the remaining time, and pushes it to the
     * widget's RemoteViews (the only way to update widget UI from outside a layout).
     */
    public static void updateWidget(Context context,
                                    AppWidgetManager appWidgetManager,
                                    int widgetId) {

        SharedPreferences prefs =
                context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);

        String eventName    = prefs.getString(MainActivity.KEY_EVENT_NAME, "My Event");
        long   targetMillis = prefs.getLong(MainActivity.KEY_TARGET_MILLIS, -1);

        // RemoteViews points at our widget layout XML
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_countdown);

        // Set the event title
        views.setTextViewText(R.id.widgetEventName, eventName);

        if (targetMillis <= 0) {
            // No date saved yet — prompt the user
            views.setTextViewText(R.id.widgetDays,    "--");
            views.setTextViewText(R.id.widgetHours,   "--");
            views.setTextViewText(R.id.widgetMinutes, "--");
            views.setTextViewText(R.id.widgetSeconds, "--");
        } else {
            long diff = targetMillis - System.currentTimeMillis();

            if (diff <= 0) {
                // Countdown finished
                views.setTextViewText(R.id.widgetDays,    "🎉");
                views.setTextViewText(R.id.widgetHours,   "00");
                views.setTextViewText(R.id.widgetMinutes, "00");
            } else {
                long days  = TimeUnit.MILLISECONDS.toDays(diff);
                long hours = TimeUnit.MILLISECONDS.toHours(diff)   % 24;
                long mins  = TimeUnit.MILLISECONDS.toMinutes(diff)  % 60;
                long secs = TimeUnit.MILLISECONDS.toSeconds(diff) % 60;

                // Pad single digits with a leading zero for a clean look
                views.setTextViewText(R.id.widgetDays,    String.valueOf(days));
                views.setTextViewText(R.id.widgetHours,   String.format("%02d", hours));
                views.setTextViewText(R.id.widgetMinutes, String.format("%02d", mins));
                views.setTextViewText(R.id.widgetSeconds, String.format("%02d", secs));
            }
        }

        // Commit the updated views to the widget
        appWidgetManager.updateAppWidget(widgetId, views);
    }
}
