package dk.via.unihome.applicationtier.lease;

import java.util.List;

public interface LeaseService {

    List<RentOptionDto> getRentOptions(int listingId);

    LeaseDto rent(int tenantId, int listingId, RentRequestDto request);

    List<LeaseDto> getTenantLeases(int tenantId);

    List<RentedApartmentDto> getRentedApartments(int landlordId);

    LeasePaymentsDto getPayments(int tenantId, int leaseId);

    PaymentDto payNextMonth(int tenantId, int leaseId);

    LeaseCancellationDto previewCancel(int tenantId, int leaseId);

    LeaseCancellationDto cancel(int tenantId, int leaseId);
}
