package local.astro.compass;

import android.Manifest;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.LocationRequest;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import java.util.function.Consumer;

final class SolarFixRequest {
    private static final long TIMEOUT_MS = 45_000;
    private static final long CACHE_LIMIT_MS = 24 * 60 * 60 * 1000L;

    static void start(Context context, LocationManager manager, CancellationSignal cancel,
            boolean passive, Consumer<SolarLocation.Fix> onResult) {
        if (!manager.isLocationEnabled()) {
            onResult.accept(null);
            return;
        }
        boolean precise = SolarLocation.hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION);
        String provider = passive ? LocationManager.PASSIVE_PROVIDER
                : manager.hasProvider(LocationManager.FUSED_PROVIDER)
                ? LocationManager.FUSED_PROVIDER : LocationManager.NETWORK_PROVIDER;
        long started = SystemClock.elapsedRealtimeNanos();
        Handler handler = new Handler(Looper.getMainLooper());

        final class Attempt implements LocationListener {
            private boolean finished;
            private final Runnable timeout = this::fallback;

            @Override public void onLocationChanged(Location location) {
                if (location.getElapsedRealtimeNanos() < started) return;
                if (manager.isLocationEnabled()) {
                    complete(SolarLocation.fromLocation(location, false), location.getElapsedRealtimeNanos() - started);
                } else {
                    complete(null, -1L);
                }
            }

            private void fallback() {
                if (finished || cancel.isCanceled()) return;
                if (!manager.isLocationEnabled()) {
                    complete(null, -1L);
                    return;
                }
                Location cached = SolarLocation.cachedLocation(manager);
                if (cached != null && cached.getElapsedRealtimeAgeMillis() <= CACHE_LIMIT_MS) {
                    boolean fresh = cached.getElapsedRealtimeNanos() >= started;
                    complete(SolarLocation.fromLocation(cached, !fresh),
                            fresh ? cached.getElapsedRealtimeNanos() - started : -1L);
                    return;
                }
                var saved = SolarLocation.saved(context, null);
                long age = saved == null ? -1 : System.currentTimeMillis() - saved.timeMs();
                complete(age >= 0 && age <= CACHE_LIMIT_MS
                        ? new SolarLocation.Fix(saved.latitude(), saved.longitude(), saved.timeMs(), true) : null, -1L);
            }

            private void complete(SolarLocation.Fix fix, long sampleDelayNs) {
                if (finished || cancel.isCanceled()) return;
                stop();
                if (sampleDelayNs >= 0 && fix != null) {
                    Log.i("AstroSolar", "Fresh fix recorded at " + java.time.Instant.ofEpochMilli(fix.timeMs())
                            + " (" + sampleDelayNs / 1_000_000 + " ms after request)");
                }
                onResult.accept(fix);
            }

            private void stop() {
                if (finished) return;
                finished = true;
                handler.removeCallbacks(timeout);
                manager.removeUpdates(this);
            }
        }

        var attempt = new Attempt();
        cancel.setOnCancelListener(attempt::stop);
        if (cancel.isCanceled()) return;
        handler.postDelayed(attempt.timeout, TIMEOUT_MS);
        try {
            var request = new LocationRequest.Builder(passive ? LocationRequest.PASSIVE_INTERVAL : 1_000)
                    .setMinUpdateIntervalMillis(1_000)
                    .setQuality(!passive && precise ? LocationRequest.QUALITY_HIGH_ACCURACY
                            : LocationRequest.QUALITY_BALANCED_POWER_ACCURACY)
                    .setDurationMillis(TIMEOUT_MS).build();
            Log.i("AstroSolar", passive ? "Listening for a fresh passive fix"
                    : "Waiting for a fresh " + provider + " fix (" + (precise ? "precise" : "approximate") + ")");
            manager.requestLocationUpdates(provider, request, context.getMainExecutor(), attempt);
        } catch (SecurityException | IllegalArgumentException error) {
            attempt.fallback();
        }
    }

    private SolarFixRequest() {}
}
