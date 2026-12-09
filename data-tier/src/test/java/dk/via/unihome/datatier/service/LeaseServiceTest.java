package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.RentedApartmentRecord;
import dk.via.unihome.datatier.model.SavedListingEntity;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.InvoiceRepository;
import dk.via.unihome.datatier.repository.LeaseRepository;
import dk.via.unihome.datatier.repository.RentalPeriodRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import dk.via.unihome.datatier.repository.NotificationRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.grpc.server.port=0")
class LeaseServiceTest {

  @Autowired
  private LeaseService leaseService;

  @Autowired
  private ListingService listingService;

  @Autowired
  private BuildingAnnouncementService announcementService;

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private ListingRepository listingRepository;

  @Autowired
  private LeaseRepository leaseRepository;

  @Autowired
  private RentalPeriodRepository rentalPeriodRepository;

  @Autowired
  private InvoiceRepository invoiceRepository;

  @Autowired
  private SavedListingRepository savedListingRepository;

  @Autowired
  private NotificationRepository notificationRepository;

  private int landlordId;
  private int tenantId;
  private ListingRecord listing;

  @BeforeEach
  void createListing() {
    landlordId = accountRepository.findByEmailIgnoreCase("landlord@example.test").orElseThrow().getId();
    tenantId = accountRepository.findByEmailIgnoreCase("tenant@example.test").orElseThrow().getId();
    var start = LocalDate.now().plusMonths(1);
    var unit = new UnitRecord(0, "Studio", 30, true, 1, 500000, 50000, 1000000, 2, List.of("1", "2"),
        List.of(new RentalPeriodRecord(0, start, start.plusYears(1))));
    listing = listingService.createListing(landlordId, new ListingRecord(0, 0, "BUILDING", "Test rent building",
        "Created by LeaseServiceTest", "Testvej 9", "8700", "Horsens", "VIA", 1.0, List.of(unit), List.of()));
  }

  @AfterEach
  void deleteListing() {
    var unitIds = listing.units().stream().map(UnitRecord::id).toList();
    notificationRepository.deleteAll(notificationRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
        .filter(notification -> unitIds.contains(notification.getUnitId()))
        .toList());
    savedListingRepository.deleteAll(savedListingRepository.findByListingIdAndUnitIdIsNull(listing.id()));
    for (var lease : leaseRepository.findByListingId(listing.id())) {
      invoiceRepository.deleteAll(invoiceRepository.findByLeaseIdOrderByPeriodStart(lease.getId()));
      leaseRepository.delete(lease);
    }
    listingRepository.deleteById(listing.id());
  }

  @Test
  void periodThatHasAlreadyStartedIsRentedFromToday() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var period = rentalPeriodRepository.findById(periodId).orElseThrow();
    period.setStartDate(LocalDate.now().minusMonths(2));
    rentalPeriodRepository.save(period);
    var today = LocalDate.now(ZoneId.of("Europe/Copenhagen"));

    assertEquals(today, leaseService.getRentOptions(listing.id()).get(0).startDates().get("1"));
    var lease = leaseService.rent(tenantId, listing.id(), periodId, "1");

    assertEquals(today, lease.startDate());
    assertTrue(lease.contractText().contains(today.toString()));
    var invoices = invoiceRepository.findByLeaseIdOrderByPeriodStart(lease.id());
    assertEquals(today, invoices.get(0).getPeriodStart());
    assertEquals(today.plusMonths(1), invoices.get(0).getPeriodEnd());
  }

  @Test
  void tenantRentsAnApartmentAndPaysDepositAndFirstMonth() {
    var period = listing.units().get(0).periods().get(0);
    assertEquals(List.of("1", "2"), leaseService.getRentOptions(listing.id()).get(0).apartmentNumbers());

    var lease = leaseService.rent(tenantId, listing.id(), period.id(), "1");

    assertEquals(period.startDate(), lease.startDate());
    assertEquals(period.endDate(), lease.endDate());
    assertEquals(500000, lease.monthlyRentOre());
    assertTrue(lease.contractText().contains("Studio, number 1"));
    var invoices = invoiceRepository.findByLeaseIdOrderByPeriodStart(lease.id());
    assertEquals(1, invoices.size());
    assertNotNull(invoices.get(0).getPaidAt());
    assertEquals(0, new BigDecimal("10000.00").compareTo(invoices.get(0).getDepositAmount()));
    assertEquals(period.startDate().plusMonths(1), invoices.get(0).getPeriodEnd());
    assertEquals(List.of("2"), leaseService.getRentOptions(listing.id()).get(0).apartmentNumbers());
    assertTrue(leaseService.getTenantLeases(tenantId).stream().anyMatch(l -> l.id() == lease.id()));
    assertEquals(1, leaseService.getListingLeases(landlordId, listing.id()).size());
  }

  @Test
  void sameApartmentCannotBeRentedTwice() {
    var periodId = listing.units().get(0).periods().get(0).id();
    leaseService.rent(tenantId, listing.id(), periodId, "1");

    assertThrows(RentException.class, () -> leaseService.rent(tenantId, listing.id(), periodId, "1"));
    assertEquals(1, leaseRepository.findByListingId(listing.id()).size());
  }

  @Test
  void tenantSeesOneCopyOfAnAnnouncementWhileLeasesAreActive() {
    var notice = announcementService.publish(landlordId, listing.id(), "Water outage", "Starts at noon.");
    try {
      var period = listing.units().get(0).periods().get(0);
      leaseService.rent(tenantId, listing.id(), period.id(), "1");
      leaseService.rent(tenantId, listing.id(), period.id(), "2");
      assertTrue(announcementService.getForTenant(tenantId).stream().noneMatch(a -> a.id() == notice.id()));

      var today = LocalDate.now(ZoneId.of("Europe/Copenhagen"));
      var leases = leaseRepository.findByListingId(listing.id());
      leases.forEach(lease -> lease.setStartDate(today));
      leaseRepository.saveAllAndFlush(leases);

      var visible = announcementService.getForTenant(tenantId).stream()
          .filter(a -> a.id() == notice.id()).toList();
      assertEquals(1, visible.size());
      assertEquals(listing.title(), visible.getFirst().buildingTitle());

      leases.forEach(lease -> {
        lease.setStartDate(today.minusDays(1));
        lease.setEndDate(today);
      });
      leaseRepository.saveAllAndFlush(leases);
      assertTrue(announcementService.getForTenant(tenantId).stream().noneMatch(a -> a.id() == notice.id()));
    } finally {
      announcementService.delete(landlordId, notice.id());
    }
  }

  @Test
  void listingIsRentedWhenItsLastApartmentIsRented() {
    var periodId = listing.units().get(0).periods().get(0).id();

    leaseService.rent(tenantId, listing.id(), periodId, "1");
    assertEquals("AVAILABLE", status());
    assertTrue(isInBrowseHomes());

    leaseService.rent(tenantId, listing.id(), periodId, "2");
    assertEquals("RENTED", status());
    assertFalse(isInBrowseHomes());
    assertNotNull(listingService.getListingById(listing.id()));
    assertTrue(listingService.getLandlordListings(landlordId).stream().anyMatch(l -> l.id() == listing.id()));
    assertThrows(RentException.class, () -> leaseService.rent(tenantId, listing.id(), periodId, "1"));
  }

  @Test
  void editingAfterTheLeasesEndMakesTheListingAvailableAgain() {
    var unit = listing.units().get(0);
    var period = unit.periods().get(0);
    leaseService.rent(tenantId, listing.id(), period.id(), "1");
    leaseService.rent(tenantId, listing.id(), period.id(), "2");
    var leases = leaseRepository.findByListingId(listing.id());
    leases.forEach(lease -> {
      lease.setStartDate(LocalDate.now().minusYears(1));
      lease.setEndDate(LocalDate.now().minusMonths(1));
      lease.setOriginalEndDate(lease.getEndDate());
    });
    leaseRepository.saveAllAndFlush(leases);

    var newPeriod = new UnitRecord(unit.id(), unit.name(), 30, true, 1, 500000, 50000, 1000000, 2, List.of("1", "2"),
        List.of(new RentalPeriodRecord(0, period.startDate(), period.endDate())));
    listingService.updateListing(landlordId, new ListingRecord(listing.id(), 0, "BUILDING", listing.title(),
        "Edited", "Testvej 9", "8700", "Horsens", "VIA", 1.0, List.of(newPeriod), List.of()));

    assertEquals("AVAILABLE", status());
    assertTrue(isInBrowseHomes());
  }

  @Test
  void landlordSeesWhoRentsAnApartmentUntilTheLeaseEnds() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var period = listing.units().get(0).periods().get(0);
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "2").id();

    assertEquals(List.of(new RentedApartmentRecord(periodId, "2", "Example Tenant", period.startDate(),
        period.endDate())), rentedIn(periodId));
    assertThrows(NotALandlordException.class, () -> leaseService.getRentedApartments(tenantId));

    var lease = leaseRepository.findById(leaseId).orElseThrow();
    lease.setStartDate(LocalDate.now().minusYears(1));
    lease.setEndDate(LocalDate.now().minusMonths(1));
    lease.setOriginalEndDate(lease.getEndDate());
    leaseRepository.saveAndFlush(lease);
    assertTrue(rentedIn(periodId).isEmpty());
  }

  @Test
  void cancelledApartmentIsShownOnceForEachTenantAndIsOnlyFreeWhenTheOldTenantMovesOut() {
    var period = listing.units().get(0).periods().get(0);
    var today = LocalDate.now(ZoneId.of("Europe/Copenhagen"));
    var leaseId = leaseService.rent(tenantId, listing.id(), period.id(), "1").id();
    leaseService.rent(tenantId, listing.id(), period.id(), "2");
    var lease = leaseRepository.findById(leaseId).orElseThrow();
    lease.setStartDate(today.minusMonths(1));
    leaseRepository.saveAndFlush(lease);

    var movesOut = leaseService.cancel(tenantId, leaseId).cancellation().endDate();

    assertFalse(isFoundFor(movesOut.minusDays(1)), "the old tenant still lives there");
    assertTrue(isFoundFor(movesOut));

    leaseService.rent(tenantId, listing.id(), period.id(), "1");

    var rented = rentedIn(period.id());
    assertEquals(3, rented.size());
    assertEquals(List.of("1", "1", "2"), rented.stream().map(RentedApartmentRecord::apartmentNumber).toList());
    assertEquals(movesOut, rented.get(0).endDate());
    assertEquals(movesOut, rented.get(1).startDate());
    assertEquals(period.endDate(), rented.get(1).endDate());
    assertFalse(isFoundFor(movesOut));
  }

  private List<RentedApartmentRecord> rentedIn(int periodId) {
    return leaseService.getRentedApartments(landlordId).stream().filter(a -> a.periodId() == periodId).toList();
  }

  @Test
  void filterOnlyFindsPeriodsThatStillHaveAFreeApartment() {
    var first = listing.units().get(0).periods().get(0);
    var unit = listing.units().get(0);
    var twoPeriods = new UnitRecord(unit.id(), unit.name(), 30, true, 1, 500000, 50000, 1000000, 2, List.of("1", "2"),
        List.of(first, new RentalPeriodRecord(0, first.endDate().plusDays(1), first.endDate().plusYears(1))));
    listingService.updateListing(landlordId, new ListingRecord(listing.id(), 0, "BUILDING", listing.title(),
        "Edited", "Testvej 9", "8700", "Horsens", "VIA", 1.0, List.of(twoPeriods), List.of()));

    leaseService.rent(tenantId, listing.id(), first.id(), "1");
    assertTrue(isFoundFor(first.startDate()), "apartment 2 is still free");

    leaseService.rent(tenantId, listing.id(), first.id(), "2");
    assertEquals("AVAILABLE", status());
    assertFalse(isFoundFor(first.startDate()));
    assertTrue(isFoundFor(first.endDate().plusMonths(1)));
  }

  private boolean isFoundFor(LocalDate moveIn) {
    return listingService.getListingsPage(1, 100, "horsens", 0, moveIn).listings().stream()
        .anyMatch(l -> l.id() == listing.id());
  }

  private String status() {
    return listingRepository.findById(listing.id()).orElseThrow().getStatus();
  }

  private boolean isInBrowseHomes() {
    return listingService.getListingsPage(1, 100, "", 0, null).listings().stream().anyMatch(l -> l.id() == listing.id());
  }

  @Test
  void landlordCannotRent() {
    var periodId = listing.units().get(0).periods().get(0).id();

    assertThrows(NotATenantException.class, () -> leaseService.rent(landlordId, listing.id(), periodId, "1"));
    assertTrue(leaseRepository.findByListingId(listing.id()).isEmpty());
  }

  @Test
  void rentedListingCannotBeDeleted() {
    var periodId = listing.units().get(0).periods().get(0).id();
    leaseService.rent(tenantId, listing.id(), periodId, "1");

    assertThrows(AlreadyRentedException.class, () -> listingService.deleteListing(landlordId, listing.id()));
    assertNotNull(listingService.getListingById(listing.id()));
  }

  @Test
  void deletingAListingWithAnEndedLeaseDeletesTheLeaseAndItsInvoices() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var lease = leaseRepository.findById(leaseService.rent(tenantId, listing.id(), periodId, "1").id()).orElseThrow();
    lease.setStartDate(LocalDate.now().minusYears(1));
    lease.setEndDate(LocalDate.now().minusMonths(1));
    lease.setOriginalEndDate(lease.getEndDate());
    leaseRepository.saveAndFlush(lease);

    listingService.deleteListing(landlordId, listing.id());

    assertTrue(listingRepository.findById(listing.id()).isEmpty());
    assertTrue(leaseRepository.findById(lease.getId()).isEmpty());
    assertTrue(invoiceRepository.findByLeaseIdOrderByPeriodStart(lease.getId()).isEmpty());
  }

  @Test
  void nextMonthCanBePaidFromOneMonthBeforeItIsDue() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();

    var payments = leaseService.getPayments(tenantId, leaseId);
    assertEquals(1, payments.invoices().size());
    assertEquals(1000000, payments.invoices().get(0).depositOre());
    assertFalse(payments.nextPaymentPayable());
    assertThrows(PaymentException.class, () -> leaseService.payNextMonth(tenantId, leaseId));

    var today = LocalDate.now();
    var lease = leaseRepository.findById(leaseId).orElseThrow();
    lease.setStartDate(today);
    leaseRepository.saveAndFlush(lease);
    var first = invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId).get(0);
    first.setPeriodStart(today);
    first.setPeriodEnd(today.plusMonths(1));
    invoiceRepository.saveAndFlush(first);

    var paid = leaseService.payNextMonth(tenantId, leaseId);

    assertEquals(today.plusMonths(1), paid.periodStart());
    assertEquals(today.plusMonths(2), paid.periodEnd());
    assertEquals(500000, paid.rentOre());
    assertEquals(50000, paid.utilitiesOre());
    assertEquals(0, paid.depositOre());
    assertNotNull(paid.paidAt());
    payments = leaseService.getPayments(tenantId, leaseId);
    assertEquals(2, payments.invoices().size());
    assertEquals(today.plusMonths(2), payments.nextPayment().dueDate());
    assertThrows(PaymentException.class, () -> leaseService.payNextMonth(tenantId, leaseId));
  }

  @Test
  void onlyTheTenantSeesAndPaysTheirLease() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();

    assertThrows(LeaseNotFoundException.class, () -> leaseService.getPayments(landlordId, leaseId));
    assertThrows(LeaseNotFoundException.class, () -> leaseService.payNextMonth(landlordId, leaseId));
  }

  @Test
  void rentedPeriodCannotBeMovedByTheLandlord() {
    var unit = listing.units().get(0);
    var period = unit.periods().get(0);
    leaseService.rent(tenantId, listing.id(), period.id(), "2");

    var moved = new UnitRecord(unit.id(), unit.name(), 30, true, 1, 500000, 50000, 1000000, 2, List.of("1", "2"),
        List.of(new RentalPeriodRecord(period.id(), period.startDate().plusMonths(1), period.endDate())));
    var draft = new ListingRecord(listing.id(), 0, "BUILDING", listing.title(), "Edited", "Testvej 9", "8700",
        "Horsens", "VIA", 1.0, List.of(moved), List.of());

    assertThrows(AlreadyRentedException.class, () -> listingService.updateListing(landlordId, draft));
    var reread = listingService.getListingById(listing.id());
    assertEquals(period.startDate(), reread.units().get(0).periods().get(0).startDate());
  }

  @Test
  void cancelledLeaseEndsAtTheEndOfTheMonthTwoMonthsLater() {
    assertEquals(LocalDate.of(2027, 5, 31), LeaseService.cancelEndDate(LocalDate.of(2027, 3, 15)));
    assertEquals(LocalDate.of(2027, 5, 31), LeaseService.cancelEndDate(LocalDate.of(2027, 3, 1)));
    assertEquals(LocalDate.of(2027, 2, 28), LeaseService.cancelEndDate(LocalDate.of(2026, 12, 31)));
  }

  @Test
  void leaseWithLessThanTwoMonthsLeftCannotBeCancelled() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();
    var today = LocalDate.now(ZoneId.of("Europe/Copenhagen"));
    var lease = leaseRepository.findById(leaseId).orElseThrow();
    lease.setStartDate(today.minusMonths(6));
    lease.setEndDate(today.plusMonths(1));
    lease.setOriginalEndDate(lease.getEndDate());
    leaseRepository.saveAndFlush(lease);

    assertThrows(CancelLeaseException.class, () -> leaseService.cancel(tenantId, leaseId));
    assertNull(leaseRepository.findById(leaseId).orElseThrow().getCancellationNoticeDate());
  }

  @Test
  void unpaidMonthIsTakenFromTheDepositAndTheApartmentCanBeRentedAgain() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();
    leaseService.rent(tenantId, listing.id(), periodId, "2");
    assertEquals("RENTED", status());

    var today = LocalDate.now(ZoneId.of("Europe/Copenhagen"));
    var start = today.minusMonths(1).minusDays(2);
    var lease = leaseRepository.findById(leaseId).orElseThrow();
    lease.setStartDate(start);
    leaseRepository.saveAndFlush(lease);
    var first = invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId).get(0);
    first.setPeriodStart(start);
    first.setPeriodEnd(start.plusMonths(1));
    invoiceRepository.saveAndFlush(first);

    var preview = leaseService.previewCancel(tenantId, leaseId);
    var cancelled = leaseService.cancel(tenantId, leaseId).cancellation();

    assertEquals(preview, cancelled);
    assertFalse(cancelled.beforeStart());
    assertEquals(LeaseService.cancelEndDate(today), cancelled.endDate());
    assertEquals(1000000, cancelled.depositOre());
    assertEquals(550000, cancelled.unpaidOre());
    assertEquals(450000, cancelled.refundOre());
    lease = leaseRepository.findById(leaseId).orElseThrow();
    assertEquals(today, lease.getCancellationNoticeDate());
    assertEquals(cancelled.endDate(), lease.getEndDate());
    assertNotNull(lease.getDepositRefundedAt());
    var invoices = invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId);
    assertEquals(2, invoices.size());
    assertNotNull(invoices.get(1).getPaidAt());
    assertThrows(CancelLeaseException.class, () -> leaseService.cancel(tenantId, leaseId));

    assertEquals("AVAILABLE", status());
    var option = leaseService.getRentOptions(listing.id()).get(0);
    assertEquals(List.of("1"), option.apartmentNumbers());
    assertEquals(cancelled.endDate(), option.startDates().get("1"));
    var next = leaseService.rent(tenantId, listing.id(), periodId, "1");
    assertEquals(cancelled.endDate(), next.startDate());
  }

  @Test
  void leaseThatHasNotStartedIsRemovedAndEverythingIsRefunded() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();

    var cancelled = leaseService.cancel(tenantId, leaseId).cancellation();

    assertTrue(cancelled.beforeStart());
    assertEquals(1550000, cancelled.refundOre());
    assertTrue(leaseRepository.findById(leaseId).isEmpty());
    var option = leaseService.getRentOptions(listing.id()).get(0);
    assertEquals(List.of("1", "2"), option.apartmentNumbers());
    var periodStart = listing.units().get(0).periods().get(0).startDate();
    assertEquals(Map.of("1", periodStart, "2", periodStart), option.startDates());
  }

  @Test
  void cancellingALeaseOfARentedListingNotifiesTheTenantsWhoSavedIt() {
    var periodId = listing.units().get(0).periods().get(0).id();
    savedListingRepository.save(new SavedListingEntity(tenantId, listing.id()));
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();
    leaseService.rent(tenantId, listing.id(), periodId, "2");
    assertEquals("RENTED", status());

    var cancelled = leaseService.cancel(tenantId, leaseId);

    assertEquals("AVAILABLE", status());
    assertEquals(listing.id(), cancelled.listingId());
    assertEquals(List.of(tenantId), cancelled.notifiedTenantIds());
    assertTrue(notificationRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
        .anyMatch(notification -> notification.getUnitId() == listing.units().get(0).id()));
  }

  @Test
  void cancellingALeaseOfAListingThatWasNotRentedNotifiesNobody() {
    var periodId = listing.units().get(0).periods().get(0).id();
    savedListingRepository.save(new SavedListingEntity(tenantId, listing.id()));
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();

    assertEquals(List.of(), leaseService.cancel(tenantId, leaseId).notifiedTenantIds());
  }

  @Test
  void onlyTheTenantCanCancelTheirLease() {
    var periodId = listing.units().get(0).periods().get(0).id();
    var leaseId = leaseService.rent(tenantId, listing.id(), periodId, "1").id();

    assertThrows(NotYourLeaseException.class, () -> leaseService.cancel(landlordId, leaseId));
    assertThrows(LeaseNotFoundException.class, () -> leaseService.cancel(tenantId, -1));
    assertTrue(leaseRepository.findById(leaseId).isPresent());
  }
}
