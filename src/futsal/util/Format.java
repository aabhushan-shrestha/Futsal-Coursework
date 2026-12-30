package futsal.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

// Turns numbers, dates and times into the text shown on screen,
// all in one place so every screen looks the same.
public final class Format {

    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("d MMMM yyyy");
    private static final DateTimeFormatter MED = DateTimeFormatter.ofPattern("d MMM yyyy");
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM");
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

    private Format() {
        // utility class, no objects
    }

    // 1500 -> "Rs 1,500"
    public static String rs(int amount) {
        return String.format("Rs %,d", amount);
    }

    // 26 December 2026
    public static String dateLong(LocalDate date) {
        return date.format(LONG);
    }

    // 27 Dec 2026
    public static String dateMed(LocalDate date) {
        return date.format(MED);
    }

    // 27 Dec
    public static String dateShort(LocalDate date) {
        return date.format(SHORT);
    }

    // Dec
    public static String month(LocalDate date) {
        return date.format(MONTH);
    }

    // 18:00
    public static String time(LocalTime time) {
        return time.format(HHMM);
    }

    // 18:00 to 19:00
    public static String timeRange(LocalTime start, LocalTime end) {
        return start.format(HHMM) + " to " + end.format(HHMM);
    }
}
