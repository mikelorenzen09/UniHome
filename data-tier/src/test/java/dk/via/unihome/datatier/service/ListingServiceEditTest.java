package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.model.LeaseEntity;
import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodEntity;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.UnitEntity;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.LeaseRepository;
import dk.via.unihome.datatier.repository.ListingImageRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ListingServiceEditTest {

  private static final int LANDLORD = 2;

  private final ListingRepository listings = mock(ListingRepository.class);
  private final AccountRepository accounts = mock(AccountRepository.class);
  private final SavedListingRepository saved = mock(SavedListingRepository.class);
  private final ListingImageRepository images = mock(ListingImageRepository.class);
  private final LeaseRepository leases = mock(LeaseRepository.class);
  private final ListingService service = new ListingService(listings, accounts, saved, images, leases);

  private ListingEntity building;
  private UnitEntity twoRoom;
  private UnitEntity studio;

  @BeforeEach
  void setUp() {
    account(LANDLORD, "LANDLORD");
    account(3, "LANDLORD");

    building = new ListingEntity();
    building.setId(5);
    building.setLandlordId(LANDLORD);
    building.setListingType("BUILDING");
    building.setTitle("Old title");
    building.setStatus("PUBLISHED");
    twoRoom = unit(10, "2-room", period(100, "2027-01-01", "2027-07-01"));
    studio = unit(11, "Studio", period(101, "2027-01-01", "2027-07-01"));
    building.addUnit(twoRoom);
    building.addUnit(studio);

    when(listings.findByIdAndStatus(5, "PUBLISHED")).thenReturn(Optional.of(building));
    when(listings.saveAndFlush(any(ListingEntity.class))).thenAnswer(call -> assignIds(call.getArgument(0)));
  }

  private static ListingEntity assignIds(ListingEntity listing) {
    var next = new int[]{1000};
    for (var unit : listing.getUnits()) {
      if (unit.getId() == null) unit.setId(next[0]++);
      for (var period : unit.getPeriods()) {
        if (period.getId() == null) period.setId(next[0]++);
      }
    }
    return listing;
  }

  @Test
  void landlordChangesDetailsKeepsOneTypeAndAddsAnother() {
    var draft = listing(5, "BUILDING", "New title",
        unitRecord(10, "Bigger 2-room", periodRecord(100, "2027-02-01", "2027-08-01")),
        unitRecord(0, "Penthouse", periodRecord(0, "2027-03-01", "2027-09-01")));

    var result = service.updateListing(LANDLORD, draft);

    assertEquals("New title", building.getTitle());
    assertEquals("Bigger 2-room", twoRoom.getName());
    assertEquals(LocalDate.parse("2027-02-01"), twoRoom.getPeriods().iterator().next().getStartDate());
    assertEquals("WITHDRAWN", studio.getStatus());
    assertEquals(3, building.getUnits().size());
    assertEquals(List.of("Bigger 2-room", "Penthouse"), result.units().stream().map(UnitRecord::name).toList());
  }

  @Test
  void periodLeftOutIsWithdrawn() {
    var draft = listing(5, "BUILDING", "Old title",
        unitRecord(10, "2-room", periodRecord(0, "2028-01-01", "2028-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    service.updateListing(LANDLORD, draft);

    var periods = twoRoom.getPeriods().stream().map(RentalPeriodEntity::getStatus).toList();
    assertTrue(periods.contains("WITHDRAWN"));
    assertTrue(periods.contains("OFFERED"));
  }

  @Test
  void anotherLandlordCannotEditOrDelete() {
    var draft = listing(5, "BUILDING", "Taken over", unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")));

    assertThrows(ListingNotFoundException.class, () -> service.updateListing(3, draft));
    assertThrows(ListingNotFoundException.class, () -> service.withdrawListing(3, 5));

    assertEquals("Old title", building.getTitle());
    assertEquals("PUBLISHED", building.getStatus());
    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void tenantCannotEdit() {
    account(7, "TENANT");

    assertThrows(NotALandlordException.class, () -> service.withdrawListing(7, 5));

    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void typeCannotChange() {
    var draft = listing(5, "APARTMENT", "Old title", unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")));

    assertThrows(IllegalArgumentException.class, () -> service.updateListing(LANDLORD, draft));
    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void unitOfAnotherListingIsRefused() {
    var draft = listing(5, "BUILDING", "Old title", unitRecord(999, "Not mine", periodRecord(0, "2027-01-01", "2027-07-01")));

    assertThrows(IllegalArgumentException.class, () -> service.updateListing(LANDLORD, draft));
    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void deleteWithdrawsTheListing() {
    service.withdrawListing(LANDLORD, 5);

    assertEquals("WITHDRAWN", building.getStatus());
    verify(listings).saveAndFlush(building);
  }

  @Test
  void myListingsOnlyShowsPublishedListings() {
    when(listings.findByLandlordIdAndStatusOrderByIdDesc(LANDLORD, "PUBLISHED")).thenReturn(List.of(building));

    assertEquals(1, service.getLandlordListings(LANDLORD).size());
    verify(listings).findByLandlordIdAndStatusOrderByIdDesc(LANDLORD, "PUBLISHED");
  }

  @Test
  void rentedPeriodCannotBeChanged() {
    rented(100, "10");
    var draft = listing(5, "BUILDING", "Old title",
        unitRecord(10, "2-room", periodRecord(100, "2027-03-01", "2027-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    assertThrows(AlreadyRentedException.class, () -> service.updateListing(LANDLORD, draft));
    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void rentedPeriodCannotBeRemoved() {
    rented(100, "10");
    var draft = listing(5, "BUILDING", "Old title",
        unitRecord(10, "2-room", periodRecord(0, "2028-01-01", "2028-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    assertThrows(AlreadyRentedException.class, () -> service.updateListing(LANDLORD, draft));
    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void rentedApartmentNumberCannotBeRemoved() {
    rented(100, "10");
    var draft = listing(5, "BUILDING", "Old title",
        new UnitRecord(10, "2-room", 50, false, 2, 650000, 40000, 1800000, 1, List.of("99"),
            List.of(periodRecord(100, "2027-01-01", "2027-07-01"))),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    assertThrows(AlreadyRentedException.class, () -> service.updateListing(LANDLORD, draft));
    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void listingWithRentedPeriodCanStillBeEdited() {
    rented(100, "10");
    var draft = listing(5, "BUILDING", "New title",
        unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    service.updateListing(LANDLORD, draft);

    assertEquals("New title", building.getTitle());
  }

  private void rented(int periodId, String apartmentNumber) {
    var lease = new LeaseEntity();
    lease.setPeriodId(periodId);
    lease.setApartmentNumber(apartmentNumber);
    lease.setStartDate(LocalDate.parse("2027-01-01"));
    lease.setEndDate(LocalDate.parse("2027-07-01"));
    when(leases.findByListingId(5)).thenReturn(List.of(lease));
  }

  private void account(int id, String role) {
    var account = new AccountEntity();
    account.setId(id);
    account.setRole(role);
    when(accounts.findById(id)).thenReturn(Optional.of(account));
  }

  private static UnitEntity unit(int id, String name, RentalPeriodEntity period) {
    var unit = new UnitEntity();
    unit.setId(id);
    unit.setName(name);
    unit.setSize(45);
    unit.setNumberOfRooms(2);
    unit.setMonthlyRent(new BigDecimal("6000.00"));
    unit.setFixedUtilities(new BigDecimal("400.00"));
    unit.setDeposit(new BigDecimal("18000.00"));
    unit.setQuantity(1);
    unit.setApartmentNumbers(String.valueOf(id));
    unit.setStatus("PUBLISHED");
    unit.addPeriod(period);
    return unit;
  }

  private static RentalPeriodEntity period(int id, String start, String end) {
    var period = new RentalPeriodEntity();
    period.setId(id);
    period.setStartDate(LocalDate.parse(start));
    period.setEndDate(LocalDate.parse(end));
    period.setStatus("OFFERED");
    return period;
  }

  private static ListingRecord listing(int id, String type, String title, UnitRecord... units) {
    return new ListingRecord(id, 0, type, title, "Description", "Examplevej 1", "8700", "Horsens", List.of(units), List.of());
  }

  private static UnitRecord unitRecord(int id, String name, RentalPeriodRecord period) {
    return new UnitRecord(id, name, 50, false, 2, 650000, 40000, 1800000, 1, List.of(String.valueOf(id)), List.of(period));
  }

  private static RentalPeriodRecord periodRecord(int id, String start, String end) {
    return new RentalPeriodRecord(id, LocalDate.parse(start), LocalDate.parse(end));
  }
}
