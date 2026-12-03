package dk.via.unihome.datatier.model;

import java.util.List;

// Plain data passed between the service and the gRPC layer, so the gRPC layer never sees JPA entities
public record ListingRecord(int id, int landlordId, String type, String title, String description,
                            String street, String postalCode, String city, List<UnitRecord> units,
                            List<Integer> imageIds, int mainImageId) {

  public ListingRecord(int id, int landlordId, String type, String title, String description,
                       String street, String postalCode, String city, List<UnitRecord> units,
                       List<Integer> imageIds) {
    this(id, landlordId, type, title, description, street, postalCode, city, units, imageIds, 0);
  }
}
