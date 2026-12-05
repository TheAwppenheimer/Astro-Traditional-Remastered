package local.astro.compass;

import android.os.RemoteException;
import android.util.Log;
import androidx.wear.watchface.complications.data.*;
import androidx.wear.watchface.complications.datasource.*;
import java.time.*;
import java.util.ArrayList;

public final class SolarProvider extends ComplicationDataSourceService {
    @Override public ComplicationData getPreviewData(ComplicationType type) {
        if (type != ComplicationType.RANGED_VALUE) return null;
        SolarLocation.Fix fix = SolarLocation.latest(this);
        if (fix == null) return null;
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        int packed = SolarTimes.encode(today, zone, fix.latitude(), fix.longitude());
        var label = new PlainComplicationText.Builder("Solar schedule").build();
        return new RangedValueComplicationData.Builder(
                packed, 0f, SolarTimes.UNAVAILABLE, label).setText(label).build();
    }

    @Override public void onComplicationRequest(ComplicationRequest request, ComplicationRequestListener listener) {
        try {
            SolarLocation.Fix fix = SolarLocation.latest(this);
            if (fix == null || request.getComplicationType() != ComplicationType.RANGED_VALUE) {
                listener.onComplicationData(new NoDataComplicationData());
                return;
            }
            ZoneId zone = ZoneId.systemDefault();
            LocalDate today = LocalDate.now(zone);
            var entries = new ArrayList<TimelineEntry>();
            var label = new PlainComplicationText.Builder("Solar schedule").build();
            var fallback = new RangedValueComplicationData.Builder(
                    SolarTimes.UNAVAILABLE, 0f, SolarTimes.UNAVAILABLE, label).setText(label).build();
            for (int offset = 0; offset < 3; offset++) {
                LocalDate date = today.plusDays(offset);
                int packed = SolarTimes.encode(date, zone, fix.latitude(), fix.longitude());
                if (offset == 0) Log.i("AstroSolar", date + " " + zone + " schedule " + packed);

                var data = new RangedValueComplicationData.Builder(packed, 0f, SolarTimes.UNAVAILABLE, label)
                        .setText(label).build();
                var validity = new TimeInterval(date.atStartOfDay(zone).toInstant(),
                        date.plusDays(1).atStartOfDay(zone).toInstant());
                entries.add(new TimelineEntry(validity, data));
            }
            listener.onComplicationDataTimeline(new ComplicationDataTimeline(fallback, entries));
        } catch (RemoteException error) {
            Log.w("AstroSolar", "Wear OS disconnected during solar schedule delivery", error);
        }
    }
}
