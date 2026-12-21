package et.edu.dbu.ugsmcs.shared.exception;

import java.time.Instant;

/** The JSON body returned for every error. */
public record ApiError(int status, String message, Instant timestamp) {
}