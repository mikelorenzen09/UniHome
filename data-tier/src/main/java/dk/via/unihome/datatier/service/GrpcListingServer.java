package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.ListingPageRecord;
import com.google.protobuf.ByteString;
import dk.via.unihome.datatier.model.ListingImageRecord;
import dk.via.unihome.datatier.model.ListingRecord;
import dk.via.unihome.datatier.model.ListingUpdateRecord;
import dk.via.unihome.datatier.model.RentalPeriodRecord;
import dk.via.unihome.datatier.model.UnitRecord;
import dk.via.unihome.generated.AddListingImageRequest;
import dk.via.unihome.generated.CreateListingRequest;
import dk.via.unihome.generated.DeleteListingImageRequest;
import dk.via.unihome.generated.DeleteListingImageResponse;
import dk.via.unihome.generated.GetCitiesRequest;
import dk.via.unihome.generated.GetCitiesResponse;
import dk.via.unihome.generated.DeleteListingRequest;
import dk.via.unihome.generated.DeleteListingResponse;
import dk.via.unihome.generated.GetLandlordListingsRequest;
import dk.via.unihome.generated.GetListingImageRequest;
import dk.via.unihome.generated.GetListingRequest;
import dk.via.unihome.generated.GetListingsPageRequest;
import dk.via.unihome.generated.GetListingsPageResponse;
import dk.via.unihome.generated.GetListingsRequest;
import dk.via.unihome.generated.GetListingsResponse;
import dk.via.unihome.generated.GetSavedListingsRequest;
import dk.via.unihome.generated.Listing;
import dk.via.unihome.generated.ListingImage;
import dk.via.unihome.generated.ListingServiceGrpc;
import dk.via.unihome.generated.ListingType;
import dk.via.unihome.generated.RentalPeriod;
import dk.via.unihome.generated.SavedListingRequest;
import dk.via.unihome.generated.SavedListingResponse;
import dk.via.unihome.generated.Unit;
import dk.via.unihome.generated.UpdateListingRequest;
import dk.via.unihome.generated.UpdateListingResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@GrpcService
public class GrpcListingServer extends ListingServiceGrpc.ListingServiceImplBase {
  private static final Logger LOG = LoggerFactory.getLogger(GrpcListingServer.class);

  private final ListingService listingService;

  public GrpcListingServer(ListingService listingService) {
    this.listingService = listingService;
  }

  @Override
  public void createListing(CreateListingRequest request, StreamObserver<Listing> responseObserver) {
    ListingRecord created;
    try {
      created = listingService.createListing(request.getLandlordId(), ListingMapper.fromProto(request.getListing()));
    } catch (NotALandlordException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (DateTimeParseException | DataIntegrityViolationException e) {
      // The application tier validates first, so this only happens if a request skips it
      responseObserver.onError(Status.INVALID_ARGUMENT.withDescription("Invalid listing data").asRuntimeException());
      return;
    }
    responseObserver.onNext(ListingMapper.toProto(created));
    LOG.info("Listing [{}] with {} unit(s) created for landlord [{}]",
        created.id(), created.units().size(), created.landlordId());
    responseObserver.onCompleted();
  }

  @Override
  public void getListings(GetListingsRequest request, StreamObserver<GetListingsResponse> responseObserver) {
    var listings = listingService.getListings();
    var response = GetListingsResponse.newBuilder();
    for (var listing : listings) {
      response.addListings(ListingMapper.toProto(listing));
    }
    responseObserver.onNext(response.build());
    LOG.info("{} listing(s) retrieved", listings.size());
    responseObserver.onCompleted();
  }

  @Override
  public void getListing(GetListingRequest request, StreamObserver<Listing> responseObserver) {
    var listing = listingService.getListingById(request.getId());
    if (listing == null) {
      responseObserver.onError(
          Status.NOT_FOUND
              .withDescription("Listing with id [%d] not found".formatted(request.getId()))
              .asRuntimeException());
      return;
    }
    responseObserver.onNext(ListingMapper.toProto(listing));
    LOG.info("Listing [{}] retrieved", listing.id());
    responseObserver.onCompleted();
  }

  @Override
  public void saveListing(SavedListingRequest request, StreamObserver<SavedListingResponse> responseObserver) {
    boolean saved;
    try {
      saved = listingService.saveListing(request.getTenantId(), request.getListingId());
    } catch (NotATenantException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    if (!saved) {
      responseObserver.onError(
          Status.NOT_FOUND
              .withDescription("Listing with id [%d] not found".formatted(request.getListingId()))
              .asRuntimeException());
      return;
    }
    responseObserver.onNext(SavedListingResponse.getDefaultInstance());
    LOG.info("Listing [{}] saved by tenant [{}]", request.getListingId(), request.getTenantId());
    responseObserver.onCompleted();
  }

  @Override
  public void unsaveListing(SavedListingRequest request, StreamObserver<SavedListingResponse> responseObserver) {
    listingService.unsaveListing(request.getTenantId(), request.getListingId());
    responseObserver.onNext(SavedListingResponse.getDefaultInstance());
    LOG.info("Listing [{}] unsaved by tenant [{}]", request.getListingId(), request.getTenantId());
    responseObserver.onCompleted();
  }

  @Override
  public void getSavedListings(GetSavedListingsRequest request, StreamObserver<GetListingsResponse> responseObserver) {
    List<ListingRecord> listings;
    try {
      listings = listingService.getSavedListings(request.getTenantId());
    } catch (NotATenantException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    var response = GetListingsResponse.newBuilder();
    for (var listing : listings) {
      response.addListings(ListingMapper.toProto(listing));
    }
    responseObserver.onNext(response.build());
    LOG.info("{} saved listing(s) retrieved for tenant [{}]", listings.size(), request.getTenantId());
    responseObserver.onCompleted();
  }

  @Override
  public void getLandlordListings(GetLandlordListingsRequest request, StreamObserver<GetListingsResponse> responseObserver) {
    List<ListingRecord> listings;
    try {
      listings = listingService.getLandlordListings(request.getLandlordId());
    } catch (NotALandlordException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    var response = GetListingsResponse.newBuilder();
    for (var listing : listings) {
      response.addListings(ListingMapper.toProto(listing));
    }
    responseObserver.onNext(response.build());
    LOG.info("{} listing(s) retrieved for landlord [{}]", listings.size(), request.getLandlordId());
    responseObserver.onCompleted();
  }

  @Override
  public void getListingsPage(GetListingsPageRequest request, StreamObserver<GetListingsPageResponse> responseObserver) {
    ListingPageRecord page;
    try {
      var moveIn = request.getMoveInDate().isEmpty() ? null : LocalDate.parse(request.getMoveInDate());
      page = listingService.getListingsPage(request.getPage(), request.getPageSize(), request.getCity(),
          request.getMaxPriceOre(), moveIn);
    } catch (IllegalArgumentException | DateTimeParseException e) {
      responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    var response = GetListingsPageResponse.newBuilder()
        .setPage(page.page())
        .setPageSize(page.pageSize())
        .setTotalCount(page.totalCount())
        .setTotalPages(page.totalPages());
    for (var listing : page.listings()) {
      response.addListings(ListingMapper.toProto(listing));
    }
    responseObserver.onNext(response.build());
    LOG.info("Page {} of {} retrieved ({} listing(s), city \"{}\")", page.page(), page.totalPages(),
        page.listings().size(), request.getCity());
    responseObserver.onCompleted();
  }

  @Override
  public void getCities(GetCitiesRequest request, StreamObserver<GetCitiesResponse> responseObserver) {
    var cities = listingService.getCities();
    responseObserver.onNext(GetCitiesResponse.newBuilder().addAllCities(cities).build());
    LOG.info("{} cities retrieved", cities.size());
    responseObserver.onCompleted();
  }

  @Override
  public void addListingImage(AddListingImageRequest request, StreamObserver<ListingImage> responseObserver) {
    ListingImageRecord image;
    try {
      image = listingService.addImage(request.getLandlordId(), request.getListingId(), request.getContentType(),
          request.getData().toByteArray(), request.getIsMain());
    } catch (NotALandlordException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    if (image == null) {
      responseObserver.onError(
          Status.NOT_FOUND
              .withDescription("Listing with id [%d] not found".formatted(request.getListingId()))
              .asRuntimeException());
      return;
    }
    responseObserver.onNext(ListingImage.newBuilder()
        .setId(image.id())
        .setListingId(image.listingId())
        .setContentType(image.contentType())
        .setIsMain(image.main())
        .build());
    LOG.info("Image [{}] added to listing [{}]", image.id(), image.listingId());
    responseObserver.onCompleted();
  }

  @Override
  public void updateListing(UpdateListingRequest request, StreamObserver<UpdateListingResponse> responseObserver) {
    ListingUpdateRecord updated;
    try {
      updated = listingService.updateListing(request.getLandlordId(), ListingMapper.fromProto(request.getListing()));
    } catch (NotALandlordException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (ListingNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (AlreadyRentedException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (IllegalArgumentException | DateTimeParseException | DataIntegrityViolationException e) {
      // application tier validates first, so this only happens if a request skips it
      responseObserver.onError(Status.INVALID_ARGUMENT.withDescription("Invalid listing data").asRuntimeException());
      return;
    }
    responseObserver.onNext(UpdateListingResponse.newBuilder()
        .setListing(ListingMapper.toProto(updated.listing()))
        .addAllNotifiedTenantIds(updated.notifiedTenantIds())
        .build());
    LOG.info("Listing [{}] updated by landlord [{}], {} tenant(s) notified", updated.listing().id(),
        request.getLandlordId(), updated.notifiedTenantIds().size());
    responseObserver.onCompleted();
  }

  @Override
  public void getListingImage(GetListingImageRequest request, StreamObserver<ListingImage> responseObserver) {
    var image = listingService.getImage(request.getListingId(), request.getImageId());
    if (image == null) {
      responseObserver.onError(
          Status.NOT_FOUND
              .withDescription("Image with id [%d] not found".formatted(request.getImageId()))
              .asRuntimeException());
      return;
    }
    responseObserver.onNext(ListingImage.newBuilder()
        .setId(image.id())
        .setListingId(image.listingId())
        .setContentType(image.contentType())
        .setData(ByteString.copyFrom(image.data()))
        .setIsMain(image.main())
        .build());
    responseObserver.onCompleted();
  }

  @Override
  public void deleteListingImage(DeleteListingImageRequest request,
                                 StreamObserver<DeleteListingImageResponse> responseObserver) {
    boolean deleted;
    try {
      deleted = listingService.deleteImage(request.getLandlordId(), request.getListingId(), request.getImageId());
    } catch (NotALandlordException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    if (!deleted) {
      responseObserver.onError(
          Status.NOT_FOUND
              .withDescription("Image with id [%d] not found".formatted(request.getImageId()))
              .asRuntimeException());
      return;
    }
    responseObserver.onNext(DeleteListingImageResponse.getDefaultInstance());
    LOG.info("Image [{}] deleted from listing [{}]", request.getImageId(), request.getListingId());
    responseObserver.onCompleted();
  }

  @Override
  public void deleteListing(DeleteListingRequest request, StreamObserver<DeleteListingResponse> responseObserver) {
    try {
      listingService.deleteListing(request.getLandlordId(), request.getListingId());
    } catch (NotALandlordException e) {
      responseObserver.onError(Status.PERMISSION_DENIED.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (ListingNotFoundException e) {
      responseObserver.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
      return;
    } catch (AlreadyRentedException e) {
      responseObserver.onError(Status.FAILED_PRECONDITION.withDescription(e.getMessage()).asRuntimeException());
      return;
    }
    responseObserver.onNext(DeleteListingResponse.getDefaultInstance());
    LOG.info("Listing [{}] deleted by landlord [{}]", request.getListingId(), request.getLandlordId());
    responseObserver.onCompleted();
  }

  private static class ListingMapper {
    static Listing toProto(ListingRecord listing) {
      var builder = Listing.newBuilder()
          .setId(listing.id())
          .setLandlordId(listing.landlordId())
          .setType(ListingType.valueOf(listing.type()))
          .setTitle(listing.title())
          .setDescription(listing.description())
          .setStreet(listing.street())
          .setPostalCode(listing.postalCode())
          .setCity(listing.city())
          .addAllImageIds(listing.imageIds())
          .setMainImageId(listing.mainImageId());
      for (var unit : listing.units()) {
        var unitBuilder = Unit.newBuilder()
            .setId(unit.id())
            .setName(unit.name())
            .setSizeM2(unit.sizeM2())
            .setFurnished(unit.furnished())
            .setNumberOfRooms(unit.numberOfRooms() == null ? 0 : unit.numberOfRooms())
            .setMonthlyRentOre(unit.monthlyRentOre())
            .setFixedUtilitiesOre(unit.fixedUtilitiesOre())
            .setDepositOre(unit.depositOre())
            .setQuantity(unit.quantity())
            .addAllApartmentNumbers(unit.apartmentNumbers());
        for (var period : unit.periods()) {
          unitBuilder.addPeriods(RentalPeriod.newBuilder()
              .setId(period.id())
              .setStartDate(period.startDate().toString())
              .setEndDate(period.endDate().toString()));
        }
        builder.addUnits(unitBuilder);
      }
      return builder.build();
    }

    // Keeps the ids: createListing ignores them, updateListing uses them to match existing units and periods
    static ListingRecord fromProto(Listing listing) {
      var units = listing.getUnitsList().stream()
          .map(unit -> new UnitRecord(unit.getId(), unit.getName(), unit.getSizeM2(), unit.getFurnished(),
              unit.getNumberOfRooms() == 0 ? null : unit.getNumberOfRooms(),
              unit.getMonthlyRentOre(), unit.getFixedUtilitiesOre(), unit.getDepositOre(),
              unit.getQuantity(), unit.getApartmentNumbersList(),
              unit.getPeriodsList().stream()
                  .map(period -> new RentalPeriodRecord(period.getId(), LocalDate.parse(period.getStartDate()),
                      LocalDate.parse(period.getEndDate())))
                  .toList()))
          .toList();
      return new ListingRecord(listing.getId(), 0, listing.getType().name(), listing.getTitle(), listing.getDescription(),
          listing.getStreet(), listing.getPostalCode(), listing.getCity(), units, List.of());
    }
  }
}
