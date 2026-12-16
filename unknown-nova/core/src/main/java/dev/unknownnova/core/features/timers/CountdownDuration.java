// Adapted from Donut Client contributors (MIT). See LICENSE_donut and provenance/donut-ports.json.
package dev.unknownnova.core.features.timers;

import java.util.Locale;
import java.util.OptionalInt;

/** The explicit hours:minutes:seconds format used by the timer controls. */
public final class CountdownDuration {
    private CountdownDuration() { }

    public static OptionalInt parse(String value) {
        if (value == null || value.length() > 64 || !value.trim().matches("[0-9]{1,2}:[0-9]{2}:[0-9]{2}")) return OptionalInt.empty();
        String[] parts = value.trim().split(":");
        int hours = Integer.parseInt(parts[0]);
        int minutes = Integer.parseInt(parts[1]);
        int seconds = Integer.parseInt(parts[2]);
        int total = hours * 3600 + minutes * 60 + seconds;
        return minutes < 60 && seconds < 60 && total > 0 && total <= CountdownTimers.MAX_SECONDS
                ? OptionalInt.of(total) : OptionalInt.empty();
    }

    public static String format(int seconds) {
        int value = Math.clamp(seconds, 0, CountdownTimers.MAX_SECONDS);
        return String.format(Locale.ROOT, "%02d:%02d:%02d", value / 3600, value / 60 % 60, value % 60);
    }
}
