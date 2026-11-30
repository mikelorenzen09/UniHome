package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.RentalPeriodEntity;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.UnitEntity;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@Service
public class ListingService {

  private static final String PUBLISHED = "PUBLISHED";
  private static final String OFFERED = "OFFERED";

  private final ListingRepository listingRepository;
  private final AccountRepository accountRepository;

  public ListingService(ListingRepository listingRepository, AccountRepository accountRepository) {
    this.listingRepository = listingRepository;
    this.accountRepository = accountRepository;
  }

  public ListingRecord createListing(int landlordId, ListingRecord draft) {
    // Only an existing landlord account may publish (FR06 ALT*2)
    var landlord = accountRepository.findById(landlordId)
        .filter(account -> "LANDLORD".equals(account.getRole()))
        .orElseThrow(() -> new NotALandlordException(landlordId));

    var listing = new ListingEntity();
    listing.setLandlordId(landlord.getId());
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
        .map(ListingService::toRecord)
        .toList();
  }

  public ListingRecord getListingById(int id) {
    return listingRepository.findByIdAndStatus(id, PUBLISHED)
        .map(ListingService::toRecord)
        .orElse(null);
  }

  // Convert entities to plain records, so the gRPC layer never sees JPA entities.
  // Only published units and offered periods are shown.
  private static ListingRecord toRecord(ListingEntity listing) {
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
        listing.getStreet(), listing.getPostalCode(), listing.getCity(), units);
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
