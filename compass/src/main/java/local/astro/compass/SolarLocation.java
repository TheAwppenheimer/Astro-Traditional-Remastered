package local.astro.compass;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;

final class SolarLocation {
    record Fix(double latitude, double longitude, long timeMs, boolean reused) {}

    enum Source {
        MANUAL("manual_"), AUTOMATIC("automatic_");
        final String prefix;
        Source(String prefix) { this.prefix = prefix; }
    }

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("solar_location", Context.MODE_PRIVATE);
    }

    static Fix saved(Context context, Source source) {
        return readFix(preferences(context), source == null ? "" : source.prefix);
    }

    private static Fix readFix(SharedPreferences prefs, String prefix) {
        if (!prefs.contains(prefix + "timestamp")) return null;
        return new Fix(
                Double.longBitsToDouble(prefs.getLong(prefix + "latitude", 0)),
                Double.longBitsToDouble(prefs.getLong(prefix + "longitude", 0)),
                prefs.getLong(prefix + "timestamp", 0), prefs.getBoolean(prefix + "reused", false));
    }

    static boolean hasPermission(Context context, String permission) {
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    static Fix latest(Context context) {
        if (!hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)) return null;
        Fix fix = saved(context, null);
        if (hasPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            LocationManager manager = context.getSystemService(LocationManager.class);
            Location newer = cachedLocation(manager);
            if (newer != null && (fix == null || newer.getTime() > fix.timeMs())) fix = save(context, newer, null);
        }
        return fix;
    }

    static Location cachedLocation(LocationManager manager) {
        Location latest = null;
        for (String provider : manager.getProviders(true)) {
            try {
                Location candidate = manager.getLastKnownLocation(provider);
                if (candidate != null && (latest == null
                        || candidate.getElapsedRealtimeNanos() > latest.getElapsedRealtimeNanos())) latest = candidate;
            } catch (SecurityException | IllegalArgumentException ignored) {
                // The provider or permission can change during lookup.
            }
        }
        return latest;
    }

    static Fix fromLocation(Location location, boolean reused) {
        // Round to about a kilometer. Store no location history.
        return new Fix(Math.round(location.getLatitude() * 100.0) / 100.0,
                Math.round(location.getLongitude() * 100.0) / 100.0, location.getTime(), reused);
    }

    static Fix save(Context context, Location location, Source source) {
        return save(context, fromLocation(location, false), source);
    }

    static Fix save(Context context, Fix fix, Source source) {
        SharedPreferences prefs = preferences(context);
        SharedPreferences.Editor update = prefs.edit();
        if (source != null) writeFix(update, source.prefix, fix);
        Fix previous = readFix(prefs, "");
        if (previous == null || fix.timeMs() > previous.timeMs()) writeFix(update, "", fix);
        update.apply();
        return fix;
    }

    private static void writeFix(SharedPreferences.Editor update, String prefix, Fix fix) {
        update.putLong(prefix + "latitude", Double.doubleToLongBits(fix.latitude()))
                .putLong(prefix + "longitude", Double.doubleToLongBits(fix.longitude()))
                .putLong(prefix + "timestamp", fix.timeMs()).putBoolean(prefix + "reused", fix.reused());
    }

    static void refresh(Context context) {
        ComplicationDataSourceUpdateRequester.create(context,
                new ComponentName(context, SolarProvider.class)).requestUpdateAll();
    }
}
