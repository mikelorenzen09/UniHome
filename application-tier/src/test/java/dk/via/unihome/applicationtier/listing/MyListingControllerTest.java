package dk.via.unihome.applicationtier.listing;

import dk.via.unihome.applicationtier.chat.user.HeaderCurrentUserProvider;
import dk.via.unihome.applicationtier.client.ListingClient;
import dk.via.unihome.generated.Listing;
import dk.via.unihome.generated.ListingType;
import dk.via.unihome.generated.Unit;
import io.grpc.Status;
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

// HTTP behaviour of the landlord's own listings API, with the data tier (gRPC client) mocked.
@WebMvcTest(MyListingController.class)
@Import({ListingServiceImpl.class, ListingValidator.class, HeaderCurrentUserProvider.class})
class MyListingControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ListingClient listingClient;

  @Test
  void returnsTheCallersListingsWithApartmentDetails() throws Exception {
    when(listingClient.getLandlordListings(7)).thenReturn(List.of(Listing.newBuilder()
        .setId(5).setLandlordId(7).setType(ListingType.BUILDING).setTitle("Kollegiehuset").setCity("Horsens")
        .addUnits(Unit.newBuilder().setName("2-room apartment").setNumberOfRooms(2).setQuantity(3)
            .addAllApartmentNumbers(List.of("1", "2", "3"))
            .setMonthlyRentOre(650000).setFixedUtilitiesOre(45000))
        .build()));

    mvc.perform(get("/api/my-listings").header("X-User-Id", 7))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].title").value("Kollegiehuset"))
        .andExpect(jsonPath("$[0].units[0].quantity").value(3))
        .andExpect(jsonPath("$[0].units[0].apartmentNumbers[2]").value("3"))
        .andExpect(jsonPath("$[0].units[0].monthlyTotal").value(6950.00));

    verify(listingClient).getLandlordListings(7);
  }

  @Test
  void aTenantIsRefusedWith403() throws Exception {
    when(listingClient.getLandlordListings(12)).thenThrow(Status.PERMISSION_DENIED.asRuntimeException());

    mvc.perform(get("/api/my-listings").header("X-User-Id", 12))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("Only landlords have posted listings."));
  }

  @Test
  void missingUserHeaderIs400() throws Exception {
    mvc.perform(get("/api/my-listings"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(listingClient);
  }
}
