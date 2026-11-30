package dk.via.unihome.applicationtier.listing;

// FR06 ALT*3: we don't know whether the listing was saved
public class SaveNotConfirmedException extends RuntimeException {
    public SaveNotConfirmedException(Throwable cause) {
        super(cause);
    }
}
