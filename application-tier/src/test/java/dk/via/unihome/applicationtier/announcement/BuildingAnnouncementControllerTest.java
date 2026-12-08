package dk.via.unihome.applicationtier.announcement;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.BuildingAnnouncementClient;
import dk.via.unihome.generated.BuildingAnnouncement;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BuildingAnnouncementController.class)
@Import({BuildingAnnouncementServiceImpl.class, HeaderCurrentUserProvider.class})
class BuildingAnnouncementControllerTest {

  private static final String URL = "/api/building-announcements";
  private static final String WATER = "{\"listingId\": 3, \"title\": \"Water\", \"message\": \"Off today\"}";

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private BuildingAnnouncementClient announcementClient;

  private static BuildingAnnouncement water() {
    return BuildingAnnouncement.newBuilder().setId(5).setListingId(3).setTitle("Water").setMessage("Off today")
        .setCreatedAt("2026-12-08T10:00:00Z").setBuildingTitle("House").build();
  }

  @Test
  void tenantSeesTheFeed() throws Exception {
    when(announcementClient.getTenantAnnouncements(12)).thenReturn(List.of(water()));

    mvc.perform(get(URL + "/tenant-feed").header("X-User-Id", 12))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].title").value("Water"))
        .andExpect(jsonPath("$[0].buildingTitle").value("House"));
  }

  @Test
  void landlordCannotSeeTheTenantFeed() throws Exception {
    when(announcementClient.getTenantAnnouncements(2)).thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(get(URL + "/tenant-feed").header("X-User-Id", 2)).andExpect(status().isForbidden());
  }

  @Test
  void landlordPublishes() throws Exception {
    when(announcementClient.createAnnouncement(2, 3, "Water", "Off today")).thenReturn(water());

    mvc.perform(post(URL).header("X-User-Id", 2).contentType(MediaType.APPLICATION_JSON).content(WATER))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(5));
  }

  @Test
  void anotherLandlordsBuildingIsForbidden() throws Exception {
    when(announcementClient.createAnnouncement(9, 3, "Water", "Off today"))
        .thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(post(URL).header("X-User-Id", 9).contentType(MediaType.APPLICATION_JSON).content(WATER))
        .andExpect(status().isForbidden());
  }

  @Test
  void missingTitleIsRejected() throws Exception {
    mvc.perform(post(URL).header("X-User-Id", 2).contentType(MediaType.APPLICATION_JSON)
            .content("{\"listingId\": 3, \"message\": \"Off today\"}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(announcementClient);
  }

  @Test
  void deletingAnUnknownAnnouncementIsNotFound() throws Exception {
    doThrow(Status.NOT_FOUND.asRuntimeException()).when(announcementClient).deleteAnnouncement(2, 99);

    mvc.perform(delete(URL + "/99").header("X-User-Id", 2)).andExpect(status().isNotFound());
  }

  @Test
  void dataTierDownIsServiceUnavailable() throws Exception {
    when(announcementClient.getLandlordAnnouncements(2)).thenThrow(Status.UNAVAILABLE.asRuntimeException());

    mvc.perform(get(URL).header("X-User-Id", 2)).andExpect(status().isServiceUnavailable());
  }
}
