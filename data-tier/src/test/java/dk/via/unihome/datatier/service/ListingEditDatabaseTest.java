package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.grpc.server.port=0")
class ListingEditDatabaseTest {

  @Autowired
  private ListingService listingService;

  @Autowired
  private AccountRepository accountRepository;

  @Test
  void editAddsKeepsAndWithdrawsUnitsThenDeleteHidesTheListing() {
    var landlordId = accountRepository.findByEmailIgnoreCase("landlord@example.test").orElseThrow().getId();
    var start = LocalDate.now().plusMonths(1);
    var created = listingService.createListing(landlordId, new ListingRecord(0, 0, "BUILDING", "Test edited building",
        "Created by ListingEditDatabaseTest", "Testvej 3", "8700", "Horsens", List.of(
            unit(0, "2-room", "1", period(0, start)),
            unit(0, "Studio", "2", period(0, start)))));
    var twoRoom = created.units().get(0);

    var edited = listingService.updateListing(landlordId, new ListingRecord(created.id(), 0, "BUILDING",
        "Test edited building (renovated)", "Edited", "Testvej 3", "8700", "Horsens", List.of(
            unit(twoRoom.id(), "Bigger 2-room", "1", twoRoom.periods().get(0), period(0, start.plusYears(1))),
            unit(0, "Penthouse", "3", period(0, start)))));

    assertEquals("Test edited building (renovated)", edited.title());
    assertEquals(List.of("Bigger 2-room", "Penthouse"), edited.units().stream().map(UnitRecord::name).toList());
    assertEquals(twoRoom.id(), edited.units().get(0).id());
    assertEquals(2, edited.units().get(0).periods().size());
    var penthouse = edited.units().get(1);
    assertTrue(penthouse.id() > 0);
    assertTrue(penthouse.periods().get(0).id() > 0);

    var moved = period(penthouse.periods().get(0).id(), start.plusMonths(2));
    var again = listingService.updateListing(landlordId, new ListingRecord(created.id(), 0, "BUILDING",
        edited.title(), "Edited twice", "Testvej 3", "8700", "Horsens", List.of(
            unit(twoRoom.id(), "Bigger 2-room", "1", twoRoom.periods().get(0)),
            unit(penthouse.id(), "Penthouse", "3", moved))));

    assertEquals(1, again.units().get(0).periods().size());
    assertEquals(start.plusMonths(2), again.units().get(1).periods().get(0).startDate());

    listingService.withdrawListing(landlordId, created.id());

    assertNull(listingService.getListingById(created.id()));
    assertTrue(listingService.getListings().stream().noneMatch(listing -> listing.id() == created.id()));
    assertTrue(listingService.getLandlordListings(landlordId).stream().noneMatch(listing -> listing.id() == created.id()));
    assertThrows(ListingNotFoundException.class, () -> listingService.withdrawListing(landlordId, created.id()));
  }

  private static UnitRecord unit(int id, String name, String number, RentalPeriodRecord... periods) {
    return new UnitRecord(id, name, 50, false, 2, 650000, 40000, 1800000, 1, List.of(number), List.of(periods));
  }

  private static RentalPeriodRecord period(int id, LocalDate start) {
    return new RentalPeriodRecord(id, start, start.plusMonths(6));
  }
}
