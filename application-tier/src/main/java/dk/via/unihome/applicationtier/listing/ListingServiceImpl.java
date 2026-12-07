package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.client.ListingClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher.NotificationsCreatedEvent;
import dk.via.unihome.generated.Listing;
import dk.via.unihome.generated.ListingType;
import dk.via.unihome.generated.RentalPeriod;
import dk.via.unihome.generated.Unit;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ListingServiceImpl implements ListingService {

    private static final ZoneId DENMARK = ZoneId.of("Europe/Copenhagen");

    private final ListingClient listingClient;
    private final ListingValidator validator;
    private final NotificationEventPublisher notificationEvents;

    @Override
    public ListingDto createListing(int landlordId, CreateListingDto dto) {
        var errors = validator.validate(dto, LocalDate.now(DENMARK));
        if (!errors.isEmpty()) throw new InvalidListingException(errors);

        try {
            return toDto(listingClient.createListing(landlordId, toProto(dto)));
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotALandlordException();
            if (e.getStatus().getCode() == Status.Code.INVALID_ARGUMENT)
                throw new InvalidListingException(List.of(new FieldErrorDto("", "The listing could not be saved. Check the details.")));
            // UNAVAILABLE, DEADLINE_EXCEEDED, INTERNAL...: the save may or may not have happened
            throw new SaveNotConfirmedException(e);
        }
    }

    @Override
    public List<ListingDto> getListings() {
        return listingClient.getListings().stream().map(ListingServiceImpl::toDto).toList();
    }

    @Override
    public ListingPageDto getListingsPage(int page, int pageSize, String city, int maxPrice, LocalDate moveIn) {
        // Out-of-range values from the URL are adjusted instead of failing the page
        var safePage = Math.max(1, page);
        var safeSize = Math.clamp(pageSize, 1, 50);
        var search = city == null ? "" : city.strip();
        if (search.length() > 100) search = search.substring(0, 100);
        var maxPriceOre = Math.max(0, maxPrice) * 100L;
        var moveInDate = moveIn == null ? "" : moveIn.toString();
        var result = listingClient.getListingsPage(safePage, safeSize, search, maxPriceOre, moveInDate);
        var listings = result.getListingsList().stream().map(ListingServiceImpl::toDto).toList();
        return new ListingPageDto(listings, result.getPage(), result.getPageSize(), result.getTotalCount(),
                result.getTotalPages());
    }

    @Override
    public List<String> getCities() {
        return listingClient.getCities();
    }

    @Override
    public Optional<ListingDto> getListing(int id) {
        return listingClient.getListing(id).map(ListingServiceImpl::toDto);
    }

    @Override
    public boolean saveListing(int tenantId, int listingId) {
        try {
            listingClient.saveListing(tenantId, listingId);
            return true;
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotATenantException();
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) return false;
            throw e;
        }
    }

    @Override
    public void unsaveListing(int tenantId, int listingId) {
        listingClient.unsaveListing(tenantId, listingId);
    }

    @Override
    public List<ListingDto> getSavedListings(int tenantId) {
        try {
            return listingClient.getSavedListings(tenantId).stream().map(ListingServiceImpl::toDto).toList();
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotATenantException();
            throw e;
        }
    }

    @Override
    public List<ListingDto> getLandlordListings(int landlordId) {
        try {
            return listingClient.getLandlordListings(landlordId).stream().map(ListingServiceImpl::toDto).toList();
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotALandlordException();
            throw e;
        }
    }

    @Override
    public Optional<Integer> addImage(int landlordId, int listingId, String contentType, byte[] data, boolean main) {
        var errors = validator.validateImage(contentType, data.length);
        if (!errors.isEmpty()) throw new InvalidListingException(errors);

        try {
            return Optional.of(listingClient.addListingImage(landlordId, listingId, contentType, data, main).getId());
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotALandlordException();
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) return Optional.empty();
            throw e;
        }
    }

    @Override
    public ListingDto updateListing(int landlordId, int listingId, CreateListingDto dto) {
        var errors = validator.validateEdit(dto, LocalDate.now(DENMARK));
        if (!errors.isEmpty()) throw new InvalidListingException(errors);

        try {
            var listing = toProto(dto).toBuilder().setId(listingId).build();
            var response = listingClient.updateListing(landlordId, listing);
            if (response.getNotifiedTenantIdsCount() > 0) {
                notificationEvents.notificationsCreated(
                        new NotificationsCreatedEvent(listingId, response.getNotifiedTenantIdsList()));
            }
            return toDto(response.getListing());
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case PERMISSION_DENIED -> throw new NotALandlordException();
                case NOT_FOUND -> throw new ListingNotFoundException();
                case INVALID_ARGUMENT -> throw new InvalidListingException(
                        List.of(new FieldErrorDto("", "The changes could not be saved. Check the details.")));
                case FAILED_PRECONDITION -> throw new InvalidListingException(
                        List.of(new FieldErrorDto("", e.getStatus().getDescription())));
                default -> throw new SaveNotConfirmedException(e);
            }
        }
    }

    @Override
    public Optional<ListingImageDto> getImage(int listingId, int imageId) {
        return listingClient.getListingImage(listingId, imageId)
                .map(image -> new ListingImageDto(image.getContentType(), image.getData().toByteArray()));
    }

    @Override
    public boolean deleteImage(int landlordId, int listingId, int imageId) {
        try {
            listingClient.deleteListingImage(landlordId, listingId, imageId);
            return true;
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotALandlordException();
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) return false;
            throw e;
        }
    }

    @Override
    public void deleteListing(int landlordId, int listingId) {
        try {
            listingClient.deleteListing(landlordId, listingId);
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.PERMISSION_DENIED) throw new NotALandlordException();
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) throw new ListingNotFoundException();
            if (e.getStatus().getCode() == Status.Code.FAILED_PRECONDITION)
                throw new ListingRentedException(e.getStatus().getDescription());
            throw new SaveNotConfirmedException(e);
        }
    }

    private static Listing toProto(CreateListingDto dto) {
        var listing = Listing.newBuilder()
                .setType(ListingType.valueOf(dto.type()))
                .setTitle(dto.title().strip())
                .setDescription(dto.description().strip())
                .setStreet(dto.street().strip())
                .setPostalCode(dto.postalCode().strip())
                .setCity(dto.city().strip());
        var isBuilding = "BUILDING".equals(dto.type());
        for (var unitDto : dto.units()) {
            var numbers = unitDto.apartmentNumbers() == null ? List.<String>of() : unitDto.apartmentNumbers();
            var unit = Unit.newBuilder()
                    .setName(unitDto.name().strip())
                    .setSizeM2(unitDto.sizeM2())
                    .setFurnished(Boolean.TRUE.equals(unitDto.furnished()))
                    .setNumberOfRooms(unitDto.numberOfRooms() == null ? 0 : unitDto.numberOfRooms())
                    .setMonthlyRentOre(toOre(unitDto.monthlyRent()))
                    .setFixedUtilitiesOre(toOre(unitDto.fixedUtilities()))
                    .setDepositOre(toOre(unitDto.deposit()))
                    // a standalone apartment is always one apartment
                    .setQuantity(isBuilding ? unitDto.quantity() : 1)
                    .addAllApartmentNumbers(numbers.stream().map(String::strip).toList())
                    // id is 0 for new units
                    .setId(unitDto.id() == null ? 0 : unitDto.id());
            for (var periodDto : unitDto.periods()) {
                unit.addPeriods(RentalPeriod.newBuilder()
                        .setId(periodDto.id() == null ? 0 : periodDto.id())
                        .setStartDate(periodDto.startDate().strip())
                        .setEndDate(periodDto.endDate().strip()));
            }
            listing.addUnits(unit);
        }
        return listing.build();
    }

    private static ListingDto toDto(Listing listing) {
        var units = listing.getUnitsList().stream()
                .map(unit -> new UnitDto(unit.getId(), unit.getName(), unit.getSizeM2(), unit.getFurnished(),
                        unit.getNumberOfRooms() == 0 ? null : unit.getNumberOfRooms(),
                        toDkk(unit.getMonthlyRentOre()), toDkk(unit.getFixedUtilitiesOre()), toDkk(unit.getDepositOre()),
                        toDkk(unit.getMonthlyRentOre() + unit.getFixedUtilitiesOre()),
                        unit.getQuantity(), unit.getApartmentNumbersList(),
                        unit.getPeriodsList().stream()
                                .map(period -> new RentalPeriodDto(period.getId(), period.getStartDate(), period.getEndDate()))
                                .toList()))
                .toList();
        return new ListingDto(listing.getId(), listing.getLandlordId(), listing.getType().name(), listing.getTitle(),
                listing.getDescription(), listing.getStreet(), listing.getPostalCode(), listing.getCity(), units,
                listing.getImageIdsList(), listing.getMainImageId());
    }

    // DKK -> øre: 3500.50 -> 350050
    private static long toOre(BigDecimal dkk) {
        return dkk.movePointRight(2).longValueExact();
    }

    // øre -> DKK: 350050 -> 3500.50
    private static BigDecimal toDkk(long ore) {
        return BigDecimal.valueOf(ore, 2);
    }
}
