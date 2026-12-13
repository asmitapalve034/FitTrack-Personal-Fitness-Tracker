package fittrack.exception;

/** Checked exception for invalid input and storage failures. */
public class FitnessException extends Exception {
    public FitnessException(String message) {
        super(message);
    }

    public FitnessException(String message, Throwable cause) {
        super(message, cause);
    }
}
