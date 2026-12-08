package dk.via.unihome.applicationtier.client;

import dk.via.unihome.generated.BuildingAnnouncement;
import dk.via.unihome.generated.BuildingAnnouncementServiceGrpc;
import dk.via.unihome.generated.CreateBuildingAnnouncementRequest;
import dk.via.unihome.generated.DeleteBuildingAnnouncementRequest;
import dk.via.unihome.generated.GetBuildingAnnouncementsRequest;
import dk.via.unihome.generated.GetTenantAnnouncementsRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class BuildingAnnouncementClient
{
  private static final long TIMEOUT_SECONDS = 5;

  private final BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceBlockingStub stub;

  public BuildingAnnouncementClient(BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceBlockingStub stub)
  {
    this.stub = stub;
  }

  private BuildingAnnouncementServiceGrpc.BuildingAnnouncementServiceBlockingStub withTimeout()
  {
    return stub.withDeadlineAfter(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  public List<BuildingAnnouncement> getLandlordAnnouncements(int landlordId)
  {
    GetBuildingAnnouncementsRequest request = GetBuildingAnnouncementsRequest.newBuilder()
        .setLandlordId(landlordId).build();
    return withTimeout().getBuildingAnnouncements(request).getAnnouncementsList();
  }

  public List<BuildingAnnouncement> getTenantAnnouncements(int tenantId)
  {
    GetTenantAnnouncementsRequest request = GetTenantAnnouncementsRequest.newBuilder()
        .setTenantId(tenantId).build();
    return withTimeout().getTenantAnnouncements(request).getAnnouncementsList();
  }

  public BuildingAnnouncement createAnnouncement(int landlordId, int listingId, String title, String message)
  {
    CreateBuildingAnnouncementRequest request = CreateBuildingAnnouncementRequest.newBuilder()
        .setLandlordId(landlordId).setListingId(listingId)
        .setTitle(title).setMessage(message).build();
    return withTimeout().createBuildingAnnouncement(request);
  }

  public void deleteAnnouncement(int landlordId, int announcementId)
  {
    DeleteBuildingAnnouncementRequest request = DeleteBuildingAnnouncementRequest.newBuilder()
        .setLandlordId(landlordId).setAnnouncementId(announcementId).build();
    withTimeout().deleteBuildingAnnouncement(request);
  }
}
