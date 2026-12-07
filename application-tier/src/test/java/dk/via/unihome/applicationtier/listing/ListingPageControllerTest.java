package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.ListingClient;
import dk.via.unihome.applicationtier.notification.NotificationEventPublisher;
import dk.via.unihome.generated.GetListingsPageResponse;
import dk.via.unihome.generated.Listing;
import dk.via.unihome.generated.ListingType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// HTTP behaviour of the paged listings API, with the data tier (gRPC client) mocked.
@WebMvcTest(ListingController.class)
@Import({ListingServiceImpl.class, ListingValidator.class, HeaderCurrentUserProvider.class})
class ListingPageControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ListingClient listingClient;

  @MockitoBean
  private NotificationEventPublisher notificationEvents;

  @Test
  void returnsTheRequestedPageWithTotals() throws Exception {
    when(listingClient.getListingsPage(2, 12, "", 0, "")).thenReturn(GetListingsPageResponse.newBuilder()
        .addListings(Listing.newBuilder().setId(9).setType(ListingType.APARTMENT).setTitle("Studio").setCity("Aarhus"))
        .setPage(2).setPageSize(12).setTotalCount(25).setTotalPages(3).build());

    mvc.perform(get("/api/listings/page").param("page", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.listings[0].title").value("Studio"))
        .andExpect(jsonPath("$.page").value(2))
        .andExpect(jsonPath("$.totalCount").value(25))
        .andExpect(jsonPath("$.totalPages").value(3));
  }

  @Test
  void outOfRangeValuesAreAdjusted() throws Exception {
    when(listingClient.getListingsPage(anyInt(), anyInt(), anyString(), anyLong(), anyString())).thenReturn(GetListingsPageResponse.getDefaultInstance());

    mvc.perform(get("/api/listings/page").param("page", "-3").param("size", "500"))
        .andExpect(status().isOk());

    verify(listingClient).getListingsPage(1, 50, "", 0, "");
  }

  @Test
  void cityIsPassedOnTrimmed() throws Exception {
    when(listingClient.getListingsPage(anyInt(), anyInt(), anyString(), anyLong(), anyString())).thenReturn(GetListingsPageResponse.getDefaultInstance());

    mvc.perform(get("/api/listings/page").param("city", "  aarhus "))
        .andExpect(status().isOk());

    verify(listingClient).getListingsPage(1, 12, "aarhus", 0, "");
  }

  @Test
  void priceIsPassedOnInOreWithTheMoveInDate() throws Exception {
    when(listingClient.getListingsPage(anyInt(), anyInt(), anyString(), anyLong(), anyString())).thenReturn(GetListingsPageResponse.getDefaultInstance());

    mvc.perform(get("/api/listings/page").param("maxPrice", "5000").param("moveIn", "2027-02-01"))
        .andExpect(status().isOk());

    verify(listingClient).getListingsPage(1, 12, "", 500000, "2027-02-01");
  }

  @Test
  void invalidMoveInDateIsRejected() throws Exception {
    mvc.perform(get("/api/listings/page").param("moveIn", "tomorrow"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void citiesAreReturnedForSuggestions() throws Exception {
    when(listingClient.getCities()).thenReturn(List.of("Aarhus C", "Horsens"));

    mvc.perform(get("/api/listings/cities"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0]").value("Aarhus C"))
        .andExpect(jsonPath("$[1]").value("Horsens"));
  }
}
