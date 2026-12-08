package dk.via.unihome.applicationtier.listing;

import java.util.List;

public record ErrorResponseDto(String message, List<FieldErrorDto> errors) {
}
