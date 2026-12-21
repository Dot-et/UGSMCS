package et.edu.dbu.ugsmcs.shared.exception;

/** An exit needs a verified paper authorization before it can be approved (FR-3.6.14). */
public class AuthorizationRequiredException extends RuntimeException {
    public AuthorizationRequiredException(String message) {
        super(message);
    }
}