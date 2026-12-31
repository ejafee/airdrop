package my.edu.um.fsktm.airdrop.ui.report;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Short dates for the tracker and the refill log. */
public final class TimeText {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter THIS_YEAR = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter OLDER = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private TimeText() { }

    /** For example "Today, 10:14 AM", "Yesterday, 4:32 PM" or "12 Dec, 4:32 PM". */
    public static String dayAndTime(long millis, long nowMillis, ZoneId zone) {
        ZonedDateTime when = Instant.ofEpochMilli(millis).atZone(zone);
        LocalDate day = when.toLocalDate();
        LocalDate today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate();

        String label;
        if (day.equals(today)) {
            label = "Today";
        } else if (day.equals(today.minusDays(1))) {
            label = "Yesterday";
        } else {
            label = (day.getYear() == today.getYear() ? THIS_YEAR : OLDER).format(day);
        }
        return label + ", " + TIME.format(when);
    }
}
