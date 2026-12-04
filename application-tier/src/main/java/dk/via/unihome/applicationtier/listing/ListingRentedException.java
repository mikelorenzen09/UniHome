package dk.via.unihome.applicationtier.listing;

// The listing has a lease that hasn't ended, so it can't be changed or deleted
public class ListingRentedException extends RuntimeException {
    public ListingRentedException(String message) {
        super(message);
    }
}
