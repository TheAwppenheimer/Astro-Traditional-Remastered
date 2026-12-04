package local.astro.compass;

import android.app.PendingIntent;
import android.content.Intent;
import android.util.Log;
import androidx.wear.watchface.complications.data.*;
import androidx.wear.watchface.complications.datasource.*;
import java.time.Instant;

public final class HeadingProvider extends ComplicationDataSourceService {
    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return null;
    }

    @Override public void onComplicationRequest(ComplicationRequest request, ComplicationRequestListener listener) {
        var reading = HeadingSession.latestHeading;
        if (reading == null) {
            deliver(listener, new NoDataComplicationData());
            return;
        }
        Instant sampled = Instant.ofEpochMilli(reading.timestamp());
        Instant expires = sampled.plusSeconds(8);
        if (!Instant.now().isBefore(expires)) {
            deliver(listener, new NoDataComplicationData());
            return;
        }
        float degrees = reading.degrees();
        var toggle = PendingIntent.getActivity(this, 2,
                new Intent(this, CompassToggleActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        var label = new PlainComplicationText.Builder(Math.floorMod(Math.round(degrees), 360) + "° magnetic").build();
        Log.d("AstroHeading", "Delivered heading: " + Math.floorMod(Math.round(degrees), 360) + " (continuous " + degrees + ")");
        // Encode the start heading and sample's 10-second clock phase in the range.
        // Keep the interpolated endpoints adjacent even when crossing magnetic north.
        float heading = (degrees % 360f + 360f) % 360f;
        float previous = reading.start();
        float target = previous + (heading - previous + 540f) % 360f - 180f;
        float minimum = -1_000f - previous;
        float maximum = 1_000f + Math.floorMod(sampled.toEpochMilli(), 10_000L);
        deliver(listener, new RangedValueComplicationData.Builder(target, minimum, maximum, label)
                .setText(label).setTapAction(toggle)
                .setValidTimeRange(TimeRange.between(sampled, expires)).build());
    }

    private static void deliver(ComplicationRequestListener listener, ComplicationData data) {
        try {
            listener.onComplicationData(data);
        } catch (android.os.RemoteException error) {
            Log.w("AstroHeading", "Wear OS disconnected while receiving a sample", error);
        }
    }
}
