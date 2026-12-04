package local.astro.compass;

import android.Manifest;
import android.location.Geocoder;
import java.util.HashMap;
import android.content.SharedPreferences;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.widget.TextView;

public final class SolarLocationActivity extends CompanionActivity {
    private static final int REQUEST_LOCATION = 1;
    private static final int REQUEST_BACKGROUND = 2;
    private static final int REQUEST_PRECISE = 3;
    private record Coordinates(double latitude, double longitude) {}
    private final HashMap<Coordinates, String> placeNames = new HashMap<>();
    private android.widget.Button travelPermission;
    private android.widget.Button precisePermission;
    private TextView status;
    private TextView currentFix;
    private TextView manualFix;
    private TextView automaticFix;
    private final SharedPreferences.OnSharedPreferenceChangeListener fixListener = (prefs, key) -> {
        if (key != null && (key.endsWith("timestamp") || key.endsWith("reused"))) showFixes();
    };
    private android.widget.Button refreshToggle;
    private CancellationSignal query;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        createPage("Solar location");
        status = status();
        action("Update location", true, this::requestFix);
        currentFix = status();
        manualFix = status();
        automaticFix = status();
        travelPermission = action("Allow travel updates", false, () -> {
            if (!SolarLocation.hasPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)) {
                requestFix();
            } else {
                requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, REQUEST_BACKGROUND);
            }
        });
        showStatus();
        refreshToggle = action("", false, this::toggleRefreshWhenEnabled);
        precisePermission = action("Allow precise location", false, () -> requestPermissions(
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                REQUEST_PRECISE));
        updateRefreshLabel();
        if (state == null) animatePage();
    }

    @Override protected void onResume() {
        super.onResume();
        updateRefreshLabel();
    }

    @Override protected void onStart() {
        super.onStart();
        SolarLocation.preferences(this).registerOnSharedPreferenceChangeListener(fixListener);
        showFixes();
    }

    @Override protected void onStop() {
        SolarLocation.preferences(this).unregisterOnSharedPreferenceChangeListener(fixListener);
        super.onStop();
    }

    private void showFixes() {
        showFix(currentFix, "Saved location", SolarLocation.saved(this, null));
        showFix(manualFix, "Last manual fix", SolarLocation.saved(this, SolarLocation.Source.MANUAL));
        showFix(automaticFix, "Last automatic fix", SolarLocation.saved(this, SolarLocation.Source.AUTOMATIC));
    }

    private void showFix(TextView view, String label, SolarLocation.Fix fix) {
        if (fix == null) {
            view.setText(label + "\nNo fix recorded");
            return;
        }
        String coordinates = String.format(Locale.getDefault(), "%.2f° %s, %.2f° %s",
                Math.abs(fix.latitude()), fix.latitude() < 0 ? "S" : "N",
                Math.abs(fix.longitude()), fix.longitude() < 0 ? "W" : "E");
        String time = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(fix.timeMs()));
        var point = new Coordinates(fix.latitude(), fix.longitude());
        if (!placeNames.containsKey(point)) resolvePlace(point);
        view.setText(label + "\n" + placeNames.get(point) + "\n" + coordinates + "\n" + time + (fix.reused() ? "\nReused fix" : ""));
    }

    private void resolvePlace(Coordinates point) {
        placeNames.put(point, "City and country unavailable");
        if (!Geocoder.isPresent()) return;
        try {
            new Geocoder(this).getFromLocation(point.latitude(), point.longitude(), 1, addresses -> {
                if (addresses.isEmpty()) return;
                var address = addresses.get(0);
                String city = address.getLocality();
                if (city == null) city = address.getSubAdminArea();
                String country = address.getCountryName();
                String place = city == null ? country : country == null ? city : city + ", " + country;
                if (place != null) runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    placeNames.put(point, place);
                    showFixes();
                });
            });
        } catch (IllegalArgumentException | IllegalStateException ignored) {
            // Keep coordinates visible if the device cannot resolve a place name.
        }
    }

    private void toggleRefreshWhenEnabled() {
        var app = (AstroApplication) getApplication();
        if (app.refreshWhenEnabled()) {
            app.setRefreshWhenEnabled(false);
        } else if (!SolarLocation.hasPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)) {
            requestFix();
            return;
        } else {
            app.setRefreshWhenEnabled(true);
            if (!SolarLocation.hasPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, REQUEST_BACKGROUND);
            }
        }
        updateRefreshLabel();
    }

    private void updateRefreshLabel() {
        boolean enabled = ((AstroApplication) getApplication()).refreshWhenEnabled();
        boolean allowed = SolarLocation.hasPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION);
        boolean precise = SolarLocation.hasPermission(this, Manifest.permission.ACCESS_FINE_LOCATION);
        precisePermission.setEnabled(!precise);
        precisePermission.setAlpha(precise ? 0.55f : 1f);
        precisePermission.setText(precise ? "Precise location allowed" : "Allow precise location");
        travelPermission.setEnabled(!allowed);
        travelPermission.setAlpha(allowed ? 0.55f : 1f);
        travelPermission.setText(allowed ? "Travel updates allowed" : "Allow travel updates");
        refreshToggle.setText(!enabled ? "Refresh when Location turns on: Off"
                : allowed ? "Refresh when Location turns on: On" : "Location refresh: Needs permission");
    }

    private void showStatus() {
        boolean saved = SolarLocation.latest(this) != null;
        boolean background = SolarLocation.hasPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION);
        status.setText(saved ? (background ? "Solar location saved. Travel updates on."
                : "Solar location saved. Refresh after travel.") : "Set the location for Automatic (Location).");
    }

    private void requestFix() {
        if (!SolarLocation.hasPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQUEST_LOCATION);
            return;
        }
        LocationManager manager = getSystemService(LocationManager.class);
        if (!manager.isLocationEnabled()) {
            status.setText("Turn on Location in watch settings, then try again.");
            return;
        }
        if (query != null) query.cancel();
        CancellationSignal current = new CancellationSignal();
        query = current;
        status.setText("Checking location…");
        SolarFixRequest.start(this, manager, current, false, result -> {
            if (query != current) return;
            query = null;
            if (result == null) {
                status.setText("No recent watch or phone location is available. Your saved location is unchanged.");
                return;
            }
            SolarLocation.save(this, result, SolarLocation.Source.MANUAL);
            android.util.Log.i("AstroSolar", result.reused()
                    ? "Manual refresh reused a recent location" : "Manual refresh saved a fresh fix");
            SolarLocation.refresh(this);
            status.setText(result.reused() ? "Reused a recent location" : "Fresh solar location saved");
        });
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == REQUEST_LOCATION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            requestFix();
        } else {
            showStatus();
            updateRefreshLabel();
            if (request == REQUEST_BACKGROUND) SolarLocation.refresh(this);
        }
    }

    @Override protected void onDestroy() {
        if (query != null) query.cancel();
        super.onDestroy();
    }
}
