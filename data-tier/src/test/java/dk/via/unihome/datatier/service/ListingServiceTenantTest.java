package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.model.ListingEntity;
import dk.via.unihome.datatier.model.SavedListingEntity;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.AnnouncementRepository;
import dk.via.unihome.datatier.repository.InvoiceRepository;
import dk.via.unihome.datatier.repository.LeaseRepository;
import dk.via.unihome.datatier.repository.ListingImageRepository;
import dk.via.unihome.datatier.repository.ListingRepository;
import dk.via.unihome.datatier.repository.MessageRepository;
import dk.via.unihome.datatier.repository.NotificationRepository;
import dk.via.unihome.datatier.repository.RentalPeriodRepository;
import dk.via.unihome.datatier.repository.SavedListingRepository;
import dk.via.unihome.datatier.repository.UnitRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ListingServiceTenantTest {

  private final ListingRepository listings = mock(ListingRepository.class);
  private final AccountRepository accounts = mock(AccountRepository.class);
  private final SavedListingRepository saved = mock(SavedListingRepository.class);
  private final ListingImageRepository images = mock(ListingImageRepository.class);
  private final NotificationRepository notifications = mock(NotificationRepository.class);
  private final ListingService service = new ListingService(listings, accounts, saved, images,
      mock(LeaseRepository.class), mock(MessageRepository.class), mock(InvoiceRepository.class),
      mock(AnnouncementRepository.class), mock(UnitRepository.class), mock(RentalPeriodRepository.class), notifications,
      new NotificationService(notifications, mock(UnitRepository.class), saved));

  private void account(int id, String role) {
    var account = new AccountEntity();
    account.setId(id);
    account.setRole(role);
    when(accounts.findById(id)).thenReturn(Optional.of(account));
  }

  @Test
  void tenantCanSaveAListing() {
    account(1, "TENANT");
    var listing = new ListingEntity();
    listing.setId(5);
    listing.setLandlordId(2);
    listing.setUniversityName("VIA");
    listing.setUniversityDistanceKm(BigDecimal.ONE);
    when(listings.findByIdAndStatusNot(5, "WITHDRAWN")).thenReturn(Optional.of(listing));

    assertTrue(service.saveListing(1, 5));

    verify(saved).saveAndFlush(any(SavedListingEntity.class));
  }

  @Test
  void landlordCannotSaveAListing() {
    account(2, "LANDLORD");

    assertThrows(NotATenantException.class, () -> service.saveListing(2, 5));

    verify(saved, never()).saveAndFlush(any());
  }

  @Test
  void unknownAccountCannotSaveAListing() {
    when(accounts.findById(99)).thenReturn(Optional.empty());

    assertThrows(NotATenantException.class, () -> service.saveListing(99, 5));

    verify(saved, never()).saveAndFlush(any());
  }
}

