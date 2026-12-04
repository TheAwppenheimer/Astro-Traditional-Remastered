package local.astro.compass;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;

import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;

public final class HeadingSession extends Service implements SensorEventListener {
    private static final String STOP = "local.astro.compass.STOP";
    private static final long MIN_UPDATE_MS = 40;
    private static final long STATIONARY_REFRESH_MS = 2_000;
    private static final float MIN_HEADING_DELTA = 0.65f;
    private static final double HEADING_FILTER_MS = 35.0;
    private static boolean enabled;
    record HeadingSample(float degrees, float start, long timestamp) {}
    static volatile HeadingSample latestHeading;

    private final float[] matrix = new float[9];
    private final float[] orientation = new float[3];
    private SensorManager manager;
    private Sensor rotation;
    private KeyguardManager keyguard;
    private PowerManager power;
    private boolean sampling;
    private long lastPublish;
    private float lastPublishedHeading = Float.NaN;
    private float filteredHeading = Float.NaN;
    private long lastFilterTime;
    private ComplicationDataSourceUpdateRequester requester;

    private final BroadcastReceiver displayState = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                pauseSampling();
            } else {
                updateSampling();
            }
        }
    };

    static boolean isEnabled() { return enabled; }

    @Override public void onCreate() {
        super.onCreate();
        manager = getSystemService(SensorManager.class);
        rotation = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        keyguard = getSystemService(KeyguardManager.class);
        power = getSystemService(PowerManager.class);
        requester = ComplicationDataSourceUpdateRequester.create(
                this, new ComponentName(this, HeadingProvider.class));

        IntentFilter states = new IntentFilter(Intent.ACTION_SCREEN_ON);
        states.addAction(Intent.ACTION_SCREEN_OFF);
        states.addAction(Intent.ACTION_USER_PRESENT);
        // Wear OS may send these protected broadcasts from a privileged system app UID.
        registerReceiver(displayState, states, Context.RECEIVER_EXPORTED);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        NotificationManager notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(
                "compass", "Compass", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 1, new Intent(this, CompassActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 3,
                new Intent(this, HeadingSession.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "compass")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("Astro Compass enabled")
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Turn off", stop).build())
                .build());
        enabled = true;
        updateSampling();
        return START_NOT_STICKY;
    }

    private void updateSampling() {
        if (!enabled || !power.isInteractive() || keyguard.isKeyguardLocked()) {
            pauseSampling();
            return;
        }
        if (!sampling) {
            if (rotation == null || !manager.registerListener(this, rotation, 20_000)) {
                Log.w("AstroHeading", "Magnetic rotation sensor unavailable");
                stopSelf();
                return;
            }
            sampling = true;
            Log.i("AstroHeading", "Sensor active on awake, unlocked display");
        }
    }

    private void pauseSampling() {
        if (sampling) {
            sampling = false;
            manager.unregisterListener(this);
            lastPublish = 0;
            lastPublishedHeading = Float.NaN;
            filteredHeading = Float.NaN;
            latestHeading = null;
            requestUpdate();
            Log.i("AstroHeading", "Sensor paused and last sample cleared");
        }
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (!sampling) return;
        long elapsed = SystemClock.elapsedRealtime();
        long sincePublish = elapsed - lastPublish;
        if (sincePublish < MIN_UPDATE_MS) return;
        if (!power.isInteractive() || keyguard.isKeyguardLocked()) {
            pauseSampling();
            return;
        }
        if (event.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) return;
        SensorManager.getRotationMatrixFromVector(matrix, event.values);
        SensorManager.getOrientation(matrix, orientation);
        float heading = (float) ((Math.toDegrees(orientation[0]) + 360.0) % 360.0);
        if (Float.isNaN(filteredHeading)) {
            filteredHeading = heading;
        } else {
            float change = (heading - normalized(filteredHeading) + 540f) % 360f - 180f;
            float weight = (float) -Math.expm1(-(elapsed - lastFilterTime) / HEADING_FILTER_MS);
            filteredHeading += change * weight;
        }
        lastFilterTime = elapsed;
        boolean first = Float.isNaN(lastPublishedHeading);
        if (!first && Math.abs(filteredHeading - lastPublishedHeading) < MIN_HEADING_DELTA
                && sincePublish < STATIONARY_REFRESH_MS) return;
        // Adjacent segments share an endpoint, so a late packet cannot rewind a steady turn.
        float previous = first ? filteredHeading : lastPublishedHeading;
        latestHeading = new HeadingSample(filteredHeading, normalized(previous), System.currentTimeMillis());
        lastPublish = elapsed;
        lastPublishedHeading = filteredHeading;
        requestUpdate();
    }

    private static float normalized(float heading) {
        return (heading % 360f + 360f) % 360f;
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onDestroy() {
        enabled = false;
        unregisterReceiver(displayState);
        pauseSampling();
        super.onDestroy();
    }

    private void requestUpdate() { requester.requestUpdateAll(); }
}
