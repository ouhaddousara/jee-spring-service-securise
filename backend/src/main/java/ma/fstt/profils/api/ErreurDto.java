package ma.fstt.profils.api;

import java.util.List;

/** Uniform error body of the REST API. It never contains stack traces or internal class names. */
public record ErreurDto(int status, String message, List<String> details) {

    public static ErreurDto de(int status, String message) {
        return new ErreurDto(status, message, List.of());
    }
}
