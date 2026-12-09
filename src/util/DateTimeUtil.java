package util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class DateTimeUtil {
    private static final DateTimeFormatter DISPLAY_DT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneId.systemDefault());

    public static String formatDateTime(String iso) {
        if (iso == null || iso.isBlank()) return "-";
        try {
            return DISPLAY_DT.format(Instant.parse(iso));
        } catch (Exception e) {
            return iso;
        }
    }

    public static String formatDate(String iso) {
        if (iso == null || iso.isBlank()) return "-";
        try {
            return DISPLAY_DATE.format(Instant.parse(iso));
        } catch (Exception e) {
            return iso;
        }
    }

    public static String formatDuration(int minutes) {
        if (minutes < 60) return minutes + " min";
        int h = minutes / 60;
        int m = minutes % 60;
        return m == 0 ? (h + " hr") : (h + " hr " + m + " min");
    }

    public static String formatClock(long totalSeconds) {
        long s = Math.max(0, totalSeconds);
        long hrs = s / 3600;
        long mins = (s % 3600) / 60;
        long secs = s % 60;
        if (hrs > 0) return String.format("%02d:%02d:%02d", hrs, mins, secs);
        return String.format("%02d:%02d", mins, secs);
    }

    public static String formatMarks(double val) {
        if (val == Math.rint(val)) return String.valueOf((int) val);
        return String.format("%.1f", val);
    }

    public static String formatPercent(double val) {
        return String.format("%.1f%%", val);
    }
}
