package tn.horizon.unicompanion.data;

/** The server answered with an error status. {@code code} is its message or problem title. */
public class ApiException extends Exception {
    public final int status;
    public final String code;

    public ApiException(int status, String code) {
        super(status + " " + code);
        this.status = status;
        this.code = code;
    }
}
