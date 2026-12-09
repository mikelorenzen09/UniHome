package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.model.LeaseEntity;
import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.NotificationEntity;
import dk.via.unihome.datatier.model.RentalPeriodEntity;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.SavedListingEntity;
import dk.via.unihome.datatier.model.UnitEntity;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.AnnouncementRepository;
import dk.via.unihome.datatier.repository.InvoiceRepository;
import dk.via.unihome.datatier.repository.LeaseRepository;
import dk.via.unihome.datatier.repository.ListingImageRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import dk.via.unihome.datatier.repository.MessageRepository;
import dk.via.unihome.datatier.repository.NotificationRepository;
import dk.via.unihome.datatier.repository.RentalPeriodRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import dk.via.unihome.datatier.repository.UnitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class ListingServiceEditTest {

  private static final int LANDLORD = 2;

  private final ListingRepository listings = mock(ListingRepository.class);
  private final AccountRepository accounts = mock(AccountRepository.class);
  private final SavedListingRepository saved = mock(SavedListingRepository.class);
  private final ListingImageRepository images = mock(ListingImageRepository.class);
  private final LeaseRepository leases = mock(LeaseRepository.class);
  private final MessageRepository messages = mock(MessageRepository.class);
  private final InvoiceRepository invoices = mock(InvoiceRepository.class);
  private final AnnouncementRepository announcements = mock(AnnouncementRepository.class);
  private final UnitRepository units = mock(UnitRepository.class);
  private final RentalPeriodRepository periods = mock(RentalPeriodRepository.class);
  private final NotificationRepository notifications = mock(NotificationRepository.class);
  private final ListingService service = new ListingService(listings, accounts, saved, images, leases, messages,
      invoices, announcements, units, periods, notifications, new NotificationService(notifications, units, saved));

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
    building.setUniversityName("AU Herning");
    building.setUniversityDistanceKm(new BigDecimal("2.5"));
    building.setStatus("AVAILABLE");
    twoRoom = unit(10, "2-room", period(100, "2027-01-01", "2027-07-01"));
    studio = unit(11, "Studio", period(101, "2027-01-01", "2027-07-01"));
    building.addUnit(twoRoom);
    building.addUnit(studio);

    when(listings.findByIdAndStatusNot(5, "WITHDRAWN")).thenReturn(Optional.of(building));
    when(listings.findOwnedListingForUpdate(LANDLORD, 5)).thenReturn(Optional.of(building));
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

    var result = service.updateListing(LANDLORD, draft).listing();

    assertEquals("New title", building.getTitle());
    assertEquals("VIA", building.getUniversityName());
    assertEquals(new BigDecimal("1.0"), building.getUniversityDistanceKm());
    assertEquals("Bigger 2-room", twoRoom.getName());
    assertEquals(LocalDate.parse("2027-02-01"), twoRoom.getPeriods().iterator().next().getStartDate());
    assertFalse(building.getUnits().contains(studio));
    verify(units).deleteAll(List.of(studio));
    assertEquals(List.of("Bigger 2-room", "Penthouse"), result.units().stream().map(UnitRecord::name).toList());
    verify(saved).deleteByUnitIdIn(List.of(11));
    verify(notifications).deleteByUnitIdIn(List.of(11));
    verify(leases).findByPeriodIdIn(List.of(101));
  }

  @Test
  void periodLeftOutIsDeleted() {
    var draft = listing(5, "BUILDING", "Old title",
        unitRecord(10, "2-room", periodRecord(0, "2028-01-01", "2028-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    service.updateListing(LANDLORD, draft);

    assertEquals(1, twoRoom.getPeriods().size());
    assertEquals(LocalDate.parse("2028-01-01"), twoRoom.getPeriods().iterator().next().getStartDate());
    verify(leases).findByPeriodIdIn(List.of(100));
    verify(periods).deleteAll(argThat((List<RentalPeriodEntity> deleted) ->
        deleted.size() == 1 && deleted.get(0).getId() == 100));
    verify(saved, never()).deleteByUnitIdIn(any());
  }

  @Test
  void anotherLandlordCannotEditOrDelete() {
    var draft = listing(5, "BUILDING", "Taken over", unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")));

    assertThrows(ListingNotFoundException.class, () -> service.updateListing(3, draft));
    assertThrows(ListingNotFoundException.class, () -> service.deleteListing(3, 5));

    assertEquals("Old title", building.getTitle());
    verify(listings, never()).saveAndFlush(any());
    verify(listings, never()).delete(any());
  }

  @Test
  void tenantCannotEdit() {
    account(7, "TENANT");

    assertThrows(NotALandlordException.class, () -> service.deleteListing(7, 5));

    verify(listings, never()).delete(any());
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
  void deleteRemovesTheListingAndWhatPointsAtIt() {
    service.deleteListing(LANDLORD, 5);

    verify(saved).deleteByListingId(5);
    verify(notifications).deleteByUnitIdIn(argThat(ids -> ids.containsAll(List.of(10, 11)) && ids.size() == 2));
    verify(announcements).deleteByListingId(5);
    verify(listings).delete(building);
  }

  @Test
  void rentedListingCannotBeDeleted() {
    leaseEnding(LocalDate.now().plusMonths(3));

    var e = assertThrows(AlreadyRentedException.class, () -> service.deleteListing(LANDLORD, 5));
    assertTrue(e.getMessage().contains("rented until"));
    verify(listings, never()).delete(any());
  }

  @Test
  void deletingAListingAlsoDeletesItsEndedLeases() {
    var ended = leaseEnding(LocalDate.now().minusDays(1));
    ended.setId(40);
    when(leases.findByPeriodIdIn(List.of(100, 101))).thenReturn(List.of(ended));

    service.deleteListing(LANDLORD, 5);

    verify(messages).deleteByLeaseIdIn(List.of(40));
    verify(invoices).deleteByLeaseIdIn(List.of(40));
    verify(leases).deleteAll(List.of(ended));
    verify(listings).delete(building);
  }

  @Test
  void myListingsLeavesOutWithdrawnListings() {
    when(listings.findByLandlordIdAndStatusNotOrderByIdDesc(LANDLORD, "WITHDRAWN")).thenReturn(List.of(building));

    assertEquals(1, service.getLandlordListings(LANDLORD).size());
    verify(listings).findByLandlordIdAndStatusNotOrderByIdDesc(LANDLORD, "WITHDRAWN");
  }

  @Test
  void rentedListingCannotBeChangedAtAll() {
    leaseEnding(LocalDate.now().plusMonths(3));
    var draft = listing(5, "BUILDING", "New title",
        unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    assertThrows(AlreadyRentedException.class, () -> service.updateListing(LANDLORD, draft));

    assertEquals("Old title", building.getTitle());
    verify(listings, never()).saveAndFlush(any());
  }

  @Test
  void listingWhoseLeaseEndsTodayCanBeChanged() {
    leaseEnding(LocalDate.now());
    var draft = listing(5, "BUILDING", "New title",
        unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    service.updateListing(LANDLORD, draft);

    assertEquals("New title", building.getTitle());
  }

  @Test
  void rentedListingThatIsFreeAgainNotifiesEveryoneWhoSavedIt() {
    building.setStatus("RENTED");
    when(saved.findByListingIdAndUnitIdIsNull(5)).thenReturn(List.of(
        new SavedListingEntity(7, 5), new SavedListingEntity(8, 5)));
    var draft = listing(5, "BUILDING", "Old title",
        unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    var result = service.updateListing(LANDLORD, draft);

    assertEquals(List.of(7, 8), result.notifiedTenantIds());
    var sent = ArgumentCaptor.forClass(NotificationEntity.class);
    verify(notifications, times(2)).save(sent.capture());
    var all = sent.getAllValues();
    assertEquals(List.of(7, 8), all.stream().map(NotificationEntity::getTenantId).toList());
    assertTrue(List.of(10, 11).contains(all.get(0).getUnitId()));
    assertTrue(all.get(0).getContent().contains("Old title"));
    assertEquals(all.get(0).getAvailabilityEventAt(), all.get(1).getAvailabilityEventAt());
  }

  @Test
  void listingThatWasAlreadyAvailableNotifiesNobody() {
    when(saved.findByListingIdAndUnitIdIsNull(5)).thenReturn(List.of(new SavedListingEntity(7, 5)));
    var draft = listing(5, "BUILDING", "Old title",
        unitRecord(10, "2-room", periodRecord(100, "2027-01-01", "2027-07-01")),
        unitRecord(11, "Studio", periodRecord(101, "2027-01-01", "2027-07-01")));

    var result = service.updateListing(LANDLORD, draft);

    assertEquals(List.of(), result.notifiedTenantIds());
    verify(notifications, never()).save(any());
  }

  private LeaseEntity leaseEnding(LocalDate end) {
    var lease = new LeaseEntity();
    lease.setPeriodId(100);
    lease.setApartmentNumber("10");
    lease.setStartDate(end.minusMonths(6));
    lease.setEndDate(end);
    when(leases.findByListingId(5)).thenReturn(List.of(lease));
    return lease;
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
    return new ListingRecord(id, 0, type, title, "Description", "Examplevej 1", "8700", "Horsens", "VIA", 1.0, List.of(units), List.of());
  }

  private static UnitRecord unitRecord(int id, String name, RentalPeriodRecord period) {
    return new UnitRecord(id, name, 50, false, 2, 650000, 40000, 1800000, 1, List.of(String.valueOf(id)), List.of(period));
  }

  private static RentalPeriodRecord periodRecord(int id, String start, String end) {
    return new RentalPeriodRecord(id, LocalDate.parse(start), LocalDate.parse(end));
  }
}
