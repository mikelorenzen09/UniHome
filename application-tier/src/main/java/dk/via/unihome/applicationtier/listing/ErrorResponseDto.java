package dk.via.unihome.applicationtier.listing;

import java.util.List;

// Error body: "message" for the landlord, "errors" with one entry per field to correct
public record ErrorResponseDto(String message, List<FieldErrorDto> errors) {
}
