package local.astro.compass;

import java.time.*;

/** NOAA fractional-year solar equations with the standard apparent horizon at -0.833 degrees. */
final class SolarTimes {
    static final int BASE = 1440;
    static final int POLAR_DAY = BASE * BASE;
    static final int POLAR_NIGHT = POLAR_DAY + 1;
    static final int UNAVAILABLE = POLAR_DAY + 2;

    static int encode(LocalDate day, ZoneId zone, double latitude, double longitude) {
        Instant start = day.atStartOfDay(zone).toInstant();
        Instant end = day.plusDays(1).atStartOfDay(zone).toInstant();
        long first = start.getEpochSecond();
        long last = end.getEpochSecond();
        int sunrise = -1, sunset = -1;
        boolean firstDaylight = daylight(first, latitude, longitude);
        boolean wasDaylight = firstDaylight;
        for (long left = first; left < last;) {
            long right = Math.min(left + 300, last);
            boolean isDaylight = daylight(right, latitude, longitude);
            if (wasDaylight != isDaylight) {
                long crossing = findCrossing(left, right, wasDaylight, latitude, longitude);
                ZonedDateTime local = Instant.ofEpochSecond(crossing).atZone(zone);
                if (local.toLocalDate().equals(day)) {
                    int minute = local.getHour() * 60 + local.getMinute();
                    if (isDaylight) sunrise = minute;
                    else sunset = minute;
                }
            }
            wasDaylight = isDaylight;
            left = right;
        }
        if (sunrise >= 0 && sunset >= 0 && sunrise < sunset) return sunrise * BASE + sunset;
        if (sunrise < 0 && sunset < 0) return firstDaylight ? POLAR_DAY : POLAR_NIGHT;
        // A single crossing or a day that wraps local midnight has no ordinary path on this dial.
        return UNAVAILABLE;
    }

    private static long findCrossing(long low, long high, boolean initial, double lat, double lon) {
        while (high - low > 1) {
            long mid = (low + high) / 2;
            if (daylight(mid, lat, lon) == initial) low = mid;
            else high = mid;
        }
        return high;
    }

    private static boolean daylight(long epochSecond, double lat, double lon) {
        ZonedDateTime utc = Instant.ofEpochSecond(epochSecond).atZone(ZoneOffset.UTC);
        double minutes = utc.toLocalTime().toSecondOfDay() / 60.0;
        double phase = 2 * Math.PI / utc.toLocalDate().lengthOfYear()
                * (utc.getDayOfYear() - 1 + (minutes - 720) / 1440);
        double equation = 229.18 * (0.000075 + 0.001868 * Math.cos(phase) - 0.032077 * Math.sin(phase)
                - 0.014615 * Math.cos(2 * phase) - 0.040849 * Math.sin(2 * phase));
        double declination = 0.006918 - 0.399912 * Math.cos(phase) + 0.070257 * Math.sin(phase)
                - 0.006758 * Math.cos(2 * phase) + 0.000907 * Math.sin(2 * phase)
                - 0.002697 * Math.cos(3 * phase) + 0.00148 * Math.sin(3 * phase);
        double hourAngle = Math.toRadians((minutes + equation + 4 * lon) / 4 - 180);
        double latitude = Math.toRadians(lat);
        double sinElevation = Math.sin(latitude) * Math.sin(declination)
                + Math.cos(latitude) * Math.cos(declination) * Math.cos(hourAngle);
        return sinElevation >= Math.sin(Math.toRadians(-0.833));
    }
}
