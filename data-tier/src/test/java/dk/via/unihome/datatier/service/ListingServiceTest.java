package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Uses the example accounts and listings from database/unihome-eer.sql
@SpringBootTest(properties = "spring.grpc.server.port=0")
class ListingServiceTest {

  @Autowired
  private ListingService listingService;

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private ListingRepository listingRepository;

  private int accountId(String email) {
    return accountRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
  }

  private static UnitRecord unit(String name, long rentOre, List<String> numbers, LocalDate start, LocalDate end) {
    return new UnitRecord(0, name, 20, true, 2, rentOre, 40000, rentOre, Math.max(1, numbers.size()), numbers,
        List.of(new RentalPeriodRecord(0, start, end)));
  }

  private static ListingRecord draft(String type, String title, List<UnitRecord> units) {
    return new ListingRecord(0, 0, type, title, "Created by ListingServiceTest",
        "Testvej 1", "8700", "Horsens", units, List.of());
  }

  @Test
  void createdApartmentCanBeFoundById() {
    var start = LocalDate.now().plusMonths(1);
    var created = listingService.createListing(accountId("landlord@example.test"),
        draft("APARTMENT", "Test apartment", List.of(unit("Entire apartment", 650050, List.of(), start, start.plusYears(1)))));

    var found = listingService.getListingById(created.id());

    assertNotNull(found);
    assertEquals("Test apartment", found.title());
    assertEquals("APARTMENT", found.type());
    assertEquals(1, found.units().size());
    assertEquals(650050, found.units().get(0).monthlyRentOre(), "6500.50 DKK survives the round trip");
    assertEquals(start, found.units().get(0).periods().get(0).startDate());
  }

  @Test
  void createdBuildingKeepsApartmentTypesWithQuantityAndNumbers() {
    var start = LocalDate.now().plusMonths(2);
    var created = listingService.createListing(accountId("landlord@example.test"),
        draft("BUILDING", "Test building", List.of(
            unit("2-room apartment", 650000, List.of("1", "2", "3"), start, start.plusMonths(6)),
            unit("Ground floor", 600000, List.of("st. tv"), start.plusMonths(1), start.plusYears(1)))));

    var found = listingService.getListingById(created.id());

    assertEquals(2, found.units().size());
    assertEquals(3, found.units().get(0).quantity());
    assertEquals(List.of("1", "2", "3"), found.units().get(0).apartmentNumbers());
    assertEquals(List.of("st. tv"), found.units().get(1).apartmentNumbers());
    assertEquals(start.plusMonths(1), found.units().get(1).periods().get(0).startDate());
  }

  @Test
  void createdListingAppearsInAllListings() {
    var start = LocalDate.now().plusMonths(1);
    var created = listingService.createListing(accountId("landlord@example.test"),
        draft("APARTMENT", "Test flat", List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1)))));

    assertTrue(listingService.getListings().stream().anyMatch(listing -> listing.id() == created.id()));
  }

  @Test
  void tenantCannotCreateListingAndNothingIsSaved() {
    long before = listingRepository.count();
    var start = LocalDate.now().plusMonths(1);
    var draft = draft("APARTMENT", "Should not exist",
        List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1))));

    assertThrows(NotALandlordException.class,
        () -> listingService.createListing(accountId("tenant@example.test"), draft));
    assertThrows(NotALandlordException.class,
        () -> listingService.createListing(-1, draft));
    assertEquals(before, listingRepository.count());
  }

  @Test
  void exampleBuildingFromSqlScriptIsThere() {
    var building = listingService.getListings().stream()
        .filter(listing -> listing.title().equals("Example Student Building"))
        .findFirst().orElseThrow();

    assertEquals("BUILDING", building.type());
    assertEquals(2, building.units().size());
  }

  @Test
  void unknownIdReturnsNull() {
    assertNull(listingService.getListingById(-1));
  }

  @Test
  void landlordSeesOnlyTheirOwnListingsNewestFirst() {
    int landlordId = accountId("landlord@example.test");
    var start = LocalDate.now().plusMonths(1);
    var created = listingService.createListing(landlordId,
        draft("APARTMENT", "Test own listing", List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1)))));

    var mine = listingService.getLandlordListings(landlordId);

    assertEquals(created.id(), mine.get(0).id(), "the newest listing comes first");
    assertTrue(mine.stream().allMatch(listing -> listing.landlordId() == landlordId));
  }

  @Test
  void pagesAreNewestFirstAndCountAllPublishedListings() {
    int landlordId = accountId("landlord@example.test");
    var start = LocalDate.now().plusMonths(1);
    ListingRecord newest = null;
    for (int i = 0; i < 3; i++) {
      newest = listingService.createListing(landlordId,
          draft("APARTMENT", "Test page " + i, List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1)))));
    }
    long published = listingService.getListings().size();

    var first = listingService.getListingsPage(1, 2, "", 0, null);
    var second = listingService.getListingsPage(2, 2, "", 0, null);

    assertEquals(newest.id(), first.listings().get(0).id(), "page 1 starts with the newest listing");
    assertEquals(2, first.listings().size());
    assertEquals(published, first.totalCount());
    assertEquals((int) Math.ceil(published / 2.0), first.totalPages());
    assertTrue(second.listings().get(0).id() < first.listings().get(1).id(), "page 2 continues where page 1 ended");
  }

  @Test
  void invalidPageIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> listingService.getListingsPage(0, 12, "", 0, null));
    assertThrows(IllegalArgumentException.class, () -> listingService.getListingsPage(1, 0, "", 0, null));
    assertThrows(IllegalArgumentException.class, () -> listingService.getListingsPage(1, 12, "x".repeat(101), 0, null));
    assertThrows(IllegalArgumentException.class, () -> listingService.getListingsPage(1, 12, "", -1, null));
  }

  @Test
  void citySearchMatchesPartOfTheNameIgnoringLetterCase() {
    var start = LocalDate.now().plusMonths(1);
    var inTestCity = new ListingRecord(0, 0, "APARTMENT", "Test city search", "Created by ListingServiceTest",
        "Testvej 1", "9999", "Testby Øst", List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1))), List.of());
    var created = listingService.createListing(accountId("landlord@example.test"), inTestCity);

    var page = listingService.getListingsPage(1, 100, "  TESTBY ø ", 0, null);

    assertTrue(page.listings().stream().anyMatch(listing -> listing.id() == created.id()));
    assertTrue(page.listings().stream().allMatch(listing -> listing.city().toLowerCase().contains("testby ø")));
    assertEquals(page.listings().size(), page.totalCount());
  }

  @Test
  void priceAndMoveInDateMustMatchTheSameApartmentType() {
    var start = LocalDate.now().plusMonths(1);
    var later = start.plusYears(1);
    // monthly total = rent + 400 DKK utilities: 4400 from next month, 8400 from a year later
    var listing = new ListingRecord(0, 0, "BUILDING", "Test filter", "Created by ListingServiceTest",
        "Testvej 1", "9999", "Filterby", List.of(
            unit("Cheap", 400000, List.of("1"), start, later),
            unit("Expensive", 800000, List.of("2"), later, later.plusYears(1))), List.of());
    int id = listingService.createListing(accountId("landlord@example.test"), listing).id();

    assertTrue(isFound(id, 440000, null), "the price includes utilities, and the limit itself is included");
    assertFalse(isFound(id, 439999, null));
    assertTrue(isFound(id, 0, start), "the first day of a period");
    assertFalse(isFound(id, 0, start.minusDays(1)));
    assertTrue(isFound(id, 440000, start.plusMonths(2)));
    assertFalse(isFound(id, 440000, later), "only the expensive type is free then");
    assertTrue(isFound(id, 840000, later));
    assertFalse(isFound(id, 0, later.plusYears(1)), "the last period has ended");
  }

  private boolean isFound(int listingId, long maxPriceOre, LocalDate moveIn) {
    return listingService.getListingsPage(1, 100, "filterBY", maxPriceOre, moveIn).listings().stream()
        .anyMatch(listing -> listing.id() == listingId);
  }

  @Test
  void citiesAreListedOnceAndSorted() {
    var cities = listingService.getCities();

    var lowerCase = cities.stream().map(String::toLowerCase).toList();
    assertEquals(lowerCase.stream().distinct().count(), cities.size(), "each city once, whatever its letter case");
    assertEquals(cities.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), cities);
    assertTrue(cities.contains("Horsens"), "the example listings are in Horsens");
  }

  @Test
  void tenantCannotGetLandlordListings() {
    int tenantId = accountId("tenant@example.test");

    assertThrows(NotALandlordException.class, () -> listingService.getLandlordListings(tenantId));
  }

  @Test
  void addedImagesCanBeReadBackWithTheMainImageFirst() {
    int landlordId = accountId("landlord@example.test");
    var start = LocalDate.now().plusMonths(1);
    var created = listingService.createListing(landlordId,
        draft("APARTMENT", "Test listing with images", List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1)))));

    var other = listingService.addImage(landlordId, created.id(), "image/png", new byte[]{1, 2, 3}, false);
    var main = listingService.addImage(landlordId, created.id(), "image/jpeg", new byte[]{4, 5}, true);

    assertEquals(List.of(main.id(), other.id()), listingService.getListingById(created.id()).imageIds());
    var found = listingService.getImage(created.id(), other.id());
    assertEquals("image/png", found.contentType());
    assertArrayEquals(new byte[]{1, 2, 3}, found.data());
    assertNull(listingService.getImage(created.id(), -1));
  }

  @Test
  void onlyTheListingsLandlordCanAddImages() {
    var exampleListing = listingService.getListings().stream()
        .filter(listing -> listing.title().equals("Example Apartment"))
        .findFirst().orElseThrow();

    assertThrows(NotALandlordException.class, () -> listingService.addImage(accountId("tenant@example.test"),
        exampleListing.id(), "image/png", new byte[]{1}, true));
    assertNull(listingService.addImage(accountId("landlord@example.test"), -1, "image/png", new byte[]{1}, true));
  }

  @Test
  void newMainImageReplacesTheOldMain() {
    int landlordId = accountId("landlord@example.test");
    var start = LocalDate.now().plusMonths(1);
    var created = listingService.createListing(landlordId,
        draft("APARTMENT", "Test new main image", List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1)))));

    var oldMain = listingService.addImage(landlordId, created.id(), "image/png", new byte[]{1}, true);
    var newMain = listingService.addImage(landlordId, created.id(), "image/png", new byte[]{2}, true);

    var found = listingService.getListingById(created.id());
    assertEquals(newMain.id(), found.mainImageId());
    assertEquals(List.of(newMain.id(), oldMain.id()), found.imageIds());
    assertFalse(listingService.getImage(created.id(), oldMain.id()).main());
  }

  @Test
  void deletedImageIsGoneFromTheListing() {
    int landlordId = accountId("landlord@example.test");
    var start = LocalDate.now().plusMonths(1);
    var created = listingService.createListing(landlordId,
        draft("APARTMENT", "Test delete image", List.of(unit("Entire apartment", 500000, List.of(), start, start.plusYears(1)))));
    var main = listingService.addImage(landlordId, created.id(), "image/png", new byte[]{1}, true);
    var other = listingService.addImage(landlordId, created.id(), "image/png", new byte[]{2}, false);

    assertThrows(NotALandlordException.class,
        () -> listingService.deleteImage(accountId("tenant@example.test"), created.id(), other.id()));
    assertTrue(listingService.deleteImage(landlordId, created.id(), main.id()));
    assertFalse(listingService.deleteImage(landlordId, created.id(), main.id()));

    var found = listingService.getListingById(created.id());
    assertEquals(List.of(other.id()), found.imageIds());
    assertEquals(0, found.mainImageId());
  }
}
