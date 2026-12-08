package dk.via.unihome.datatier.service;

public class ListingNotFoundException extends RuntimeException {
  public ListingNotFoundException(int listingId) {
    super("Listing with id [%d] not found".formatted(listingId));
  }
}
