package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.AnnouncementRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.grpc.server.port=0")
class ListingEditDatabaseTest {

  @Autowired
  private ListingService listingService;

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private ListingRepository listingRepository;

  @Autowired
  private BuildingAnnouncementService announcementService;

  @Autowired
  private AnnouncementRepository announcementRepository;

  private final List<Integer> createdIds = new ArrayList<>();

  @AfterEach
  void deleteCreatedListings() {
    createdIds.forEach(listingRepository::deleteById);
  }

  private int landlordId() {
    return accountRepository.findByEmailIgnoreCase("landlord@example.test").orElseThrow().getId();
  }

  private ListingRecord create(int landlordId, ListingRecord draft) {
    var created = listingService.createListing(landlordId, draft);
    createdIds.add(created.id());
    return created;
  }

  @Test
  void editAddsKeepsAndDeletesUnitsThenDeleteRemovesTheListing() {
    var landlordId = landlordId();
    var start = LocalDate.now().plusMonths(1);
    var created = create(landlordId, new ListingRecord(0, 0, "BUILDING", "Test edited building",
        "Created by ListingEditDatabaseTest", "Testvej 3", "8700", "Horsens", "VIA", 1.0, List.of(
            unit(0, "2-room", "1", period(0, start)),
            unit(0, "Studio", "2", period(0, start))), List.of()));
    var twoRoom = created.units().get(0);

    var edited = listingService.updateListing(landlordId, new ListingRecord(created.id(), 0, "BUILDING",
        "Test edited building (renovated)", "Edited", "Testvej 3", "8700", "Horsens", "VIA", 1.0, List.of(
            unit(twoRoom.id(), "Bigger 2-room", "1", twoRoom.periods().get(0), period(0, start.plusYears(1))),
            unit(0, "Penthouse", "3", period(0, start))), List.of())).listing();

    assertEquals("Test edited building (renovated)", edited.title());
    assertEquals(List.of("Bigger 2-room", "Penthouse"), edited.units().stream().map(UnitRecord::name).toList());
    assertEquals(twoRoom.id(), edited.units().get(0).id());
    assertEquals(2, edited.units().get(0).periods().size());
    var penthouse = edited.units().get(1);
    assertTrue(penthouse.id() > 0);
    assertTrue(penthouse.periods().get(0).id() > 0);
    assertEquals(2, listingRepository.findById(created.id()).orElseThrow().getUnits().size());

    var moved = period(penthouse.periods().get(0).id(), start.plusMonths(2));
    var again = listingService.updateListing(landlordId, new ListingRecord(created.id(), 0, "BUILDING",
        edited.title(), "Edited twice", "Testvej 3", "8700", "Horsens", "VIA", 1.0, List.of(
            unit(twoRoom.id(), "Bigger 2-room", "1", twoRoom.periods().get(0)),
            unit(penthouse.id(), "Penthouse", "3", moved)), List.of())).listing();

    assertEquals(1, again.units().get(0).periods().size());
    assertEquals(start.plusMonths(2), again.units().get(1).periods().get(0).startDate());

    listingService.deleteListing(landlordId, created.id());

    assertTrue(listingRepository.findById(created.id()).isEmpty());
    assertNull(listingService.getListingById(created.id()));
    assertTrue(listingService.getListings().stream().noneMatch(listing -> listing.id() == created.id()));
    assertTrue(listingService.getLandlordListings(landlordId).stream().noneMatch(listing -> listing.id() == created.id()));
    assertThrows(ListingNotFoundException.class, () -> listingService.deleteListing(landlordId, created.id()));
  }

  @Test
  void editWithAForeignUnitIdChangesNothing() {
    var landlordId = landlordId();
    var start = LocalDate.now().plusMonths(1);
    var created = create(landlordId, new ListingRecord(0, 0, "BUILDING", "Test rejected edit",
        "Created by ListingEditDatabaseTest", "Testvej 4", "8700", "Horsens", "VIA", 1.0, List.of(unit(0, "Studio", "1", period(0, start))), List.of()));

    var draft = new ListingRecord(created.id(), 0, "BUILDING", "Should not be saved", "Edited", "Testvej 4", "8700", "Horsens", "VIA", 1.0,
        List.of(unit(0, "New unit", "2", period(0, start)), unit(Integer.MAX_VALUE, "Foreign", "3", period(0, start))), List.of());
    assertThrows(IllegalArgumentException.class, () -> listingService.updateListing(landlordId, draft));

    var reread = listingService.getListingById(created.id());
    assertEquals("Test rejected edit", reread.title());
    assertEquals(created.units(), reread.units());
  }

  @Test
  @Transactional
  void deletingABuildingAlsoDeletesItsPublishedAnnouncements() {
    var landlordId = landlordId();
    var start = LocalDate.now().plusMonths(1);
    var building = listingService.createListing(landlordId, new ListingRecord(0, 0, "BUILDING",
        "Building with an announcement", "Test listing", "Testvej 6", "8700", "Horsens", "VIA", 1.0,
        List.of(unit(0, "Studio", "1", period(0, start))), List.of()));
    var notice = announcementService.publish(landlordId, building.id(), "Water outage", "Starts at noon.");
    assertNotNull(notice.createdAt());
    assertTrue(announcementService.getForLandlord(landlordId).stream().anyMatch(a -> a.id() == notice.id()));

    listingService.deleteListing(landlordId, building.id());
    listingRepository.flush();

    assertFalse(announcementRepository.existsById(notice.id()));
    assertFalse(listingRepository.existsById(building.id()));
  }

  private static UnitRecord unit(int id, String name, String number, RentalPeriodRecord... periods) {
    return new UnitRecord(id, name, 50, false, 2, 650000, 40000, 1800000, 1, List.of(number), List.of(periods));
  }

  private static RentalPeriodRecord period(int id, LocalDate start) {
    return new RentalPeriodRecord(id, start, start.plusMonths(6));
  }
}
