package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.InvoiceEntity;
import dk.via.unihome.datatier.model.InvoiceRecord;
import dk.via.unihome.datatier.model.LeaseCancellationRecord;
import dk.via.unihome.datatier.model.LeaseCancelledRecord;
import dk.via.unihome.datatier.model.LeaseEntity;
import dk.via.unihome.datatier.model.LeasePaymentsRecord;
import dk.via.unihome.datatier.model.LeaseRecord;
import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.RentOptionRecord;
import dk.via.unihome.datatier.model.RentalPeriodEntity;
import dk.via.unihome.datatier.model.RentedApartmentRecord;
import dk.via.unihome.datatier.model.UnitEntity;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.InvoiceRepository;
import dk.via.unihome.datatier.repository.LeaseRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import dk.via.unihome.datatier.repository.MessageRepository;
import dk.via.unihome.datatier.repository.RentalPeriodRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * Renting, paying and cancelling leases. Money goes out over gRPC as whole øre (long),
 * while the database and entities use DKK as BigDecimal.
 */
@Service
public class LeaseService {

  private static final String AVAILABLE = "AVAILABLE";
  private static final String RENTED = "RENTED";
  private static final String WITHDRAWN = "WITHDRAWN";
  private static final String PUBLISHED = "PUBLISHED";
  private static final String OFFERED = "OFFERED";
  private static final ZoneId DENMARK = ZoneId.of("Europe/Copenhagen");
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

  private final ListingRepository listingRepository;
  private final AccountRepository accountRepository;
  private final LeaseRepository leaseRepository;
  private final InvoiceRepository invoiceRepository;
  private final RentalPeriodRepository rentalPeriodRepository;
  private final MessageRepository messageRepository;
  private final NotificationService notificationService;

  public LeaseService(ListingRepository listingRepository, AccountRepository accountRepository,
                      LeaseRepository leaseRepository, InvoiceRepository invoiceRepository,
                      RentalPeriodRepository rentalPeriodRepository, MessageRepository messageRepository,
                      NotificationService notificationService) {
    this.listingRepository = listingRepository;
    this.accountRepository = accountRepository;
    this.leaseRepository = leaseRepository;
    this.invoiceRepository = invoiceRepository;
    this.rentalPeriodRepository = rentalPeriodRepository;
    this.messageRepository = messageRepository;
    this.notificationService = notificationService;
  }

  @Transactional(readOnly = true)
  public List<RentOptionRecord> getRentOptions(int listingId) {
    var listing = findListing(listingId);
    var today = LocalDate.now(DENMARK);
    var options = new ArrayList<RentOptionRecord>();
    for (var unit : listing.getUnits()) {
      if (!PUBLISHED.equals(unit.getStatus())) continue;
      for (var period : unit.getPeriods()) {
        if (!OFFERED.equals(period.getStatus()) || !period.getEndDate().isAfter(today)) continue;
        var free = freeApartmentNumbers(unit, period);
        if (free.isEmpty()) continue;
        var startDates = new LinkedHashMap<String, LocalDate>();
        for (var number : free) startDates.put(number, startDate(period, number));
        options.add(new RentOptionRecord(unit.getId(), period.getId(), free, startDates));
      }
    }
    return options;
  }

  /**
   * Creates a lease for one apartment in an offered period. The listing row is locked so two
   * tenants cannot take the same apartment. The deposit and the first month are paid right away
   * (simulated). The listing becomes RENTED when nothing is left to rent.
   *
   * @throws RentException if the period is gone or ended, or the apartment is already taken
   */
  @Transactional
  public LeaseRecord rent(int tenantId, int listingId, int periodId, String apartmentNumber) {
    accountRepository.findById(tenantId)
        .filter(account -> "TENANT".equals(account.getRole()))
        .orElseThrow(() -> new NotATenantException(tenantId));
    var listing = findListing(listingId);
    listingRepository.findOwnedListingForUpdate(listing.getLandlordId(), listingId);

    UnitEntity unit = null;
    RentalPeriodEntity period = null;
    for (var u : listing.getUnits()) {
      if (!PUBLISHED.equals(u.getStatus())) continue;
      for (var p : u.getPeriods()) {
        if (OFFERED.equals(p.getStatus()) && p.getId() == periodId) {
          unit = u;
          period = p;
        }
      }
    }
    var today = LocalDate.now(DENMARK);
    if (period == null) throw new RentException("This rental period is no longer offered.");
    if (!period.getEndDate().isAfter(today)) throw new RentException("This rental period has ended.");
    var number = apartmentNumber == null ? "" : apartmentNumber.strip();
    if (!freeApartmentNumbers(unit, period).contains(number))
      throw new RentException("This apartment is already rented for this period.");

    var start = startDate(period, number);

    var lease = new LeaseEntity();
    lease.setPeriodId(period.getId());
    lease.setTenantId(tenantId);
    lease.setApartmentNumber(number);
    lease.setStartDate(start);
    lease.setEndDate(period.getEndDate());
    lease.setOriginalEndDate(period.getEndDate());
    lease.setMonthlyRent(unit.getMonthlyRent());
    lease.setFixedUtilities(unit.getFixedUtilities());
    lease.setDeposit(unit.getDeposit());
    lease.setContractText(contract(listing, unit, number, start, period.getEndDate()));
    lease.setAcceptedAt(OffsetDateTime.now());
    leaseRepository.saveAndFlush(lease);

    if (getRentOptions(listingId).isEmpty()) {
      listing.setStatus(RENTED);
      listingRepository.save(listing);
    }

    var firstMonthEnd = start.plusMonths(1);
    var invoice = new InvoiceEntity();
    invoice.setLeaseId(lease.getId());
    invoice.setPeriodStart(start);
    invoice.setPeriodEnd(firstMonthEnd.isBefore(period.getEndDate()) ? firstMonthEnd : period.getEndDate());
    invoice.setDueDate(today);
    invoice.setRentAmount(unit.getMonthlyRent());
    invoice.setUtilitiesAmount(unit.getFixedUtilities());
    invoice.setDepositAmount(unit.getDeposit());
    invoice.setPaidAt(OffsetDateTime.now());
    invoiceRepository.save(invoice);

    return toLeaseRecord(lease);
  }

  @Transactional(readOnly = true)
  public List<LeaseRecord> getTenantLeases(int tenantId) {
    return leaseRepository.findByTenantIdOrderByStartDateDesc(tenantId).stream()
        .map(this::toLeaseRecord)
        .toList();
  }

  @Transactional(readOnly = true)
  public LeasePaymentsRecord getPayments(int tenantId, int leaseId) {
    var lease = findTenantLease(tenantId, leaseId);
    var invoices = invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId);
    var next = nextMonth(lease, invoices);
    return new LeasePaymentsRecord(invoices.stream().map(LeaseService::toRecord).toList(),
        next == null ? null : toRecord(next), next != null && isPayable(next));
  }

  /** Pays the next unpaid month. A month can be paid from one month before its due date. */
  @Transactional
  public InvoiceRecord payNextMonth(int tenantId, int leaseId) {
    var lease = findTenantLease(tenantId, leaseId);
    var invoice = nextMonth(lease, invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId));
    if (invoice == null) throw new PaymentException("Every month of this lease is already paid.");
    if (!isPayable(invoice))
      throw new PaymentException("The next month can be paid from " + invoice.getDueDate().minusMonths(1) + ".");
    invoice.setPaidAt(OffsetDateTime.now());
    invoiceRepository.saveAndFlush(invoice);
    return toRecord(invoice);
  }

  @Transactional(readOnly = true)
  public LeaseCancellationRecord previewCancel(int tenantId, int leaseId) {
    var lease = findLeaseToCancel(tenantId, leaseId);
    var today = LocalDate.now(DENMARK);
    var invoices = invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId);
    return cancellation(lease, invoices, monthsPaidByDeposit(lease, invoices, today), today);
  }

  /**
   * Cancels a lease. A lease that has not started is deleted with its invoices and messages and
   * everything paid is refunded. Otherwise the notice is 2 months and the lease ends on the last
   * day of that month. The deposit first covers the months that are due but unpaid, and the rest
   * is refunded. If the listing becomes rentable again, the tenants who saved it are notified.
   *
   * @throws CancelLeaseException if the lease is already cancelled or ended, or has under 2 months left
   */
  @Transactional
  public LeaseCancelledRecord cancel(int tenantId, int leaseId) {
    var lease = findLeaseToCancel(tenantId, leaseId);
    var today = LocalDate.now(DENMARK);
    var invoices = invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId);
    var paidByDeposit = monthsPaidByDeposit(lease, invoices, today);
    var result = cancellation(lease, invoices, paidByDeposit, today);
    var listing = rentalPeriodRepository.findById(lease.getPeriodId()).orElseThrow().getUnit().getListing();

    if (result.beforeStart()) {
      messageRepository.deleteByLeaseIdIn(List.of(leaseId));
      invoiceRepository.deleteByLeaseIdIn(List.of(leaseId));
      leaseRepository.delete(lease);
      leaseRepository.flush();
    } else {
      for (var month : paidByDeposit) {
        month.setPaidAt(OffsetDateTime.now());
        invoiceRepository.save(month);
      }
      lease.setCancellationNoticeDate(today);
      lease.setEndDate(result.endDate());
      lease.setDepositRefundedAt(OffsetDateTime.now());
      leaseRepository.saveAndFlush(lease);
    }

    var notified = List.<Integer>of();
    if (RENTED.equals(listing.getStatus()) && !getRentOptions(listing.getId()).isEmpty()) {
      listing.setStatus(AVAILABLE);
      listingRepository.save(listing);
      notified = notificationService.notifySavers(listing);
    }
    return new LeaseCancelledRecord(result, listing.getId(), notified);
  }

  static LocalDate cancelEndDate(LocalDate today) {
    return today.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth());
  }

  private static LeaseCancellationRecord cancellation(LeaseEntity lease, List<InvoiceEntity> invoices,
                                                      List<InvoiceEntity> paidByDeposit, LocalDate today) {
    var depositOre = toOre(lease.getDeposit());
    if (lease.getStartDate().isAfter(today)) {
      long paidOre = 0;
      for (var invoice : invoices) {
        if (invoice.getPaidAt() != null) paidOre += totalOre(invoice);
      }
      return new LeaseCancellationRecord(lease.getId(), true, lease.getStartDate(), depositOre, 0, paidOre);
    }

    var end = cancelEndDate(today);
    if (!end.isBefore(lease.getEndDate()))
      throw new CancelLeaseException(("There are less than 2 months left of your lease. It ends on %s, and with "
          + "2 months notice it could end on %s at the earliest, so it can't be cancelled.")
          .formatted(lease.getEndDate().format(DATE), end.format(DATE)));

    long unpaidOre = 0;
    for (var month : paidByDeposit) unpaidOre += totalOre(month);
    return new LeaseCancellationRecord(lease.getId(), false, end, depositOre, unpaidOre, depositOre - unpaidOre);
  }

  private static List<InvoiceEntity> monthsPaidByDeposit(LeaseEntity lease, List<InvoiceEntity> invoices,
                                                        LocalDate today) {
    var months = new ArrayList<>(invoices);
    var unpaid = new ArrayList<InvoiceEntity>();
    var left = toOre(lease.getDeposit());
    var month = nextMonth(lease, months);
    while (month != null && !month.getDueDate().isAfter(today) && totalOre(month) <= left) {
      left -= totalOre(month);
      unpaid.add(month);
      months.add(month);
      month = nextMonth(lease, months);
    }
    return unpaid;
  }

  private LeaseEntity findLeaseToCancel(int tenantId, int leaseId) {
    var lease = leaseRepository.findById(leaseId).orElseThrow(() -> new LeaseNotFoundException(leaseId));
    if (lease.getTenantId() != tenantId) throw new NotYourLeaseException(leaseId);
    if (lease.getCancellationNoticeDate() != null)
      throw new CancelLeaseException("This lease is already cancelled. It ends on " + lease.getEndDate().format(DATE) + ".");
    if (!lease.getEndDate().isAfter(LocalDate.now(DENMARK)))
      throw new CancelLeaseException("This lease has already ended.");
    return lease;
  }

  public List<RentedApartmentRecord> getRentedApartments(int landlordId) {
    accountRepository.findById(landlordId)
        .filter(account -> "LANDLORD".equals(account.getRole()))
        .orElseThrow(() -> new NotALandlordException(landlordId));

    var periodIds = new ArrayList<Integer>();
    for (var listing : listingRepository.findByLandlordIdAndStatusNotOrderByIdDesc(landlordId, WITHDRAWN)) {
      for (var unit : listing.getUnits()) {
        for (var period : unit.getPeriods()) periodIds.add(period.getId());
      }
    }
    var today = LocalDate.now(DENMARK);
    var leases = leaseRepository.findByPeriodIdIn(periodIds).stream()
        .filter(lease -> lease.getEndDate().isAfter(today))
        .sorted(Comparator.comparing(LeaseEntity::getApartmentNumber).thenComparing(LeaseEntity::getStartDate))
        .toList();

    var names = new HashMap<Integer, String>();
    for (var tenant : accountRepository.findAllById(leases.stream().map(LeaseEntity::getTenantId).toList())) {
      names.put(tenant.getId(), tenant.getFirstName() + " " + tenant.getLastName());
    }
    return leases.stream()
        .map(lease -> new RentedApartmentRecord(lease.getPeriodId(), lease.getApartmentNumber(),
            names.get(lease.getTenantId()), lease.getStartDate(), lease.getEndDate()))
        .toList();
  }

  static List<String> apartmentOptions(String numbers) {
    if (numbers == null || numbers.isBlank()) return List.of("");
    return Arrays.stream(numbers.split(",")).map(String::strip).toList();
  }

  private LocalDate startDate(RentalPeriodEntity period, String apartmentNumber) {
    var today = LocalDate.now(DENMARK);
    var start = period.getStartDate().isBefore(today) ? today : period.getStartDate();
    for (var old : leaseRepository.findByPeriodIdIn(List.of(period.getId()))) {
      if (old.getApartmentNumber().equals(apartmentNumber) && old.getEndDate().isAfter(start)) start = old.getEndDate();
    }
    return start;
  }

  private List<String> freeApartmentNumbers(UnitEntity unit, RentalPeriodEntity period) {
    var taken = leaseRepository.findByPeriodIdIn(List.of(period.getId())).stream()
        .filter(lease -> lease.getCancellationNoticeDate() == null)
        .map(LeaseEntity::getApartmentNumber)
        .toList();
    return apartmentOptions(unit.getApartmentNumbers()).stream()
        .filter(number -> !taken.contains(number))
        .toList();
  }

  private ListingEntity findListing(int listingId) {
    return listingRepository.findByIdAndStatusNot(listingId, WITHDRAWN)
        .orElseThrow(() -> new ListingNotFoundException(listingId));
  }

  private LeaseEntity findTenantLease(int tenantId, int leaseId) {
    return leaseRepository.findById(leaseId)
        .filter(lease -> lease.getTenantId() == tenantId)
        .orElseThrow(() -> new LeaseNotFoundException(leaseId));
  }

  /**
   * Builds the next monthly invoice. Invoices are not stored until they are paid, so the next
   * one is worked out from the lease and the invoices that already exist. The deposit is only
   * added to the first one.
   *
   * @return the invoice, or null when the whole lease is covered
   */
  private static InvoiceEntity nextMonth(LeaseEntity lease, List<InvoiceEntity> invoices) {
    var start = invoices.isEmpty() ? lease.getStartDate() : invoices.get(invoices.size() - 1).getPeriodEnd();
    if (!start.isBefore(lease.getEndDate())) return null;
    var end = start.plusMonths(1);
    var invoice = new InvoiceEntity();
    invoice.setLeaseId(lease.getId());
    invoice.setPeriodStart(start);
    invoice.setPeriodEnd(end.isBefore(lease.getEndDate()) ? end : lease.getEndDate());
    invoice.setDueDate(start);
    invoice.setRentAmount(lease.getMonthlyRent());
    invoice.setUtilitiesAmount(lease.getFixedUtilities());
    invoice.setDepositAmount(invoices.isEmpty() ? lease.getDeposit() : BigDecimal.ZERO);
    return invoice;
  }

  private static boolean isPayable(InvoiceEntity invoice) {
    return !invoice.getDueDate().isAfter(LocalDate.now(DENMARK).plusMonths(1));
  }

  private static String contract(ListingEntity listing, UnitEntity unit, String number, LocalDate start,
                                 LocalDate end) {
    return """
        Rental contract
        Property: %s, %s, %s %s
        Apartment: %s%s
        Period: %s to %s
        Monthly rent: %s DKK
        Fixed monthly utilities: %s DKK
        Deposit: %s DKK
        The deposit and the first month are paid when the contract is accepted.
        """.formatted(listing.getTitle(), listing.getStreet(), listing.getPostalCode(), listing.getCity(),
        unit.getName(), number.isEmpty() ? "" : ", number " + number, start, end,
        unit.getMonthlyRent(), unit.getFixedUtilities(), unit.getDeposit());
  }

  private LeaseRecord toLeaseRecord(LeaseEntity lease) {
    var unit = rentalPeriodRepository.findById(lease.getPeriodId()).orElseThrow().getUnit();
    var listing = unit.getListing();
    var address = listing.getStreet() + ", " + listing.getPostalCode() + " " + listing.getCity();
    return new LeaseRecord(lease.getId(), lease.getPeriodId(), lease.getTenantId(), lease.getApartmentNumber(),
        lease.getStartDate(), lease.getEndDate(), toOre(lease.getMonthlyRent()), toOre(lease.getFixedUtilities()),
        toOre(lease.getDeposit()), lease.getContractText(), listing.getId(), listing.getTitle(), address,
        unit.getName(), lease.getOriginalEndDate(), lease.getCancellationNoticeDate());
  }

  private static long totalOre(InvoiceEntity invoice) {
    return toOre(invoice.getRentAmount()) + toOre(invoice.getUtilitiesAmount()) + toOre(invoice.getDepositAmount());
  }

  private static InvoiceRecord toRecord(InvoiceEntity invoice) {
    return new InvoiceRecord(invoice.getId() == null ? 0 : invoice.getId(), invoice.getLeaseId(),
        invoice.getPeriodStart(), invoice.getPeriodEnd(), invoice.getDueDate(), toOre(invoice.getRentAmount()),
        toOre(invoice.getUtilitiesAmount()), toOre(invoice.getDepositAmount()), invoice.getPaidAt());
  }

  private static long toOre(BigDecimal dkk) {
    return dkk.movePointRight(2).longValueExact();
  }
}
