package dk.via.unihome.applicationtier.listing;

import java.util.List;

public record CreateListingDto(String type, String title, String description,
                               String street, String postalCode, String city, String country,
                               List<CreateUnitDto> units) {
}
