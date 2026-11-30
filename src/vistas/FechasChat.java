package vistas;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

final class FechasChat {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");

    private FechasChat() {}

    static String ciudadDeMexico(String utc) {
        try {
            return LocalDateTime.parse(utc.replace(" UTC", "").replace(' ', 'T'))
                    .minusHours(6).format(FORMATO) + " (CDMX)";
        } catch (DateTimeParseException error) {
            return utc;
        }
    }
}
