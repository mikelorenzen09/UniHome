package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.InvoiceEntity;
import dk.via.unihome.datatier.model.InvoiceRecord;
import dk.via.unihome.datatier.model.LeaseCancellationRecord;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

@Service
public class LeaseService {

  // status of a listing
  private static final String AVAILABLE = "AVAILABLE";
  private static final String RENTED = "RENTED";
  private static final String WITHDRAWN = "WITHDRAWN";
  // status of a unit and of a rental period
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

  public LeaseService(ListingRepository listingRepository, AccountRepository accountRepository,
                      LeaseRepository leaseRepository, InvoiceRepository invoiceRepository,
                      RentalPeriodRepository rentalPeriodRepository, MessageRepository messageRepository) {
    this.listingRepository = listingRepository;
    this.accountRepository = accountRepository;
    this.leaseRepository = leaseRepository;
    this.invoiceRepository = invoiceRepository;
    this.rentalPeriodRepository = rentalPeriodRepository;
    this.messageRepository = messageRepository;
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
        if (!free.isEmpty()) options.add(new RentOptionRecord(unit.getId(), period.getId(), free));
      }
    }
    return options;
  }

  @Transactional
  public LeaseRecord rent(int tenantId, int listingId, int periodId, String apartmentNumber) {
    accountRepository.findById(tenantId)
        .filter(account -> "TENANT".equals(account.getRole()))
        .orElseThrow(() -> new NotATenantException(tenantId));
    var listing = findListing(listingId);
    // one tenant at a time per listing, so whoever rents the last apartment sees that nothing is left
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

    // if the last tenant cancelled, the new lease starts when theirs ends
    var start = period.getStartDate();
    for (var old : leaseRepository.findByPeriodIdIn(List.of(period.getId()))) {
      if (old.getApartmentNumber().equals(number) && old.getEndDate().isAfter(start)) start = old.getEndDate();
    }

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
    // the unique index stops two leases on the same apartment
    leaseRepository.saveAndFlush(lease);

    // nothing left to rent: the listing disappears from Browse homes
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

  // Pays the next unpaid month of the lease. A month can be paid from one month before it is due,
  // so the tenant can pay the coming month but not months further ahead.
  @Transactional
  public InvoiceRecord payNextMonth(int tenantId, int leaseId) {
    var lease = findTenantLease(tenantId, leaseId);
    var invoice = nextMonth(lease, invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId));
    if (invoice == null) throw new PaymentException("Every month of this lease is already paid.");
    if (!isPayable(invoice))
      throw new PaymentException("The next month can be paid from " + invoice.getDueDate().minusMonths(1) + ".");
    invoice.setPaidAt(OffsetDateTime.now());
    // the unique (lease_id, period_start) index stops paying the same month twice
    invoiceRepository.saveAndFlush(invoice);
    return toRecord(invoice);
  }

  @Transactional(readOnly = true)
  public List<LeaseRecord> getListingLeases(int landlordId, int listingId) {
    listingRepository.findById(listingId)
        .filter(listing -> listing.getLandlordId() == landlordId)
        .orElseThrow(() -> new ListingNotFoundException(listingId));
    return leaseRepository.findByListingId(listingId).stream()
        .map(this::toLeaseRecord)
        .toList();
  }

  @Transactional(readOnly = true)
  public LeaseCancellationRecord previewCancel(int tenantId, int leaseId) {
    var lease = findLeaseToCancel(tenantId, leaseId);
    var today = LocalDate.now(DENMARK);
    var invoices = invoiceRepository.findByLeaseIdOrderByPeriodStart(leaseId);
    return cancellation(lease, invoices, monthsPaidByDeposit(lease, invoices, today), today);
  }

  @Transactional
  public LeaseCancellationRecord cancel(int tenantId, int leaseId) {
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

    if (RENTED.equals(listing.getStatus()) && !getRentOptions(listing.getId()).isEmpty()) {
      listing.setStatus(AVAILABLE);
      listingRepository.save(listing);
    }
    return result;
  }

  // cancelled 15 March -> ends 31 May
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

  // unpaid months the deposit can pay for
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

  // Who rents what in all the landlord's listings. Leases that have ended are left out.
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
        .toList();

    // all the tenants in one query, not one query per lease
    var names = new HashMap<Integer, String>();
    for (var tenant : accountRepository.findAllById(leases.stream().map(LeaseEntity::getTenantId).toList())) {
      names.put(tenant.getId(), tenant.getFirstName() + " " + tenant.getLastName());
    }
    return leases.stream()
        .map(lease -> new RentedApartmentRecord(lease.getPeriodId(), lease.getApartmentNumber(),
            names.get(lease.getTenantId())))
        .toList();
  }

  static List<String> apartmentOptions(String numbers) {
    if (numbers == null || numbers.isBlank()) return List.of("");
    return Arrays.stream(numbers.split(",")).map(String::strip).toList();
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

  // The month after the last paid one, or null when the lease has no months left.
  // Without any invoice the first month is next, and it includes the deposit.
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

  // DKK -> øre: 3500.50 -> 350050
  private static long toOre(BigDecimal dkk) {
    return dkk.movePointRight(2).longValueExact();
  }
}
