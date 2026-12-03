package dk.via.unihome.applicationtier.listing;

import java.util.List;

// JSON body of POST /api/listings (and PUT /api/my-listings/{id}). Amounts are in DKK, dates are "YYYY-MM-DD".
// No landlord id: the landlord is the signed-in user from the X-User-Id header.
public record CreateListingDto(String type, String title, String description,
                               String street, String postalCode, String city, String country,
                               List<CreateUnitDto> units) {
}
