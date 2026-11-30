package dk.via.unihome.applicationtier.listing;

import java.util.List;

// FR06 ALT*1: something must be corrected
public class InvalidListingException extends RuntimeException {
    private final List<FieldErrorDto> errors;

    public InvalidListingException(List<FieldErrorDto> errors) {
        super("The listing has invalid fields");
        this.errors = errors;
    }

    public List<FieldErrorDto> getErrors() {
        return errors;
    }
}
