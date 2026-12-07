package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.InvoiceEntity;
import dk.via.unihome.datatier.model.InvoiceRecord;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

@Service
public class LeaseService {

  // status of a listing
  private static final String RENTED = "RENTED";
  private static final String WITHDRAWN = "WITHDRAWN";
  // status of a unit and of a rental period
  private static final String PUBLISHED = "PUBLISHED";
  private static final String OFFERED = "OFFERED";
  private static final ZoneId DENMARK = ZoneId.of("Europe/Copenhagen");

  private final ListingRepository listingRepository;
  private final AccountRepository accountRepository;
  private final LeaseRepository leaseRepository;
  private final InvoiceRepository invoiceRepository;

  public LeaseService(ListingRepository listingRepository, AccountRepository accountRepository,
                      LeaseRepository leaseRepository, InvoiceRepository invoiceRepository) {
    this.listingRepository = listingRepository;
    this.accountRepository = accountRepository;
    this.leaseRepository = leaseRepository;
    this.invoiceRepository = invoiceRepository;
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

    var lease = new LeaseEntity();
    lease.setPeriodId(period.getId());
    lease.setTenantId(tenantId);
    lease.setApartmentNumber(number);
    lease.setStartDate(period.getStartDate());
    lease.setEndDate(period.getEndDate());
    lease.setOriginalEndDate(period.getEndDate());
    lease.setMonthlyRent(unit.getMonthlyRent());
    lease.setFixedUtilities(unit.getFixedUtilities());
    lease.setDeposit(unit.getDeposit());
    lease.setContractText(contract(listing, unit, number, period));
    lease.setAcceptedAt(OffsetDateTime.now());
    // the unique index stops two leases on the same apartment
    leaseRepository.saveAndFlush(lease);

    // nothing left to rent: the listing disappears from Browse homes
    if (getRentOptions(listingId).isEmpty()) {
      listing.setStatus(RENTED);
      listingRepository.save(listing);
    }

    var firstMonthEnd = period.getStartDate().plusMonths(1);
    var invoice = new InvoiceEntity();
    invoice.setLeaseId(lease.getId());
    invoice.setPeriodStart(period.getStartDate());
    invoice.setPeriodEnd(firstMonthEnd.isBefore(period.getEndDate()) ? firstMonthEnd : period.getEndDate());
    invoice.setDueDate(today);
    invoice.setRentAmount(unit.getMonthlyRent());
    invoice.setUtilitiesAmount(unit.getFixedUtilities());
    invoice.setDepositAmount(unit.getDeposit());
    invoice.setPaidAt(OffsetDateTime.now());
    invoiceRepository.save(invoice);

    return toRecord(lease);
  }

  public List<LeaseRecord> getTenantLeases(int tenantId) {
    return leaseRepository.findByTenantIdOrderByStartDateDesc(tenantId).stream()
        .map(LeaseService::toRecord)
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

  public List<LeaseRecord> getListingLeases(int landlordId, int listingId) {
    listingRepository.findById(listingId)
        .filter(listing -> listing.getLandlordId() == landlordId)
        .orElseThrow(() -> new ListingNotFoundException(listingId));
    return leaseRepository.findByListingId(listingId).stream()
        .map(LeaseService::toRecord)
        .toList();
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

  private static String contract(ListingEntity listing, UnitEntity unit, String number, RentalPeriodEntity period) {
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
        unit.getName(), number.isEmpty() ? "" : ", number " + number, period.getStartDate(), period.getEndDate(),
        unit.getMonthlyRent(), unit.getFixedUtilities(), unit.getDeposit());
  }

  private static LeaseRecord toRecord(LeaseEntity lease) {
    return new LeaseRecord(lease.getId(), lease.getPeriodId(), lease.getTenantId(), lease.getApartmentNumber(),
        lease.getStartDate(), lease.getEndDate(), toOre(lease.getMonthlyRent()), toOre(lease.getFixedUtilities()),
        toOre(lease.getDeposit()), lease.getContractText());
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
