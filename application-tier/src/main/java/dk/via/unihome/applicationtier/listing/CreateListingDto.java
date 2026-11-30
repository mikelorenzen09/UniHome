package dk.via.unihome.applicationtier.listing;

import java.util.List;

// JSON body of POST /api/listings. Amounts are in DKK, dates are "YYYY-MM-DD".
public record CreateListingDto(Integer landlordId, String type, String title, String description,
                               String street, String postalCode, String city, String country,
                               List<CreateUnitDto> units) {
}
