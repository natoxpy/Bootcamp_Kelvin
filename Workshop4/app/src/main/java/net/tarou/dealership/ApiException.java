package net.tarou.dealership;

/**
 * A request the dealership API refused, or could not be sent at all. The message is the API's own
 * explanation (the "detail" of its error response) when there is one.
 */
public class ApiException extends RuntimeException {
    /** Status used when the API could not be reached, so there is no HTTP status. */
    public static final int UNREACHABLE = 0;

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
        this.status = UNREACHABLE;
    }

    /** The HTTP status, or {@link #UNREACHABLE}. */
    public int getStatus() {
        return status;
    }
}
