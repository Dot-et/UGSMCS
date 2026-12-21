package et.edu.dbu.ugsmcs.shared.exception;

import java.time.Instant;

public class AccountLockedException extends RuntimeException {

    private final Instant until;

    public AccountLockedException(Instant until) {
        super("Account is locked until " + until);
        this.until = until;
    }

    public Instant getUntil() { return until; }
}
