package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.ListingImageEntity;
import dk.via.unihome.datatier.model.ListingImageRecord;
import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodEntity;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.SavedListingEntity;
import dk.via.unihome.datatier.model.UnitEntity;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.ListingImageRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Service
public class ListingService {

  private static final String PUBLISHED = "PUBLISHED";
  private static final String OFFERED = "OFFERED";

  private final ListingRepository listingRepository;
  private final AccountRepository accountRepository;
  private final SavedListingRepository savedListingRepository;
  private final ListingImageRepository listingImageRepository;

  public ListingService(ListingRepository listingRepository, AccountRepository accountRepository,
                        SavedListingRepository savedListingRepository, ListingImageRepository listingImageRepository) {
    this.listingRepository = listingRepository;
    this.accountRepository = accountRepository;
    this.savedListingRepository = savedListingRepository;
    this.listingImageRepository = listingImageRepository;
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
    listing.setStatus(PUBLISHED);

    for (var unitDraft : draft.units()) {
      var unit = new UnitEntity();
      unit.setName(unitDraft.name());
      unit.setSize(unitDraft.sizeM2());
      unit.setFurnished(unitDraft.furnished());
      unit.setNumberOfRooms(unitDraft.numberOfRooms());
      unit.setMonthlyRent(toDkk(unitDraft.monthlyRentOre()));
      unit.setFixedUtilities(toDkk(unitDraft.fixedUtilitiesOre()));
      unit.setDeposit(toDkk(unitDraft.depositOre()));
      unit.setQuantity(unitDraft.quantity());
      unit.setApartmentNumbers(String.join(", ", unitDraft.apartmentNumbers()));
      unit.setStatus(PUBLISHED);
      for (var periodDraft : unitDraft.periods()) {
        var period = new RentalPeriodEntity();
        period.setStartDate(periodDraft.startDate());
        period.setEndDate(periodDraft.endDate());
        period.setStatus(OFFERED);
        unit.addPeriod(period);
      }
      listing.addUnit(unit);
    }

    // One save call: the cascade saves the units and periods with the listing,
    // so they are stored together or not at all (FR06 ALT*3)
    return toRecord(listingRepository.saveAndFlush(listing));
  }

  public List<ListingRecord> getListings() {
    return listingRepository.findByStatusOrderByIdDesc(PUBLISHED).stream()
        .map(this::toRecord)
        .toList();
  }

  public ListingRecord getListingById(int id) {
    return listingRepository.findByIdAndStatus(id, PUBLISHED)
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
        .filter(listing -> PUBLISHED.equals(listing.getStatus()))
        // newest first
        .sorted(Comparator.comparingInt(listing -> listingIds.indexOf(listing.getId())))
        .map(this::toRecord)
        .toList();
  }

  // The listings the landlord has posted, newest first
  public List<ListingRecord> getLandlordListings(int landlordId) {
    requireLandlord(landlordId);
    return listingRepository.findByLandlordIdOrderByIdDesc(landlordId).stream()
        .map(this::toRecord)
        .toList();
  }

  public ListingImageRecord addImage(int landlordId, int listingId, String contentType, byte[] data, boolean main) {
    requireLandlord(landlordId);
    var listing = listingRepository.findById(listingId).orElse(null);
    if (listing == null) return null;
    if (listing.getLandlordId() != landlordId) throw new NotALandlordException(landlordId);

    var image = new ListingImageEntity();
    image.setListingId(listingId);
    image.setContentType(contentType);
    image.setData(data);
    image.setMain(main);
    return toImageRecord(listingImageRepository.save(image));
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
        listingImageRepository.findImageIds(listing.getId()));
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
