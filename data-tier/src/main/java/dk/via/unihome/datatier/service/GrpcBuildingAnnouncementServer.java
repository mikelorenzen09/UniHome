package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.generated.BuildingAnnouncement;
import dk.via.unihome.generated.BuildingAnnouncementServiceGrpc;
import dk.via.unihome.generated.CreateBuildingAnnouncementRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.grpc.server.service.GrpcService;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

@GrpcService
@RequiredArgsConstructor
public class GrpcBuildingAnnouncementServer extends BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceImplBase {

    private final AccountRepository accounts;
    private final JdbcClient jdbc;

    @Override
    public void getBuildingAnnouncements(GetBuildingAnnouncementsRequest request,
                                         StreamObserver<GetBuildingAnnouncementsResponse> observer) {
        if (!isLandlord(request.getLandlordId())) {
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
                .query((row, rowNumber) -> toAnnouncement(row))
                .list();

        observer.onNext(GetBuildingAnnouncementsResponse.newBuilder().addAllAnnouncements(announcements).build());
        observer.onCompleted();
    }

    @Override
    public void createBuildingAnnouncement(CreateBuildingAnnouncementRequest request,
                                           StreamObserver<BuildingAnnouncement> observer) {
        if (!isLandlord(request.getLandlordId())) {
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
                .query((row, rowNumber) -> toAnnouncement(row))
                .optional();

        if (announcement.isEmpty()) {
            observer.onError(Status.PERMISSION_DENIED.asRuntimeException());
            return;
        }

        observer.onNext(announcement.get());
        observer.onCompleted();
    }

    private boolean isLandlord(int id) {
        return accounts.findById(id).filter(account -> "LANDLORD".equals(account.getRole())).isPresent();
    }

    private static BuildingAnnouncement toAnnouncement(ResultSet row) throws SQLException {
        return BuildingAnnouncement.newBuilder()
                .setId(row.getInt("announcement_id"))
                .setListingId(row.getInt("listing_id"))
                .setTitle(row.getString("title"))
                .setMessage(row.getString("content"))
                .setCreatedAt(row.getObject("created_at", OffsetDateTime.class).toInstant().toString())
                .build();
    }
}
