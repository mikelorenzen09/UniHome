package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Uses the example accounts from database/unihome-eer.sql. Each test saves a listing it created itself,
// because the example tenant already has saved listings from the script.
@SpringBootTest(properties = "spring.grpc.server.port=0")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SavedListingTest {

  @Autowired
  private ListingService listingService;

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private SavedListingRepository savedListingRepository;

  @Autowired
  private ListingRepository listingRepository;

  private int tenantId;
  private int landlordId;
  private int listingId;

  // One listing for all tests, withdrawn afterwards so it doesn't show on the public pages
  @BeforeAll
  void createListing() {
    tenantId = accountRepository.findByEmailIgnoreCase("tenant@example.test").orElseThrow().getId();
    landlordId = accountRepository.findByEmailIgnoreCase("landlord@example.test").orElseThrow().getId();
    var start = LocalDate.now().plusMonths(1);
    var unit = new UnitRecord(0, "Entire apartment", 30, true, 1, 400000, 40000, 400000, 1, List.of(),
        List.of(new RentalPeriodRecord(0, start, start.plusYears(1))));
    listingId = listingService.createListing(landlordId, new ListingRecord(0, 0, "APARTMENT", "Test saved apartment",
        "Created by SavedListingTest", "Testvej 2", "8700", "Horsens", List.of(unit), List.of())).id();
  }

  @AfterEach
  void unsave() {
    listingService.unsaveListing(tenantId, listingId);
  }

  @AfterAll
  void withdrawListing() {
    var listing = listingRepository.findById(listingId).orElseThrow();
    listing.setStatus("WITHDRAWN");
    listingRepository.save(listing);
  }

  private List<Integer> savedIds() {
    return listingService.getSavedListings(tenantId).stream().map(ListingRecord::id).toList();
  }

  @Test
  void savedListingAppearsFirstInSavedListings() {
    assertTrue(listingService.saveListing(tenantId, listingId));

    assertEquals(listingId, savedIds().get(0), "newest save comes first");
  }

  @Test
  void savingTwiceKeepsOneSave() {
    listingService.saveListing(tenantId, listingId);
    listingService.saveListing(tenantId, listingId);

    assertEquals(1, savedIds().stream().filter(id -> id == listingId).count());
    assertTrue(savedListingRepository.existsByTenantIdAndListingIdAndUnitIdIsNull(tenantId, listingId));
  }

  @Test
  void unsavedListingDisappears() {
    listingService.saveListing(tenantId, listingId);

    listingService.unsaveListing(tenantId, listingId);

    assertFalse(savedIds().contains(listingId));
  }

  @Test
  void unknownListingIsNotSaved() {
    assertFalse(listingService.saveListing(tenantId, -1));
  }

  @Test
  void landlordCannotSaveOrReadSavedListings() {
    assertThrows(NotATenantException.class, () -> listingService.saveListing(landlordId, listingId));
    assertThrows(NotATenantException.class, () -> listingService.getSavedListings(landlordId));
  }
}
