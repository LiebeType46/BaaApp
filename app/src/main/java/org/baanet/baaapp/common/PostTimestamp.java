package org.baanet.baaapp.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

public final class PostTimestamp {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT);

    private PostTimestamp() { }

    public static String normalize(String value) {
        return value == null ? null : value.replace('/', '-');
    }

    public static LocalDateTime parse(String value) {
        if (value == null) return null;
        try {
            return LocalDateTime.parse(normalize(value.trim()), FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static boolean isWithin(String value, LocalDateTime from, LocalDateTime to) {
        if (from == null && to == null) return true;
        LocalDateTime timestamp = parse(value);
        return timestamp != null && (from == null || !timestamp.isBefore(from))
                && (to == null || !timestamp.isAfter(to));
    }
}
