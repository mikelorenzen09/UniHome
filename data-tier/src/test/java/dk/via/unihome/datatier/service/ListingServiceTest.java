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
        "Testvej 1", "8700", "Horsens", units);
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

    var first = listingService.getListingsPage(1, 2);
    var second = listingService.getListingsPage(2, 2);

    assertEquals(newest.id(), first.listings().get(0).id(), "page 1 starts with the newest listing");
    assertEquals(2, first.listings().size());
    assertEquals(published, first.totalCount());
    assertEquals((int) Math.ceil(published / 2.0), first.totalPages());
    assertTrue(second.listings().get(0).id() < first.listings().get(1).id(), "page 2 continues where page 1 ended");
  }

  @Test
  void invalidPageIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> listingService.getListingsPage(0, 12));
    assertThrows(IllegalArgumentException.class, () -> listingService.getListingsPage(1, 0));
  }

  @Test
  void tenantCannotGetLandlordListings() {
    int tenantId = accountId("tenant@example.test");

    assertThrows(NotALandlordException.class, () -> listingService.getLandlordListings(tenantId));
  }
}
