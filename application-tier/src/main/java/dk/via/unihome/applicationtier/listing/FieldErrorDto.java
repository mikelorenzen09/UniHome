package dk.via.unihome.applicationtier.listing;

// One thing the landlord must correct, e.g. field "units[0].monthlyRent"
public record FieldErrorDto(String field, String message) {
}
