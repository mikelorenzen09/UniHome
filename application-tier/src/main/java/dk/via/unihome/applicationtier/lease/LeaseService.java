package dk.via.unihome.applicationtier.lease;

import dk.via.unihome.applicationtier.client.LeaseClient;
import dk.via.unihome.applicationtier.listing.ListingNotFoundException;
import dk.via.unihome.applicationtier.listing.NotATenantException;
import dk.via.unihome.generated.Lease;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaseService {

    private final LeaseClient leaseClient;

    public List<RentOptionDto> getRentOptions(int listingId) {
        try {
            return leaseClient.getRentOptions(listingId).stream()
                    .map(option -> new RentOptionDto(option.getUnitId(), option.getPeriodId(),
                            option.getApartmentNumbersList()))
                    .toList();
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case NOT_FOUND -> throw new ListingNotFoundException();
                default -> throw e;
            }
        }
    }

    public LeaseDto rent(int tenantId, int listingId, RentRequestDto request) {
        var number = request.apartmentNumber() == null ? "" : request.apartmentNumber().strip();
        try {
            return toDto(leaseClient.rent(tenantId, listingId, request.periodId(), number));
        } catch (StatusRuntimeException e) {
            switch (e.getStatus().getCode()) {
                case PERMISSION_DENIED -> throw new NotATenantException();
                case NOT_FOUND -> throw new ListingNotFoundException();
                case FAILED_PRECONDITION -> throw new RentException(e.getStatus().getDescription());
                default -> throw e;
            }
        }
    }

    private static LeaseDto toDto(Lease lease) {
        var rent = toDkk(lease.getMonthlyRentOre());
        var utilities = toDkk(lease.getFixedUtilitiesOre());
        var deposit = toDkk(lease.getDepositOre());
        return new LeaseDto(lease.getId(), lease.getPeriodId(), lease.getApartmentNumber(), lease.getStartDate(),
                lease.getEndDate(), rent, utilities, deposit, deposit.add(rent).add(utilities), lease.getContractText());
    }

    // øre -> DKK: 350050 -> 3500.50
    private static BigDecimal toDkk(long ore) {
        return BigDecimal.valueOf(ore, 2);
    }
}