package futsal.store;

// Thrown when a data file cannot be read or written.
// The views turn this into the "Could not save" message, so the app never crashes.
public class StorageException extends Exception {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
