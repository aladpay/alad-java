package et.alad;

import java.util.Map;

/** Thrown for API errors (non-2xx) and transport failures. */
public class AladException extends RuntimeException {

    private final int statusCode;
    private final transient Map<String, Object> body;

    public AladException(String message, int statusCode, Map<String, Object> body) {
        super(message);
        this.statusCode = statusCode;
        this.body = body;
    }

    public AladException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 0;
        this.body = null;
    }

    /** HTTP status code, or 0 for transport failures. */
    public int statusCode() {
        return statusCode;
    }

    /** Decoded error body, if any. */
    public Map<String, Object> body() {
        return body;
    }
}
