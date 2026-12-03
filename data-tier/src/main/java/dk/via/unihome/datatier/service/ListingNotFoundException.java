package dk.via.unihome.datatier.service;

// The listing doesn't exist, is deleted (withdrawn) or belongs to another landlord
public class ListingNotFoundException extends RuntimeException {
  public ListingNotFoundException(int listingId) {
    super("Listing with id [%d] not found".formatted(listingId));
  }
}
