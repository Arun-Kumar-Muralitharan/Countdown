package app.countdown;

import android.app.DatePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;


public class MainActivity extends AppCompatActivity {

    // Keys used to store data in SharedPreferences (persists across app restarts)
    public static final String PREFS_NAME       = "CountdownPrefs";
    public static final String KEY_EVENT_NAME   = "event_name";
    public static final String KEY_TARGET_MILLIS = "target_millis";

    private EditText  etEventName;
    private TextView  tvSelectedDate;
    private TextView  tvLiveCountdown;
    private Button    btnPickDate;
    private Button    btnSave;

    // Holds the date the user picks (milliseconds since epoch)
    private long selectedDateMillis = -1;

    // For formatting the displayed date
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("EEE, MMM d yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Wire up views
        etEventName     = findViewById(R.id.etEventName);
        tvSelectedDate  = findViewById(R.id.tvSelectedDate);
        tvLiveCountdown = findViewById(R.id.tvLiveCountdown);
        btnPickDate     = findViewById(R.id.btnPickDate);
        btnSave         = findViewById(R.id.btnSave);

        // Load any previously saved countdown so the screen is not blank on reopen
        loadSavedData();

        // DATE PICKER — opens a calendar dialog when the user taps "Pick Date"
        btnPickDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();

            // If the user already picked a date before, pre-open the picker there
            if (selectedDateMillis > 0) {
                cal.setTimeInMillis(selectedDateMillis);
            }

            DatePickerDialog dialog = new DatePickerDialog(
                    MainActivity.this,
                    (DatePicker view, int year, int month, int dayOfMonth) -> {
                        // Build a Calendar at midnight of the chosen day
                        Calendar chosen = Calendar.getInstance();
                        chosen.set(year, month, dayOfMonth, 0, 0, 0);
                        chosen.set(Calendar.MILLISECOND, 0);
                        selectedDateMillis = chosen.getTimeInMillis();

                        // Show the chosen date in human-readable form
                        tvSelectedDate.setText(dateFormat.format(chosen.getTime()));

                        // Immediately preview the countdown below
                        updateCountdownPreview();
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            );

            // Don't allow picking a date in the past
            dialog.getDatePicker().setMinDate(System.currentTimeMillis());
            dialog.show();
        });

        // SAVE — persists the event name + date and tells all widgets to refresh
        btnSave.setOnClickListener(v -> {
            String name = etEventName.getText().toString().trim();

            if (name.isEmpty()) {
                Toast.makeText(this, "Please enter an event name", Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedDateMillis <= 0) {
                Toast.makeText(this, "Please pick a date", Toast.LENGTH_SHORT).show();
                return;
            }

            // Save to SharedPreferences so both the widget and this activity can read it
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            prefs.edit()
                    .putString(KEY_EVENT_NAME,    name)
                    .putLong(KEY_TARGET_MILLIS, selectedDateMillis)
                    .apply();

            // Push an update to every instance of the home-screen widget
            AppWidgetManager manager = AppWidgetManager.getInstance(this);
            int[] widgetIds = manager.getAppWidgetIds(
                    new ComponentName(this, CountdownWidget.class));

            Intent intent = new Intent(this, CountdownWidget.class);
            intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds);
            sendBroadcast(intent);

            Toast.makeText(this, "Countdown saved! 🎉", Toast.LENGTH_SHORT).show();
            updateCountdownPreview();
        });
    }

    // Pull saved values from SharedPreferences and populate the UI
    private void loadSavedData() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String name   = prefs.getString(KEY_EVENT_NAME, "");
        long   millis = prefs.getLong(KEY_TARGET_MILLIS, -1);

        if (!name.isEmpty()) {
            etEventName.setText(name);
        }
        if (millis > 0) {
            selectedDateMillis = millis;
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(millis);
            tvSelectedDate.setText(dateFormat.format(cal.getTime()));
            updateCountdownPreview();
        }
    }

    // Build a human-readable "X days, Y hours, Z mins" string and show it
    private void updateCountdownPreview() {
        if (selectedDateMillis <= 0) return;

        long diff = selectedDateMillis - System.currentTimeMillis();
        if (diff <= 0) {
            tvLiveCountdown.setText("🎉 The event has arrived!");
            return;
        }

        long days  = TimeUnit.MILLISECONDS.toDays(diff);
        long hours = TimeUnit.MILLISECONDS.toHours(diff)  % 24;
        long mins  = TimeUnit.MILLISECONDS.toMinutes(diff) % 60;
        long secs  = TimeUnit.MILLISECONDS.toSeconds(diff) % 60;


        String countdown = days + "d  " + hours + "h  " + mins + "m" + secs + "s";
        tvLiveCountdown.setText(countdown);
    }

    // Refresh the preview every time the activity comes back to the foreground
    @Override
    protected void onResume() {
        super.onResume();
        updateCountdownPreview();
    }
}
