package dk.via.unihome.datatier.model;

public record ListingImageRecord(int id, int listingId, String contentType, byte[] data, boolean main) {
}
