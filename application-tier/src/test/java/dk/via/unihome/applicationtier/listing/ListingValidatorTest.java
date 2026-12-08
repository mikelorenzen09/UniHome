package dk.via.unihome.applicationtier.listing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ListingValidatorTest {

  private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
  private final ListingValidator validator = new ListingValidator();

  private static CreateUnitDto apartments(String name, String rent, List<String> numbers, CreateRentalPeriodDto... periods) {
    return new CreateUnitDto(name, 45, true, 2, new BigDecimal(rent), new BigDecimal("400"), new BigDecimal("3500"),
        Math.max(1, numbers.size()), numbers, List.of(periods));
  }

  private static CreateListingDto listing(String type, String postalCode, String country, List<CreateUnitDto> units) {
    return new CreateListingDto(type, "Nordhavn House", "Apartments near campus", "Examplevej 1", postalCode,
        "Horsens", country, "VIA", new BigDecimal("1.5"), units);
  }

  private static List<String> fields(List<FieldErrorDto> errors) {
    return errors.stream().map(FieldErrorDto::field).toList();
  }

  private static CreateRentalPeriodDto period(String start, String end) {
    return new CreateRentalPeriodDto(start, end);
  }

  @Test
  void validBuildingHasNoErrors() {
    var errors = validator.validate(listing("BUILDING", "8700", "Denmark", List.of(
        apartments("2-room apartment", "6500", List.of("1", "2", "3"),
            period("2026-12-01", "2027-06-01"), period("2027-06-01", "2027-12-01")),
        apartments("Ground floor", "6200.50", List.of("st. tv"), period("2027-01-01", "2028-01-01")))), TODAY);

    assertEquals(List.of(), errors);
  }

  @Test
  void reportsEveryProblemAtOnce() {
    var bad = new CreateListingDto("APARTMENT", " ", "Desc", "Street", "87", "Horsens", "Sweden", " ", null,
        List.of(apartments("Flat", "0", List.of(), period("2026-11-01", "2026-10-01"))));

    var fields = fields(validator.validate(bad, TODAY));

    assertTrue(fields.containsAll(List.of("title", "postalCode", "country", "universityName", "universityDistanceKm", "units[0].monthlyRent",
        "units[0].periods[0].startDate", "units[0].periods[0].endDate")), fields.toString());
  }

  @Test
  void universityDistanceMustBeFrom0point1To100KmWithOneDecimal() {
    for (var km : List.of("0.1", "2.5", "100", "3.50")) {
      var ok = new CreateListingDto("APARTMENT", "T", "D", "S", "8700", "Horsens", "Denmark", "VIA", new BigDecimal(km),
          List.of(apartments("Flat", "5000", List.of(), period("2027-01-01", "2028-01-01"))));
      assertFalse(fields(validator.validate(ok, TODAY)).contains("universityDistanceKm"), km);
    }
    for (var km : List.of("0", "0.05", "2.55", "100.1", "-1")) {
      var bad = new CreateListingDto("APARTMENT", "T", "D", "S", "8700", "Horsens", "Denmark", "VIA", new BigDecimal(km),
          List.of(apartments("Flat", "5000", List.of(), period("2027-01-01", "2028-01-01"))));
      assertTrue(fields(validator.validate(bad, TODAY)).contains("universityDistanceKm"), km);
    }
  }

  @Test
  void apartmentMustHaveExactlyOneUnit() {
    var errors = validator.validate(listing("APARTMENT", "8700", "DK", List.of(
        apartments("A", "5000", List.of(), period("2027-01-01", "2028-01-01")),
        apartments("B", "5000", List.of(), period("2027-01-01", "2028-01-01")))), TODAY);

    assertEquals(List.of("units"), fields(errors));
  }

  @Test
  void standaloneApartmentIsOneApartment() {
    var unit = new CreateUnitDto("Flat", 45, true, 2, new BigDecimal("6000"), BigDecimal.ZERO, BigDecimal.ZERO,
        3, List.of("1", "2", "3"), List.of(period("2027-01-01", "2028-01-01")));

    var fields = fields(validator.validate(listing("APARTMENT", "8700", "Denmark", List.of(unit)), TODAY));

    assertEquals(List.of("units[0].quantity", "units[0].apartmentNumbers"), fields);
  }

  @Test
  void apartmentNumbersMustMatchQuantity() {
    var unit = new CreateUnitDto("2-room", 45, true, 2, new BigDecimal("6000"), BigDecimal.ZERO, BigDecimal.ZERO,
        4, List.of("1", "2", "3"), List.of(period("2027-01-01", "2028-01-01")));

    var errors = validator.validate(listing("BUILDING", "8700", "Denmark", List.of(unit)), TODAY);

    assertEquals(List.of("units[0].apartmentNumbers"), fields(errors));
    assertTrue(errors.get(0).message().contains("4 in total"));
  }

  @Test
  void apartmentNumbersMustBeUniqueInTheBuilding() {
    var errors = validator.validate(listing("BUILDING", "8700", "Denmark", List.of(
        apartments("2-room", "6000", List.of("1", "2"), period("2027-01-01", "2028-01-01")),
        apartments("3-room", "8000", List.of("3", "2"), period("2027-01-01", "2028-01-01")))), TODAY);

    assertEquals(List.of("units[1].apartmentNumbers"), fields(errors));
    assertTrue(errors.get(0).message().contains("\"2\" is used twice"));
  }

  @Test
  void overlappingPeriodsInSameUnitAreRejected() {
    var errors = validator.validate(listing("BUILDING", "8700", "Denmark", List.of(
        apartments("2-room", "6500", List.of("1"), period("2027-01-01", "2027-07-01"), period("2027-06-01", "2027-12-01")))),
        TODAY);

    assertEquals(List.of("units[0].periods[1]"), fields(errors));
  }

  @Test
  void eachUnitNeedsRoomsAPeriodAndValidAmounts() {
    var unit = new CreateUnitDto("2-room", 0, false, null, new BigDecimal("3500.555"), new BigDecimal("-1"), null,
        1, List.of("1"), List.of());

    var fields = fields(validator.validate(listing("BUILDING", "8700", "Denmark", List.of(unit)), TODAY));

    assertEquals(List.of("units[0].sizeM2", "units[0].numberOfRooms", "units[0].monthlyRent",
        "units[0].fixedUtilities", "units[0].deposit", "units[0].periods"), fields);
  }

  @Test
  void unknownTypeIsReported() {
    var dto = new CreateListingDto("HOUSE", "T", "D", "S", "8700", "Horsens", "Denmark", "VIA", BigDecimal.ONE, List.of());

    var fields = fields(validator.validate(dto, TODAY));

    assertTrue(fields.contains("type"), fields.toString());
  }

  @Test
  void jpegAndPngImagesUpTo2MbAreAccepted() {
    assertEquals(List.of(), validator.validateImage("image/jpeg", 1000));
    assertEquals(List.of(), validator.validateImage("image/png", 2 * 1024 * 1024));
  }

  @Test
  void otherImageTypesAndTooBigImagesAreRefused() {
    assertEquals(1, validator.validateImage("image/gif", 1000).size());
    assertEquals(1, validator.validateImage(null, 1000).size());
    assertEquals(1, validator.validateImage("image/png", 2 * 1024 * 1024 + 1).size());
    assertEquals(1, validator.validateImage("image/png", 0).size());
  }

  @Test
  void editKeepsAnExistingPeriodThatAlreadyStarted() {
    var started = new CreateRentalPeriodDto("2026-09-01", "2027-09-01", 100);
    var edit = new CreateListingDto("APARTMENT", "Nordhavn House", "New description", "Examplevej 1", "8700",
        "Horsens", "Denmark", "VIA", BigDecimal.ONE, List.of(apartments("Flat", "6000", List.of(), started)));

    assertEquals(List.of(), validator.validateEdit(edit, TODAY));
  }

  @Test
  void editStillRefusesANewPeriodInThePast() {
    var edit = listing("APARTMENT", "8700", "Denmark",
        List.of(apartments("Flat", "6000", List.of(), period("2026-09-01", "2027-09-01"))));

    assertEquals(List.of("units[0].periods[0].startDate"), fields(validator.validateEdit(edit, TODAY)));
  }

  @Test
  void createIgnoresAPeriodIdAndStillRefusesThePast() {
    var sneaky = new CreateRentalPeriodDto("2026-09-01", "2027-09-01", 100);

    var fields = fields(validator.validate(listing("APARTMENT", "8700", "Denmark",
        List.of(apartments("Flat", "6000", List.of(), sneaky))), TODAY));

    assertEquals(List.of("units[0].periods[0].startDate"), fields);
  }
}
