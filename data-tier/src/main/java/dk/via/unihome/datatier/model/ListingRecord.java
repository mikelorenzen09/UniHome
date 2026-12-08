package dk.via.unihome.datatier.model;

import java.util.List;

public record ListingRecord(int id, int landlordId, String type, String title, String description,
                            String street, String postalCode, String city,
                            String universityName, double universityDistanceKm, List<UnitRecord> units,
                            List<Integer> imageIds, int mainImageId) {

  public ListingRecord(int id, int landlordId, String type, String title, String description,
                       String street, String postalCode, String city,
                       String universityName, double universityDistanceKm, List<UnitRecord> units,
                       List<Integer> imageIds) {
    this(id, landlordId, type, title, description, street, postalCode, city, universityName, universityDistanceKm,
        units, imageIds, 0);
  }
}
