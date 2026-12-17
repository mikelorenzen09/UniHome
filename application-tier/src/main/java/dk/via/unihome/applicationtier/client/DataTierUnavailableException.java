package dk.via.unihome.applicationtier.client;

/** The data tier could not be reached in time. Controllers answer with 503. */
public class DataTierUnavailableException extends RuntimeException {

    public DataTierUnavailableException(Throwable cause) {
        super(cause);
    }
}
