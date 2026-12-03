package stockflow.shared;

public class api_error extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final int statusCode;

    public api_error(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() { return statusCode; }
}
