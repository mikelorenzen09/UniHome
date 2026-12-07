package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.LeaseEntity;
import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.ListingPageRecord;
import dk.via.unihome.datatier.model.ListingImageEntity;
import dk.via.unihome.datatier.model.ListingImageRecord;
import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.ListingUpdateRecord;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

@Service
public class ListingService {

  // status of a listing
  private static final String AVAILABLE = "AVAILABLE";
  private static final String WITHDRAWN = "WITHDRAWN";
  // status of a unit and of a rental period
  private static final String PUBLISHED = "PUBLISHED";
  private static final String OFFERED = "OFFERED";
  // higher and later than any real price and start date, for a search without that filter
  private static final BigDecimal ANY_PRICE = new BigDecimal("999999999999");
  private static final LocalDate ANY_START = LocalDate.of(9999, 12, 31);
  private static final String RENTED = "RENTED";

  private final ListingRepository listingRepository;
  private final AccountRepository accountRepository;
  private final SavedListingRepository savedListingRepository;
  private final ListingImageRepository listingImageRepository;
  private final LeaseRepository leaseRepository;
  private final MessageRepository messageRepository;
  private final InvoiceRepository invoiceRepository;
  private final AnnouncementRepository announcementRepository;
  private final UnitRepository unitRepository;
  private final RentalPeriodRepository rentalPeriodRepository;
  private final NotificationRepository notificationRepository;

  public ListingService(ListingRepository listingRepository, AccountRepository accountRepository,
                        SavedListingRepository savedListingRepository, ListingImageRepository listingImageRepository,
                        LeaseRepository leaseRepository, MessageRepository messageRepository,
                        InvoiceRepository invoiceRepository, AnnouncementRepository announcementRepository,
                        UnitRepository unitRepository, RentalPeriodRepository rentalPeriodRepository,
                        NotificationRepository notificationRepository) {
    this.listingRepository = listingRepository;
    this.accountRepository = accountRepository;
    this.savedListingRepository = savedListingRepository;
    this.listingImageRepository = listingImageRepository;
    this.leaseRepository = leaseRepository;
    this.messageRepository = messageRepository;
    this.invoiceRepository = invoiceRepository;
    this.announcementRepository = announcementRepository;
    this.unitRepository = unitRepository;
    this.rentalPeriodRepository = rentalPeriodRepository;
    this.notificationRepository = notificationRepository;
  }

  public ListingRecord createListing(int landlordId, ListingRecord draft) {
    // Only an existing landlord account may publish (FR06 ALT*2)
    requireLandlord(landlordId);

    var listing = new ListingEntity();
    listing.setLandlordId(landlordId);
    listing.setListingType(draft.type());
    listing.setTitle(draft.title());
    listing.setDescription(draft.description());
    listing.setStreet(draft.street());
    listing.setPostalCode(draft.postalCode());
    listing.setCity(draft.city());
    listing.setStatus(AVAILABLE);

    for (var unitDraft : draft.units()) {
      var unit = new UnitEntity();
      copyDetails(unitDraft, unit);
      unit.setStatus(PUBLISHED);
      for (var periodDraft : unitDraft.periods()) {
        unit.addPeriod(newPeriod(periodDraft));
      }
      listing.addUnit(unit);
    }

    // One save call: the cascade saves the units and periods with the listing,
    // so they are stored together or not at all (FR06 ALT*3)
    return toRecord(listingRepository.saveAndFlush(listing));
  }

  // The listings with something free to rent, newest first
  public List<ListingRecord> getListings() {
    return listingRepository.findByStatusOrderByIdDesc(AVAILABLE).stream()
        .map(this::toRecord)
        .toList();
  }

  // Also finds a rented listing, so its tenant and landlord can still open it
  public ListingRecord getListingById(int id) {
    return listingRepository.findByIdAndStatusNot(id, WITHDRAWN)
        .map(this::toRecord)
        .orElse(null);
  }

  public boolean saveListing(int tenantId, int listingId) {
    requireTenant(tenantId);
    if (getListingById(listingId) == null) return false;
    if (savedListingRepository.existsByTenantIdAndListingIdAndUnitIdIsNull(tenantId, listingId)) return true;
    try {
      savedListingRepository.saveAndFlush(new SavedListingEntity(tenantId, listingId));
    } catch (DataIntegrityViolationException e) {
      // A second click saved it a moment earlier: the unique index refused the duplicate, which is fine
    }
    return true;
  }

  @Transactional
  public void unsaveListing(int tenantId, int listingId) {
    savedListingRepository.deleteByTenantIdAndListingIdAndUnitIdIsNull(tenantId, listingId);
  }

  public List<ListingRecord> getSavedListings(int tenantId) {
    requireTenant(tenantId);
    var listingIds = savedListingRepository.findByTenantIdAndUnitIdIsNullOrderByIdDesc(tenantId).stream()
        .map(SavedListingEntity::getListingId)
        .toList();
    return listingRepository.findAllById(listingIds).stream()
        .filter(listing -> !WITHDRAWN.equals(listing.getStatus()))
        // newest first
        .sorted(Comparator.comparingInt(listing -> listingIds.indexOf(listing.getId())))
        .map(this::toRecord)
        .toList();
  }

  // One page of available listings, newest first. Pages start at 1.
  // A city ("" for all) keeps only listings whose city contains that text, ignoring letter case.
  // A max price (0 for any) is the monthly total, rent + utilities. A move-in date (null for any) keeps only
  // homes with a free rental period that includes that day.
  public ListingPageRecord getListingsPage(int page, int pageSize, String city, long maxPriceOre, LocalDate moveIn) {
    if (page < 1 || pageSize < 1 || pageSize > 100) {
      throw new IllegalArgumentException("Page must be 1 or more and page size between 1 and 100");
    }
    var search = city == null ? "" : city.strip();
    if (search.length() > 100) {
      throw new IllegalArgumentException("City can be at most 100 characters");
    }
    if (maxPriceOre < 0) {
      throw new IllegalArgumentException("The max price can't be negative");
    }
    // PageRequest counts pages from 0
    var pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "id"));
    Page<ListingEntity> result;
    if (maxPriceOre > 0 || moveIn != null) {
      // a filter that isn't used gets a value that every period passes
      var maxPrice = maxPriceOre > 0 ? toDkk(maxPriceOre) : ANY_PRICE;
      var startBy = moveIn != null ? moveIn : ANY_START;
      // a period that has ended can't be rented, whatever the move-in date
      var today = LocalDate.now();
      var endAfter = moveIn != null && moveIn.isAfter(today) ? moveIn : today;
      result = listingRepository.findByFilter(AVAILABLE, search, maxPrice, startBy, endAfter, pageable);
    } else if (search.isEmpty()) {
      result = listingRepository.findByStatus(AVAILABLE, pageable);
    } else {
      result = listingRepository.findByStatusAndCityContainingIgnoreCase(AVAILABLE, search, pageable);
    }
    var listings = result.getContent().stream()
        .map(this::toRecord)
        .toList();
    return new ListingPageRecord(listings, page, pageSize, result.getTotalElements(), result.getTotalPages());
  }

  // The cities with available listings, each once and sorted. The same city can be stored with
  // different letter case ("Horsens", "horsens"), so they are merged, keeping a capitalised spelling.
  public List<String> getCities() {
    var cities = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
    for (var city : listingRepository.findCitiesByStatus(AVAILABLE)) {
      var name = city.strip();
      if (name.isEmpty()) continue;
      cities.merge(name, name, (kept, other) -> Character.isUpperCase(kept.charAt(0)) ? kept : other);
    }
    return List.copyOf(cities.values());
  }

  // The listings the landlord has posted, rented ones too, newest first
  public List<ListingRecord> getLandlordListings(int landlordId) {
    requireLandlord(landlordId);
    return listingRepository.findByLandlordIdAndStatusNotOrderByIdDesc(landlordId, WITHDRAWN).stream()
        .map(this::toRecord)
        .toList();
  }

  @Transactional
  public ListingImageRecord addImage(int landlordId, int listingId, String contentType, byte[] data, boolean main) {
    requireLandlord(landlordId);
    var listing = listingRepository.findById(listingId).orElse(null);
    if (listing == null) return null;
    if (listing.getLandlordId() != landlordId) throw new NotALandlordException(landlordId);

    if (main) listingImageRepository.clearMain(listingId);

    var image = new ListingImageEntity();
    image.setListingId(listingId);
    image.setContentType(contentType);
    image.setData(data);
    image.setMain(main);
    return toImageRecord(listingImageRepository.save(image));
  }

  public boolean deleteImage(int landlordId, int listingId, int imageId) {
    requireLandlord(landlordId);
    var listing = listingRepository.findById(listingId).orElse(null);
    if (listing == null) return false;
    if (listing.getLandlordId() != landlordId) throw new NotALandlordException(landlordId);

    var image = listingImageRepository.findByIdAndListingId(imageId, listingId).orElse(null);
    if (image == null) return false;
    listingImageRepository.delete(image);
    return true;
  }

  public ListingImageRecord getImage(int listingId, int imageId) {
    return listingImageRepository.findByIdAndListingId(imageId, listingId)
        .map(ListingService::toImageRecord)
        .orElse(null);
  }

  private static ListingImageRecord toImageRecord(ListingImageEntity image) {
    return new ListingImageRecord(image.getId(), image.getListingId(), image.getContentType(), image.getData(),
        image.isMain());
  }

  // Changes the landlord's listing. Units and periods are matched by id: an id of 0 is new,
  // and any unit or period left out of the draft is deleted. A listing that is rented cannot be changed.
  @Transactional
  public ListingUpdateRecord updateListing(int landlordId, ListingRecord draft) {
    requireLandlord(landlordId);
    var listing = findOwnListing(landlordId, draft.id());
    var today = LocalDate.now();
    requireNotRented(listing, today);
    if (!listing.getListingType().equals(draft.type()))
      throw new IllegalArgumentException("The type of a listing cannot be changed");

    listing.setTitle(draft.title());
    listing.setDescription(draft.description());
    listing.setStreet(draft.street());
    listing.setPostalCode(draft.postalCode());
    listing.setCity(draft.city());

    var wasRented = RENTED.equals(listing.getStatus());
    // its last lease has ended, so it can be rented again
    listing.setStatus(AVAILABLE);

    var published = new HashMap<Integer, UnitEntity>();
    listing.getUnits().stream()
        .filter(unit -> PUBLISHED.equals(unit.getStatus()))
        .forEach(unit -> published.put(unit.getId(), unit));
    var kept = new HashSet<Integer>();
    var removedPeriods = new ArrayList<RentalPeriodEntity>();

    for (var unitDraft : draft.units()) {
      UnitEntity unit;
      if (unitDraft.id() == 0) {
        unit = new UnitEntity();
        unit.setStatus(PUBLISHED);
        listing.addUnit(unit);
      } else {
        unit = published.get(unitDraft.id());
        if (unit == null || !kept.add(unit.getId()))
          throw new IllegalArgumentException("Unit [%d] is not part of listing [%d]".formatted(unitDraft.id(), listing.getId()));
      }
      copyDetails(unitDraft, unit);
      removedPeriods.addAll(updatePeriods(unit, unitDraft.periods()));
    }

    var removedUnits = published.values().stream()
        .filter(unit -> !kept.contains(unit.getId()))
        .toList();
    var removedUnitIds = removedUnits.stream().map(UnitEntity::getId).toList();
    var removedPeriodIds = new ArrayList<>(removedPeriods.stream().map(RentalPeriodEntity::getId).toList());
    removedUnits.forEach(unit -> removedPeriodIds.addAll(periodIds(unit)));

    // rows that point at the removed units and periods go first, then the periods and units themselves
    deleteEndedLeases(removedPeriodIds, today);
    if (!removedUnitIds.isEmpty()) {
      savedListingRepository.deleteByUnitIdIn(removedUnitIds);
      notificationRepository.deleteByUnitIdIn(removedUnitIds);
    }
    // out of the sets too, or saving the listing (cascade = ALL) would try to save them again
    removedPeriods.forEach(period -> period.getUnit().getPeriods().remove(period));
    removedUnits.forEach(unit -> listing.getUnits().remove(unit));
    rentalPeriodRepository.deleteAll(removedPeriods);
    // deleting a unit also deletes its periods (cascade = ALL on UnitEntity.periods)
    unitRepository.deleteAll(removedUnits);

    var saved = listingRepository.saveAndFlush(listing);
    var notified = wasRented ? notifySavers(saved) : List.<Integer>of();
    return new ListingUpdateRecord(toRecord(saved), notified);
  }

  // deletes the listing from the database
  // a listing that is rented cannot be deleted
  @Transactional
  public void deleteListing(int landlordId, int listingId) {
    requireLandlord(landlordId);
    var listing = listingRepository.findOwnedListingForUpdate(landlordId, listingId)
        .filter(owned -> !WITHDRAWN.equals(owned.getStatus()))
        .orElseThrow(() -> new ListingNotFoundException(listingId));
    var today = LocalDate.now();
    requireNotRented(listing, today);

    deleteEndedLeases(listing.getUnits().stream().flatMap(unit -> periodIds(unit).stream()).toList(), today);
    savedListingRepository.deleteByListingId(listingId);
    var unitIds = listing.getUnits().stream().map(UnitEntity::getId).toList();
    if (!unitIds.isEmpty()) notificationRepository.deleteByUnitIdIn(unitIds);
    announcementRepository.deleteByListingId(listingId);
    listingRepository.delete(listing);
  }

  // Ended leases of these periods, with their messages and invoices
  // a lease that is still running is kept, so if one was signed after requireNotRented, deleting its period fails and all is rolled back
  private void deleteEndedLeases(Collection<Integer> periodIds, LocalDate today) {
    if (periodIds.isEmpty()) return;
    var ended = leaseRepository.findByPeriodIdIn(periodIds).stream()
        .filter(lease -> !lease.getEndDate().isAfter(today))
        .toList();
    if (ended.isEmpty()) return;
    var leaseIds = ended.stream().map(LeaseEntity::getId).toList();
    messageRepository.deleteByLeaseIdIn(leaseIds);
    invoiceRepository.deleteByLeaseIdIn(leaseIds);
    leaseRepository.deleteAll(ended);
  }

  private static List<Integer> periodIds(UnitEntity unit) {
    return unit.getPeriods().stream().map(RentalPeriodEntity::getId).toList();
  }

  // rented = a lease that hasn't ended yet, like LeaseService counts an ended period
  private void requireNotRented(ListingEntity listing, LocalDate today) {
    leaseRepository.findByListingId(listing.getId()).stream()
        .map(LeaseEntity::getEndDate)
        .filter(end -> end.isAfter(today))
        .max(Comparator.naturalOrder())
        .ifPresent(end -> {
          throw new AlreadyRentedException("This listing is rented until %s, so it can't be changed or deleted."
              .formatted(end));
        });
  }

  // a listing of this landlord that isn't withdrawn
  private ListingEntity findOwnListing(int landlordId, int listingId) {
    return listingRepository.findByIdAndStatusNot(listingId, WITHDRAWN)
        .filter(listing -> listing.getLandlordId() == landlordId)
        .orElseThrow(() -> new ListingNotFoundException(listingId));
  }

  // returns the ids of the tenants who were notified
  private List<Integer> notifySavers(ListingEntity listing) {
    var savers = savedListingRepository.findByListingIdAndUnitIdIsNull(listing.getId());
    if (savers.isEmpty()) return List.of();

    var unitId = listing.getUnits().stream()
        .filter(unit -> PUBLISHED.equals(unit.getStatus()))
        .findFirst()
        .orElseThrow()
        .getId();

    // Instant here, not LocalDate because a date-only value would clash
    // with the unique key if the listing frees up e.g. twice in one day
    var now = Instant.now();
    var content = "Your saved apartment in " + listing.getTitle() + " is available to rent again.";

    for (var saver : savers) {
      notificationRepository.save(new NotificationEntity(saver.getTenantId(), unitId, content, now));
    }
    return savers.stream().map(SavedListingEntity::getTenantId).toList();
  }

  // returns the periods left out of the drafts, which the caller deletes
  private static List<RentalPeriodEntity> updatePeriods(UnitEntity unit, List<RentalPeriodRecord> drafts) {
    var offered = new HashMap<Integer, RentalPeriodEntity>();
    unit.getPeriods().stream()
        .filter(period -> OFFERED.equals(period.getStatus()))
        .forEach(period -> offered.put(period.getId(), period));
    var kept = new HashSet<Integer>();

    for (var draft : drafts) {
      if (draft.id() == 0) {
        unit.addPeriod(newPeriod(draft));
        continue;
      }
      var period = offered.get(draft.id());
      if (period == null || !kept.add(period.getId()))
        throw new IllegalArgumentException("Rental period [%d] is not part of this unit".formatted(draft.id()));
      period.setStartDate(draft.startDate());
      period.setEndDate(draft.endDate());
    }

    return offered.values().stream()
        .filter(period -> !kept.contains(period.getId()))
        .toList();
  }

  private static void copyDetails(UnitRecord draft, UnitEntity unit) {
    unit.setName(draft.name());
    unit.setSize(draft.sizeM2());
    unit.setFurnished(draft.furnished());
    unit.setNumberOfRooms(draft.numberOfRooms());
    unit.setMonthlyRent(toDkk(draft.monthlyRentOre()));
    unit.setFixedUtilities(toDkk(draft.fixedUtilitiesOre()));
    unit.setDeposit(toDkk(draft.depositOre()));
    unit.setQuantity(draft.quantity());
    unit.setApartmentNumbers(String.join(", ", draft.apartmentNumbers()));
  }

  private static RentalPeriodEntity newPeriod(RentalPeriodRecord draft) {
    var period = new RentalPeriodEntity();
    period.setStartDate(draft.startDate());
    period.setEndDate(draft.endDate());
    period.setStatus(OFFERED);
    return period;
  }

  private void requireLandlord(int accountId) {
    accountRepository.findById(accountId)
        .filter(account -> "LANDLORD".equals(account.getRole()))
        .orElseThrow(() -> new NotALandlordException(accountId));
  }

  private void requireTenant(int accountId) {
    accountRepository.findById(accountId)
        .filter(account -> "TENANT".equals(account.getRole()))
        .orElseThrow(() -> new NotATenantException(accountId));
  }

  // Convert entities to plain records, so the gRPC layer never sees JPA entities.
  // Only published units and offered periods are shown.
  private ListingRecord toRecord(ListingEntity listing) {
    var units = listing.getUnits().stream()
        .filter(unit -> PUBLISHED.equals(unit.getStatus()))
        .map(unit -> new UnitRecord(unit.getId(), unit.getName(), unit.getSize(), unit.isFurnished(),
            unit.getNumberOfRooms(), toOre(unit.getMonthlyRent()), toOre(unit.getFixedUtilities()),
            toOre(unit.getDeposit()), unit.getQuantity(), splitNumbers(unit.getApartmentNumbers()),
            unit.getPeriods().stream()
                .filter(period -> OFFERED.equals(period.getStatus()))
                .map(period -> new RentalPeriodRecord(period.getId(), period.getStartDate(), period.getEndDate()))
                .toList()))
        .toList();
    return new ListingRecord(listing.getId(), listing.getLandlordId(), listing.getListingType(),
        listing.getTitle(), listing.getDescription(),
        listing.getStreet(), listing.getPostalCode(), listing.getCity(), units,
        listingImageRepository.findImageIds(listing.getId()),
        listingImageRepository.findMainImageIds(listing.getId()).stream().findFirst().orElse(0));
  }

  // "1, 2, 3" -> ["1", "2", "3"]; "" -> []
  private static List<String> splitNumbers(String numbers) {
    if (numbers == null || numbers.isBlank()) return List.of();
    return Arrays.stream(numbers.split(",")).map(String::strip).toList();
  }

  // øre -> DKK: 350050 -> 3500.50
  private static BigDecimal toDkk(long ore) {
    return BigDecimal.valueOf(ore, 2);
  }

  // DKK -> øre: 3500.50 -> 350050
  private static long toOre(BigDecimal dkk) {
    return dkk.movePointRight(2).longValueExact();
  }
}
