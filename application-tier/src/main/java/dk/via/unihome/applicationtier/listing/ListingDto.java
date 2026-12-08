package dk.via.unihome.applicationtier.listing;

import java.util.List;

public record ListingDto(int id, int landlordId, String type, String title, String description,
                         String street, String postalCode, String city, List<UnitDto> units,
                         List<Integer> imageIds, int mainImageId) {
}
