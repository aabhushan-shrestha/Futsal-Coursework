package futsal.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

// Small, reusable checks for one field at a time.
// The forms call these and build their own list of error messages,
// so each screen can say exactly what is wrong under each field.
public final class Validate {

    // Strict date parser: a date like 2026-13-40 is rejected, not rolled over.
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private Validate() {
        // utility class, no objects
    }

    public static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    // A simple email check: one @, something before it, and a dot in the
    // part after it, with no spaces. Enough for this coursework.
    public static boolean emailLooksValid(String value) {
        if (value == null) {
            return false;
        }
        String v = value.trim();
        int at = v.indexOf('@');
        if (at <= 0 || v.indexOf('@', at + 1) != -1) {
            return false; // missing @, nothing before it, or more than one @
        }
        if (v.contains(" ")) {
            return false;
        }
        String domain = v.substring(at + 1);
        int dot = domain.indexOf('.');
        return dot > 0 && dot < domain.length() - 1;
    }

    // Phone must be exactly ten characters, all digits.
    public static boolean isTenDigits(String value) {
        if (value == null || value.length() != 10) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    // Counts the digits in a string (used for the "you entered N" message).
    public static int digitCount(String value) {
        if (value == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) {
                count++;
            }
        }
        return count;
    }

    // A real date in YYYY-MM-DD, or null if it does not exist.
    public static LocalDate parseDate(String value) {
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DATE);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // A real time in HH:MM, or null if it is not valid.
    public static LocalTime parseTime(String value) {
        if (value == null) {
            return null;
        }
        try {
            return LocalTime.parse(value.trim(), TIME);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // A whole number, or null if the text is not a plain integer.
    public static Integer parseWholeNumber(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Password: at least 8 characters and at least one number.
    public static boolean passwordStrong(String value) {
        if (value == null || value.length() < 8) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    // True when the time is exactly on the hour (minutes are zero).
    public static boolean isOnTheHour(LocalTime time) {
        return time != null && time.getMinute() == 0;
    }
}
