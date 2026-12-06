package ua.education.api;

public class ApiException extends RuntimeException {
    private final int status;
    private final String error;
    private final String userMessage;

    public ApiException(int status, String error, String internalMessage, String userMessage) {
        super(internalMessage); this.status = status; this.error = error; this.userMessage = userMessage;
    }
    public int status() { return status; }
    public String error() { return error; }
    public String userMessage() { return userMessage; }
    public static ApiException badRequest(String internal, String user) { return new ApiException(400,"Bad Request",internal,user); }
    public static ApiException notFound(String internal, String user) { return new ApiException(404,"Not Found",internal,user); }
    public static ApiException methodNotAllowed(String internal, String user) { return new ApiException(405,"Method Not Allowed",internal,user); }
    public static ApiException unsupportedMedia(String internal, String user) { return new ApiException(415,"Unsupported Media Type",internal,user); }
}
