package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.generated.BuildingAnnouncement;
import dk.via.unihome.generated.BuildingAnnouncementServiceGrpc;
import dk.via.unihome.generated.CreateBuildingAnnouncementRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsResponse;
import dk.via.unihome.generated.GetTenantAnnouncementsRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.grpc.server.service.GrpcService;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@GrpcService
@RequiredArgsConstructor
public class GrpcBuildingAnnouncementServer extends BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceImplBase {

    private static final ZoneId DENMARK = ZoneId.of("Europe/Copenhagen");

    private final AccountRepository accounts;
    private final JdbcClient jdbc;

    @Override
    public void getBuildingAnnouncements(GetBuildingAnnouncementsRequest request,
                                         StreamObserver<GetBuildingAnnouncementsResponse> observer) {
        if (!hasRole(request.getLandlordId(), "LANDLORD")) {
            observer.onError(Status.PERMISSION_DENIED.asRuntimeException());
            return;
        }

        var announcements = jdbc.sql("""
                SELECT a.announcement_id, a.listing_id, a.title, a.content, a.created_at
                FROM unihome_eer.announcement a
                JOIN unihome_eer.listing l ON l.listing_id = a.listing_id
                WHERE l.landlord_id = :landlordId AND l.listing_type = 'BUILDING'
                ORDER BY a.created_at DESC, a.announcement_id DESC
                """)
                .param("landlordId", request.getLandlordId())
                .query((row, rowNumber) -> toAnnouncement(row).build())
                .list();

        observer.onNext(GetBuildingAnnouncementsResponse.newBuilder().addAllAnnouncements(announcements).build());
        observer.onCompleted();
    }

    @Override
    public void getTenantAnnouncements(GetTenantAnnouncementsRequest request,
                                       StreamObserver<GetBuildingAnnouncementsResponse> observer) {
        if (!hasRole(request.getTenantId(), "TENANT")) {
            observer.onError(Status.PERMISSION_DENIED.asRuntimeException());
            return;
        }

        var announcements = jdbc.sql("""
                SELECT a.announcement_id, a.listing_id, a.title, a.content, a.created_at, l.title AS building_title
                FROM unihome_eer.announcement a
                JOIN unihome_eer.listing l ON l.listing_id = a.listing_id
                WHERE l.listing_type = 'BUILDING'
                  AND EXISTS (
                      SELECT 1
                      FROM unihome_eer.lease le
                      JOIN unihome_eer.rental_period rp ON rp.period_id = le.period_id
                      JOIN unihome_eer.unit u ON u.unit_id = rp.unit_id
                      WHERE le.tenant_id = :tenantId
                        AND u.listing_id = l.listing_id
                        AND le.accepted_at <= CURRENT_TIMESTAMP
                        AND le.start_date <= :today
                        AND le.end_date > :today
                  )
                ORDER BY a.created_at DESC, a.announcement_id DESC
                """)
                .param("tenantId", request.getTenantId())
                .param("today", LocalDate.now(DENMARK))
                .query((row, rowNumber) -> toAnnouncement(row).setBuildingTitle(row.getString("building_title")).build())
                .list();

        observer.onNext(GetBuildingAnnouncementsResponse.newBuilder().addAllAnnouncements(announcements).build());
        observer.onCompleted();
    }

    @Override
    public void createBuildingAnnouncement(CreateBuildingAnnouncementRequest request,
                                           StreamObserver<BuildingAnnouncement> observer) {
        if (!hasRole(request.getLandlordId(), "LANDLORD")) {
            observer.onError(Status.PERMISSION_DENIED.asRuntimeException());
            return;
        }

        var title = request.getTitle().strip();
        var message = request.getMessage().strip();
        if (title.isEmpty() || title.length() > 255 || message.isEmpty() || message.length() > 4000) {
            observer.onError(Status.INVALID_ARGUMENT.asRuntimeException());
            return;
        }

        // Check the owner and listing type in the same statement that inserts the announcement.
        var announcement = jdbc.sql("""
                INSERT INTO unihome_eer.announcement (listing_id, landlord_id, title, content)
                SELECT listing_id, landlord_id, :title, :message
                FROM unihome_eer.listing
                WHERE listing_id = :listingId AND landlord_id = :landlordId AND listing_type = 'BUILDING'
                RETURNING announcement_id, listing_id, title, content, created_at
                """)
                .param("listingId", request.getListingId())
                .param("landlordId", request.getLandlordId())
                .param("title", title)
                .param("message", message)
                .query((row, rowNumber) -> toAnnouncement(row).build())
                .optional();

        if (announcement.isEmpty()) {
            observer.onError(Status.PERMISSION_DENIED.asRuntimeException());
            return;
        }

        observer.onNext(announcement.get());
        observer.onCompleted();
    }

    private boolean hasRole(int id, String role) {
        return accounts.findById(id).filter(account -> role.equals(account.getRole())).isPresent();
    }

    private static BuildingAnnouncement.Builder toAnnouncement(ResultSet row) throws SQLException {
        return BuildingAnnouncement.newBuilder()
                .setId(row.getInt("announcement_id"))
                .setListingId(row.getInt("listing_id"))
                .setTitle(row.getString("title"))
                .setMessage(row.getString("content"))
                .setCreatedAt(row.getObject("created_at", OffsetDateTime.class).toInstant().toString());
    }
}
