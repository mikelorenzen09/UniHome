package dk.via.unihome.applicationtier.listing;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks a listing before it is sent to the data tier. Each method returns a list of field
 * errors, which is empty when everything is fine. Rules: Danish postal code (4 digits, 1000-9999),
 * country Denmark, distance to the university 0.1-100 km with one decimal, rent above 0 and
 * utilities and deposit not negative (at most 1,000,000 DKK, 2 decimals), apartment numbers
 * unique, one per apartment and without commas, at least one rental period with the end after
 * the start and no overlap, and images only JPEG or PNG up to 2 MB.
 */
@Component
public class ListingValidator {

  private static final Set<String> TYPES = Set.of("APARTMENT", "BUILDING");
  private static final Set<String> DENMARK = Set.of("denmark", "danmark", "dk");
  private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");
  private static final BigDecimal MIN_DISTANCE_KM = new BigDecimal("0.1");
  private static final BigDecimal MAX_DISTANCE_KM = new BigDecimal("100");
  private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");
  private static final long MAX_IMAGE_BYTES = 2 * 1024 * 1024;

  public List<FieldErrorDto> validateImage(String contentType, long size) {
    var errors = new ArrayList<FieldErrorDto>();
    if (contentType == null || !IMAGE_TYPES.contains(contentType))
      errors.add(new FieldErrorDto("image", "Only JPEG and PNG images can be uploaded."));
    if (size == 0) errors.add(new FieldErrorDto("image", "The image is empty."));
    else if (size > MAX_IMAGE_BYTES) errors.add(new FieldErrorDto("image", "An image can be at most 2 MB."));
    return errors;
  }

  public List<FieldErrorDto> validate(CreateListingDto listing, LocalDate today) {
    return validate(listing, today, false);
  }

  /** Same rules as {@link #validate}, but an existing period may keep a start date in the past. */
  public List<FieldErrorDto> validateEdit(CreateListingDto listing, LocalDate today) {
    return validate(listing, today, true);
  }

  private List<FieldErrorDto> validate(CreateListingDto listing, LocalDate today, boolean editing) {
    var errors = new ArrayList<FieldErrorDto>();
    if (listing == null) {
      errors.add(new FieldErrorDto("", "The listing is missing."));
      return errors;
    }

    if (listing.type() == null || !TYPES.contains(listing.type()))
      errors.add(new FieldErrorDto("type", "Choose a standalone apartment or a building with rooms."));
    requiredText(errors, "title", "Title", listing.title(), 255);
    requiredText(errors, "description", "Description", listing.description(), 5000);
    requiredText(errors, "street", "Street", listing.street(), 255);
    requiredText(errors, "city", "City", listing.city(), 255);
    if (listing.postalCode() == null || !listing.postalCode().strip().matches("[1-9]\\d{3}"))
      errors.add(new FieldErrorDto("postalCode", "Enter a Danish postal code (4 digits, 1000-9999)."));
    if (listing.country() == null || !DENMARK.contains(listing.country().strip().toLowerCase()))
      errors.add(new FieldErrorDto("country", "UniHome only supports properties in Denmark."));
    requiredText(errors, "universityName", "Nearest university", listing.universityName(), 255);
    var distance = listing.universityDistanceKm();
    if (distance == null)
      errors.add(new FieldErrorDto("universityDistanceKm", "Distance to the university is required."));
    else if (distance.compareTo(MIN_DISTANCE_KM) < 0 || distance.compareTo(MAX_DISTANCE_KM) > 0
        || distance.stripTrailingZeros().scale() > 1)
      errors.add(new FieldErrorDto("universityDistanceKm", "Enter a distance from 0.1 to 100 km, with at most one decimal."));

    validateUnits(errors, listing, today, editing);
    return errors;
  }

  private void validateUnits(List<FieldErrorDto> errors, CreateListingDto listing, LocalDate today, boolean editing) {
    var isBuilding = "BUILDING".equals(listing.type());
    var units = listing.units() == null ? List.<CreateUnitDto>of() : listing.units();
    if ("APARTMENT".equals(listing.type()) && units.size() != 1)
      errors.add(new FieldErrorDto("units", "A standalone apartment has exactly one set of apartment details."));
    if (isBuilding && units.isEmpty())
      errors.add(new FieldErrorDto("units", "Add at least one apartment."));
    if (units.size() > 100) errors.add(new FieldErrorDto("units", "A listing can have at most 100 apartment types."));

    var usedNumbers = new HashSet<String>();
    for (int u = 0; u < units.size(); u++) {
      var unit = units.get(u);
      var path = "units[" + u + "]";
      if (unit == null) {
        errors.add(new FieldErrorDto(path, "The apartment is missing."));
        continue;
      }
      requiredText(errors, path + ".name", "Name", unit.name(), 255);
      if (unit.sizeM2() == null || unit.sizeM2() < 1 || unit.sizeM2() > 10000)
        errors.add(new FieldErrorDto(path + ".sizeM2", "Size must be between 1 and 10000 m²."));
      if (unit.numberOfRooms() == null || unit.numberOfRooms() < 1 || unit.numberOfRooms() > 100)
        errors.add(new FieldErrorDto(path + ".numberOfRooms", "Number of rooms must be between 1 and 100."));
      amount(errors, path + ".monthlyRent", "Monthly rent", unit.monthlyRent(), false);
      amount(errors, path + ".fixedUtilities", "Fixed monthly utilities", unit.fixedUtilities(), true);
      amount(errors, path + ".deposit", "Deposit", unit.deposit(), true);
      validateQuantityAndNumbers(errors, path, unit, isBuilding, usedNumbers);
      validatePeriods(errors, path, unit.periods(), today, editing);
    }
  }

  private void validateQuantityAndNumbers(List<FieldErrorDto> errors, String path, CreateUnitDto unit,
                                          boolean isBuilding, Set<String> usedNumbers) {
    var numbers = unit.apartmentNumbers() == null ? List.<String>of() : unit.apartmentNumbers();
    if (!isBuilding) {
      if (unit.quantity() != null && unit.quantity() != 1)
        errors.add(new FieldErrorDto(path + ".quantity", "A standalone apartment is one apartment."));
      if (numbers.size() > 1)
        errors.add(new FieldErrorDto(path + ".apartmentNumbers", "A standalone apartment has at most one apartment number."));
    } else if (unit.quantity() == null || unit.quantity() < 1 || unit.quantity() > 100) {
      errors.add(new FieldErrorDto(path + ".quantity", "Number of apartments like this must be between 1 and 100."));
    } else if (numbers.size() != unit.quantity()) {
      errors.add(new FieldErrorDto(path + ".apartmentNumbers",
          "Enter one apartment number per apartment (" + unit.quantity() + " in total)."));
    }

    for (var number : numbers) {
      var value = number == null ? "" : number.strip();
      if (value.isEmpty() || value.length() > 20 || value.contains(",")) {
        errors.add(new FieldErrorDto(path + ".apartmentNumbers",
            "Each apartment number must be 1-20 characters, without commas."));
        return;
      }
      if (!usedNumbers.add(value.toLowerCase())) {
        errors.add(new FieldErrorDto(path + ".apartmentNumbers", "Apartment number \"" + value + "\" is used twice."));
        return;
      }
    }
  }

  private void validatePeriods(List<FieldErrorDto> errors, String unitPath, List<CreateRentalPeriodDto> periods,
                               LocalDate today, boolean editing) {
    if (periods == null || periods.isEmpty()) {
      errors.add(new FieldErrorDto(unitPath + ".periods", "Add at least one rental period."));
      return;
    }
    var valid = new ArrayList<LocalDate[]>();
    for (int p = 0; p < periods.size(); p++) {
      var period = periods.get(p);
      var path = unitPath + ".periods[" + p + "]";
      var start = date(errors, path + ".startDate", "Start date", period == null ? null : period.startDate());
      var end = date(errors, path + ".endDate", "End date", period == null ? null : period.endDate());
      var existing = editing && period != null && period.id() != null && period.id() > 0;
      if (start != null && start.isBefore(today) && !existing)
        errors.add(new FieldErrorDto(path + ".startDate", "The start date cannot be in the past."));
      if (start != null && end != null && !end.isAfter(start))
        errors.add(new FieldErrorDto(path + ".endDate", "The end date must be after the start date."));
      if (start != null && end != null && end.isAfter(start)) {
        for (var other : valid) {
          if (start.isBefore(other[1]) && other[0].isBefore(end)) {
            errors.add(new FieldErrorDto(path, "Rental periods for the same unit must not overlap."));
            break;
          }
        }
        valid.add(new LocalDate[]{start, end});
      }
    }
  }

  private static void requiredText(List<FieldErrorDto> errors, String field, String label, String value, int max) {
    if (value == null || value.isBlank()) errors.add(new FieldErrorDto(field, label + " is required."));
    else if (value.strip().length() > max) errors.add(new FieldErrorDto(field, label + " can be at most " + max + " characters."));
  }

  private static void amount(List<FieldErrorDto> errors, String field, String label, BigDecimal value, boolean zeroAllowed) {
    if (value == null) errors.add(new FieldErrorDto(field, label + " is required."));
    else if (zeroAllowed ? value.signum() < 0 : value.signum() <= 0)
      errors.add(new FieldErrorDto(field, label + (zeroAllowed ? " cannot be negative." : " must be more than 0 DKK.")));
    else if (value.compareTo(MAX_AMOUNT) > 0) errors.add(new FieldErrorDto(field, label + " can be at most 1,000,000 DKK."));
    else if (value.stripTrailingZeros().scale() > 2) errors.add(new FieldErrorDto(field, label + " can have at most 2 decimals."));
  }

  private static LocalDate date(List<FieldErrorDto> errors, String field, String label, String value) {
    if (value == null || value.isBlank()) {
      errors.add(new FieldErrorDto(field, label + " is required."));
      return null;
    }
    try {
      return LocalDate.parse(value.strip());
    } catch (DateTimeParseException e) {
      errors.add(new FieldErrorDto(field, label + " must be a valid date (YYYY-MM-DD)."));
      return null;
    }
  }
}
